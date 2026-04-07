import { ref, computed } from 'vue'
import axios from 'axios'

export const currentUserId = ref<number | null>(null)
export const currentUsername = ref<string | null>(null)
export const currentUserEmail = ref<string | null>(null)
export const isAuthenticated = computed(() => currentUserId.value !== null)

export const checkAuthStatus = async () => {
  try {
    const response = await axios.get('/auth/profile')
    currentUserId.value = response.data.id || null
    currentUsername.value = response.data.username || null
    currentUserEmail.value = response.data.email || null
  } catch (error) {
    currentUserId.value = null
    currentUsername.value = null
    currentUserEmail.value = null
  }
  return isAuthenticated.value
}
