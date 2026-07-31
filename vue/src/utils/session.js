const USER_KEY = 'user'

function sanitize(user) {
  if (!user || typeof user !== 'object') return null
  const safe = { ...user }
  delete safe.token
  delete safe.password
  delete safe.newPassword
  delete safe.new2Password
  delete safe.verCode
  return safe
}

export function readUser() {
  const raw = sessionStorage.getItem(USER_KEY) || localStorage.getItem(USER_KEY)
  if (!raw) return null
  try {
    const user = sanitize(JSON.parse(raw))
    if (!user) return null
    sessionStorage.setItem(USER_KEY, JSON.stringify(user))
    localStorage.removeItem(USER_KEY)
    return user
  } catch (e) {
    clearUser()
    return null
  }
}

export function writeUser(user) {
  const safe = sanitize(user)
  if (!safe) return clearUser()
  sessionStorage.setItem(USER_KEY, JSON.stringify(safe))
  localStorage.removeItem(USER_KEY)
  return safe
}

export function clearUser() {
  sessionStorage.removeItem(USER_KEY)
  localStorage.removeItem(USER_KEY)
}

export function migrateLegacyUser() {
  return readUser()
}
