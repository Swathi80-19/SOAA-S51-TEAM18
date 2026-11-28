export const ORGANIZER_ROLES = ['ORGANIZER', 'ADMIN'];
export const isOrganizer = (user) => ORGANIZER_ROLES.includes(user?.role);
export const homeFor = (user) => isOrganizer(user) ? '/organizer' : '/';

export function loginDestination(user, requested) {
  if (!requested?.startsWith('/') || requested.startsWith('//') || /^\/(login|register)(\/|$)/.test(requested)) return homeFor(user);
  if (requested.startsWith('/organizer') && !isOrganizer(user)) return homeFor(user);
  return requested;
}
