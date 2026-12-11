export const API_BASE_URL = 'http://localhost:8081'
export const LOGIN_URL = `${API_BASE_URL}/oauth2/authorization/gateway`
export const LOGOUT_URL = `${API_BASE_URL}/logout`

export function readCookie(name) {
  const prefix = `${name}=`
  const cookie = document.cookie.split('; ').find((entry) => entry.startsWith(prefix))
  return cookie ? decodeURIComponent(cookie.slice(prefix.length)) : null
}

export function startLogin(redirectPath = '/') {
  localStorage.setItem('postLoginRedirect', redirectPath)
  window.location.href = LOGIN_URL
}

// Returns the CSRF token, asking the gateway for the cookie first if it is missing.
async function getCsrfToken() {
  let csrfToken = readCookie('XSRF-TOKEN')

  if (!csrfToken) {
    // The gateway may issue the CSRF cookie on its first response.
    await fetch(`${API_BASE_URL}/gw/me`, { method: 'GET', credentials: 'include' })
    csrfToken = readCookie('XSRF-TOKEN')
  }

  return csrfToken
}

// Logout must be a real browser navigation (form submit), not fetch:
// the gateway redirects 8081 -> auth server 9000 -> back to http://localhost:5173/.
// A form cannot send headers, so the CSRF token goes in the "_csrf" form field.
export async function logout() {
  const csrfToken = await getCsrfToken()

  localStorage.removeItem('postLoginRedirect') // the cart is deliberately kept

  const form = document.createElement('form')
  form.method = 'POST'
  form.action = LOGOUT_URL

  const input = document.createElement('input')
  input.type = 'hidden'
  input.name = '_csrf'
  input.value = csrfToken || ''
  form.appendChild(input)

  document.body.appendChild(form)
  form.submit()
}

export async function apiRequest(path, options = {}, onUnauthorized) {
  const method = (options.method || 'GET').toUpperCase()
  const headers = new Headers(options.headers || {})
  const requestOptions = {
    ...options,
    method,
    headers,
    credentials: 'include',
  }

  if (method === 'POST') {
    const csrfToken = await getCsrfToken()

    if (csrfToken) headers.set('X-XSRF-TOKEN', csrfToken)
    if (options.body && !headers.has('Content-Type')) {
      headers.set('Content-Type', 'application/json')
    }
  }

  const response = await fetch(`${API_BASE_URL}${path}`, requestOptions)

  if (response.status === 401 && onUnauthorized) {
    onUnauthorized()
  }

  return response
}

export function getFriendlyError(status) {
  if (status === 400) return 'Something didn’t look right. Please check and try again.'
  if (status === 403) return 'Something went wrong, please refresh and try again.'
  if (status >= 500) return 'Something went wrong on our side. Please try again.'
  return 'We couldn’t complete that request. Please try again.'
}