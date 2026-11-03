import { spawn, spawnSync } from 'node:child_process';
import { createWriteStream, existsSync, mkdirSync } from 'node:fs';
import { createConnection } from 'node:net';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { setTimeout as delay } from 'node:timers/promises';

const root = dirname(dirname(fileURLToPath(import.meta.url)));
const logDirectory = join(root, '.runtime', 'logs');
const services = [
  { name: 'EurekaServer', port: 8761, path: '/' },
  { name: 'EventService', port: 8082, path: '/events/' },
  { name: 'BookingService', port: 8083, path: '/bookings/' },
  { name: 'UserService', port: 8081, path: '/users/profile' },
  { name: 'APIGateway', port: 8000, path: '/events/displayEvents' },
  { name: 'Frontend', port: 5173, path: '/' },
];
const children = [];
const reuseExisting = process.argv.includes('--reuse-existing');
const existing = new Set();
let stopping = false;

async function isReady(service) {
  const response = await fetch(`http://127.0.0.1:${service.port}${service.path}`, { signal: AbortSignal.timeout(3000) });
  return response.ok || (service.name === 'UserService' && response.status === 401);
}

function portIsOpen(port) {
  return new Promise((resolve) => {
    const socket = createConnection({ host: '127.0.0.1', port });
    const finish = (open) => { socket.destroy(); resolve(open); };
    socket.setTimeout(1000);
    socket.once('connect', () => finish(true));
    socket.once('error', () => finish(false));
    socket.once('timeout', () => finish(false));
  });
}

function stop(code = 0) {
  if (stopping) return;
  stopping = true;
  for (const { child, log } of [...children].reverse()) {
    if (child.exitCode === null && child.pid) {
      if (process.platform === 'win32') {
        spawnSync('taskkill', ['/PID', String(child.pid), '/T', '/F'], { windowsHide: true, stdio: 'ignore' });
      } else {
        try { process.kill(-child.pid, 'SIGTERM'); } catch { /* Already exited. */ }
      }
    }
    log.end();
  }
  process.exitCode = code;
}

process.once('SIGINT', () => stop());
process.once('SIGTERM', () => stop());
process.once('exit', () => { if (!stopping) stop(1); });

async function launch(service) {
  const logPath = join(logDirectory, `${service.name}.log`);
  const log = createWriteStream(logPath, { flags: 'w' });
  const command = service.name === 'Frontend'
    ? 'npm --prefix Frontend run dev -- --host 127.0.0.1'
    : `mvn -B -ntp -f ${service.name}/pom.xml -Dspring-boot.run.jvmArguments=-Dspring.devtools.restart.enabled=false spring-boot:run`;
  const windows = process.platform === 'win32';
  const child = windows
    ? spawn(process.env.ComSpec || 'cmd.exe', ['/d', '/s', '/c', command], { cwd: root, windowsHide: true, stdio: ['ignore', 'pipe', 'pipe'] })
    : spawn('/bin/sh', ['-c', command], { cwd: root, detached: true, stdio: ['ignore', 'pipe', 'pipe'] });
  children.push({ child, log });
  child.stdout.pipe(log, { end: false });
  child.stderr.pipe(log, { end: false });
  let launchError;
  child.once('error', (error) => { launchError = error; });
  child.once('exit', () => {
    if (!stopping) {
      console.error(`${service.name} stopped. Check ${logPath}`);
      stop(1);
    }
  });

  const deadline = Date.now() + 120000;
  while (!stopping && Date.now() < deadline) {
    if (launchError) throw launchError;
    try {
      if (await isReady(service)) {
        console.log(`${service.name} ready on ${service.port}`);
        return;
      }
    } catch { /* Wait until the HTTP server is ready. */ }
    await delay(1000);
  }
  if (!stopping) throw new Error(`${service.name} did not become ready. Check ${logPath}`);
}

try {
  if (!existsSync(join(root, 'Frontend', 'node_modules'))) throw new Error('Run npm run setup first.');
  for (const service of services) {
    if (await portIsOpen(service.port)) {
      if (!reuseExisting) throw new Error(`Port ${service.port} is already in use. Stop that instance or use npm start -- --reuse-existing.`);
      if (!await isReady(service)) throw new Error(`${service.name} on ${service.port} is not healthy; its existing process was left untouched.`);
      existing.add(service.name);
    }
  }
  mkdirSync(logDirectory, { recursive: true });
  console.log('Starting StageFront. Service logs: .runtime/logs');
  for (const service of services) {
    if (stopping) break;
    if (existing.has(service.name)) {
      console.log(`${service.name} ready on ${service.port} (existing instance; managed externally)`);
      continue;
    }
    await launch(service);
  }
  if (!stopping) console.log('StageFront is ready: http://127.0.0.1:5173 — press Ctrl+C to stop this stack.');
} catch (error) {
  console.error(error.message);
  stop(1);
}
