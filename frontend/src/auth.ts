import { ref } from 'vue'
import axios from 'axios'

export const isAuthenticated = ref(false)

export const checkAuthStatus = async () => {
  try {
    const response = await axios.get('/auth/status')
    isAuthenticated.value = response.data.authenticated === true
  } catch (error) {
    isAuthenticated.value = false
  }
  return isAuthenticated.value
}
