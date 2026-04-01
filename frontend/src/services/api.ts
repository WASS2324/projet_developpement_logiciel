import axios from 'axios'

/**
 * Instance Axios centralisée pour toute l'application.
 * - withCredentials: true permet l'envoi automatique des cookies (JSESSIONID, XSRF-TOKEN).
 */
const api = axios.create({
  withCredentials: true
})

/**
 * Intercepteur de requête pour la protection CSRF.
 * Lit le cookie 'XSRF-TOKEN' (envoyé par Spring Security) et l'injecte dans le header 'X-XSRF-TOKEN'.
 */
api.interceptors.request.use(config => {
  const csrfToken = getCookie('XSRF-TOKEN')
  if (csrfToken) {
    config.headers['X-XSRF-TOKEN'] = csrfToken
  }
  return config
})

/**
 * Intercepteur de réponse pour gérer les erreurs d'authentification.
 * Si le serveur renvoie 401 ou 403, on redirige l'utilisateur vers la page de connexion.
 */


/**
 * Utilitaire pour extraire la valeur d'un cookie par son nom.
 */
function getCookie(name: string): string | null {
  const match = document.cookie.match(new RegExp('(^| )' + name + '=([^;]+)'))
  return (match && match[2]) ? decodeURIComponent(match[2]) : null
}

export default api
