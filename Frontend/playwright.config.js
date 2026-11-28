import { defineConfig } from '@playwright/test';

const service = (name, url) => ({
  command: `mvn -B -ntp -f ../${name}/pom.xml -Dspring-boot.run.profiles=integration "-Dspring-boot.run.jvmArguments=-Dspring.devtools.restart.enabled=false -Duser.timezone=UTC" spring-boot:test-run`,
  url,
  timeout: 120000,
  reuseExistingServer: false,
  env: {
    SPRING_CONFIG_ADDITIONAL_LOCATION: new URL(`../${name}/src/test/resources/application-integration.properties`, import.meta.url).href,
  },
  stdout: 'ignore',
  stderr: 'pipe',
});

export default defineConfig({
  testDir: './tests',
  timeout: 45000,
  workers: 1,
  fullyParallel: false,
  reporter: 'list',
  use: {
    baseURL: 'http://127.0.0.1:15173',
    channel: 'msedge',
    timezoneId: 'Asia/Kolkata',
    trace: 'retain-on-failure',
  },
  webServer: [
    service('EventService', 'http://127.0.0.1:18082/events/'),
    service('BookingService', 'http://127.0.0.1:18083/bookings/'),
    service('UserService', 'http://127.0.0.1:18081/users/profile'),
    service('APIGateway', 'http://127.0.0.1:18000/events/displayEvents'),
    {
      command: 'npm run dev -- --host 127.0.0.1 --port 15173',
      url: 'http://127.0.0.1:15173',
      env: { API_PROXY_TARGET: 'http://127.0.0.1:18000', API_PROXY_MODE: 'gateway' },
      reuseExistingServer: false,
    },
  ],
});
