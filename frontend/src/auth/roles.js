export const ROLES = { ADMIN: 'ADMIN', USER: 'USER' }

/** Halaman awal untuk tiap role. */
export function homePathFor(role) {
  return role === ROLES.ADMIN ? '/admin' : '/user'
}
