<script setup lang="ts">
import { ref } from 'vue'
import api from '../../services/api'
import { useRouter } from 'vue-router'
import { checkAuthStatus } from '../../auth'

const router = useRouter()

// --- Form parameters ---
// Determines whether the form is in login or registration mode
const isLogin = ref(true) // Login mode (true) or Registration mode (false)
// Data entered by the user
const username = ref('')
const email = ref('')
const password = ref('')

// --- Feedback states ---
const errorMessage = ref('')
const successMessage = ref('')
const isLoading = ref(false)

/**
 * Toggles between Login and Register mode.
 */
const toggleMode = () => {
  isLogin.value = !isLogin.value
  errorMessage.value = ''
  successMessage.value = ''
}

/**
 * Handles form submission for login or registration.
 * Sends data to the backend and manages redirection or state changes.
 */
const handleSubmit = async () => {
  errorMessage.value = ''
  successMessage.value = ''
  isLoading.value = true

  try {
    if (isLogin.value) {
      // Login
      await api.post('/auth/login', {
        username: username.value,
        password: password.value
      })
      // Query the server to validate the JSESSIONID session instead of a simple flag
      await checkAuthStatus()
      successMessage.value = 'Connexion réussie ! Redirection...'
      
      // Redirect after success
      setTimeout(() => {
        router.push('/')
      }, 1000)
      
    } else {
      // Registration
      await api.post('/auth/register', {
        username: username.value,
        email: email.value,
        password: password.value
      })
      successMessage.value = 'Inscription réussie ! Vous pouvez maintenant vous connecter.'
      
      // Switch back to login mode
      setTimeout(() => {
        isLogin.value = true
        successMessage.value = ''
        password.value = '' // Clear the password for security
      }, 2000)
    }
  } catch (error: any) {
    if (error.response && error.response.data) {
      // Display the error message returned by the backend directly
      errorMessage.value = error.response.data
    } else {
      errorMessage.value = 'Une erreur inattendue est survenue au niveau du serveur.'
    }
  } finally {
    isLoading.value = false
  }
}
</script>

<template>
  <div class="auth-container">
    <div class="auth-card">
      <div class="auth-header">
        <h2>{{ isLogin ? 'Bon retour !' : 'Créer un compte' }}</h2>
        <p class="subtitle">{{ isLogin ? 'Connectez-vous à votre compte' : 'Rejoignez-nous dès maintenant' }}</p>
      </div>

      <form @submit.prevent="handleSubmit" class="auth-form">
        
        <div class="form-group">
          <label for="username">Nom d'utilisateur</label>
          <div class="input-wrapper">
            <i class="fa-solid fa-user input-icon"></i>
            <input 
              id="username" 
              type="text" 
              v-model="username" 
              required 
              placeholder="Votre pseudo"
            />
          </div>
        </div>

        <!-- The email field only appears in registration mode -->
        <div class="form-group" v-if="!isLogin">
          <label for="email">Adresse e-mail</label>
          <div class="input-wrapper">
            <i class="fa-solid fa-envelope input-icon"></i>
            <input 
              id="email" 
              type="email" 
              v-model="email" 
              required 
              placeholder="votre@email.com"
            />
          </div>
        </div>

        <div class="form-group">
          <label for="password">Mot de passe</label>
          <div class="input-wrapper">
            <i class="fa-solid fa-lock input-icon"></i>
            <input 
              id="password" 
              type="password" 
              v-model="password" 
              required 
              placeholder="••••••••"
            />
          </div>
        </div>

        <!-- Affichage des messages API selon retour du backend -->
        <div v-if="errorMessage" class="alert error">
          <i class="fa-solid fa-circle-exclamation"></i>
          <span>{{ errorMessage }}</span>
        </div>

        <div v-if="successMessage" class="alert success">
          <i class="fa-solid fa-circle-check"></i>
          <span>{{ successMessage }}</span>
        </div>

        <button type="submit" class="submit-btn" :disabled="isLoading">
          <span v-if="isLoading"><i class="fa-solid fa-spinner fa-spin"></i> Traitement...</span>
          <span v-else>{{ isLogin ? 'Se connecter' : "S'inscrire" }}</span>
        </button>
      </form>

      <div class="auth-footer">
        <p>
          {{ isLogin ? "Vous n'avez pas de compte ?" : "Vous avez déjà un compte ?" }}
          <a href="#" @click.prevent="toggleMode" class="toggle-link">
            {{ isLogin ? "S'inscrire" : "Se connecter" }}
          </a>
        </p>
      </div>
    </div>
  </div>
</template>

<style scoped>
.auth-container {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 72vh;
  padding: 24px;
}

.auth-card {
  background: var(--bg-elevated);
  width: 100%;
  max-width: 400px;
  border-radius: var(--r-xl);
  box-shadow: var(--shadow-lg);
  border: 1px solid var(--border);
  padding: 40px 36px;
}

/* Header */
.auth-header {
  text-align: center;
  margin-bottom: 28px;
}

.auth-header h2 {
  font-size: 1.6rem;
  color: var(--text);
  margin-bottom: 6px;
}

.auth-header .subtitle {
  color: var(--text-muted);
  font-size: 0.9rem;
  margin: 0;
}

/* Form */
.auth-form {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 6px;
  text-align: left;
}

.form-group label {
  font-weight: 600;
  font-size: 0.82rem;
  color: var(--text-secondary);
  letter-spacing: 0.01em;
}

.input-wrapper {
  position: relative;
  display: flex;
  align-items: center;
}

.input-icon {
  position: absolute;
  left: 13px;
  color: var(--text-muted);
  font-size: 0.9rem;
  pointer-events: none;
}

.input-wrapper input {
  width: 100%;
  padding: 11px 14px 11px 38px;
  border: 1px solid var(--border);
  border-radius: var(--r-md);
  font-size: 0.925rem;
  font-family: inherit;
  background: var(--bg-input);
  color: var(--text);
  box-sizing: border-box;
  transition: border-color var(--t) var(--ease), box-shadow var(--t) var(--ease);
}

.input-wrapper input::placeholder {
  color: var(--text-muted);
}

.input-wrapper input:focus {
  outline: none;
  border-color: var(--accent);
  box-shadow: 0 0 0 3px var(--accent-ring);
}

/* Alerts */
.alert {
  padding: 11px 14px;
  border-radius: var(--r-md);
  display: flex;
  align-items: center;
  gap: 9px;
  font-weight: 500;
  font-size: 0.875rem;
  text-align: left;
  border: 1px solid transparent;
}

.alert.error {
  background: var(--danger-subtle);
  color: var(--danger);
  border-color: var(--danger-border);
}

.alert.success {
  background: var(--accent-subtle);
  color: var(--accent);
  border-color: var(--accent-ring);
}

/* Submit */
.submit-btn {
  background: var(--accent);
  color: #fff;
  border: none;
  padding: 13px 20px;
  border-radius: var(--r-md);
  font-family: inherit;
  font-size: 0.95rem;
  font-weight: 600;
  cursor: pointer;
  transition: background var(--t) var(--ease), transform var(--t) var(--ease);
  margin-top: 4px;
  display: flex;
  justify-content: center;
  gap: 9px;
  align-items: center;
}

.submit-btn:hover:not(:disabled) {
  background: var(--accent-hover);
}

.submit-btn:active:not(:disabled) {
  transform: translateY(1px);
}

.submit-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

/* Footer */
.auth-footer {
  text-align: center;
  margin-top: 22px;
  font-size: 0.875rem;
  color: var(--text-muted);
}

.toggle-link {
  color: var(--accent);
  font-weight: 600;
  text-decoration: none;
  transition: color var(--t) var(--ease);
}

.toggle-link:hover {
  color: var(--accent-hover);
  text-decoration: underline;
}
</style>
