import axios from 'axios'

/**
 * Centralized Axios instance for the entire application.
 * - withCredentials: true enables automatic cookie sending (JSESSIONID, XSRF-TOKEN).
 */
const api = axios.create({
  withCredentials: true
})

/**
 * Request interceptor for CSRF protection.
 * Reads the 'XSRF-TOKEN' cookie (sent by Spring Security) and injects it into the 'X-XSRF-TOKEN' header.
 */
api.interceptors.request.use(config => {
  const csrfToken = getCookie('XSRF-TOKEN')
  if (csrfToken) {
    config.headers['X-XSRF-TOKEN'] = csrfToken
  }
  return config
})

/**
 * Utility to extract a cookie value by name.
 */
function getCookie(name: string): string | null {
  const match = document.cookie.match(new RegExp('(^| )' + name + '=([^;]+)'))
  return (match && match[2]) ? decodeURIComponent(match[2]) : null
}

export default api
