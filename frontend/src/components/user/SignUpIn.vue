<script setup lang="ts">
import { ref } from 'vue'
import api from '../../services/api'
import { useRouter } from 'vue-router'
import { checkAuthStatus } from '../../auth'

const router = useRouter()

// --- Paramètres du Formulaire ---
// Définit si le formulaire est en mode connexion ou inscription
const isLogin = ref(true) // Mode Connexion (true) ou Inscription (false)
// Données saisies par l'utilisateur
const username = ref('')
const email = ref('')
const password = ref('')

// --- États de Retour ---
const errorMessage = ref('')
const successMessage = ref('')
const isLoading = ref(false)

/**
 * Bascule entre Login et Register.
 */
const toggleMode = () => {
  isLogin.value = !isLogin.value
  errorMessage.value = ''
  successMessage.value = ''
}

/**
 * Gère la soumission du formulaire de connexion ou d'inscription.
 * Envoie les données au backend et gère la redirection ou le changement d'état.
 */
const handleSubmit = async () => {
  errorMessage.value = ''
  successMessage.value = ''
  isLoading.value = true

  try {
    if (isLogin.value) {
      // Connexion
      await api.post('/auth/login', {
        username: username.value,
        password: password.value
      })
      // Au lieu d'un simple "true", on interroge le serveur pour valider la session JSESSIONID
      await checkAuthStatus()
      successMessage.value = 'Connexion réussie ! Redirection...'
      
      // Redirection après succès
      setTimeout(() => {
        router.push('/')
      }, 1000)
      
    } else {
      // Inscription
      await api.post('/auth/register', {
        username: username.value,
        email: email.value,
        password: password.value
      })
      successMessage.value = 'Inscription réussie ! Vous pouvez maintenant vous connecter.'
      
      // Bascule vers le mode login
      setTimeout(() => {
        isLogin.value = true
        successMessage.value = ''
        password.value = '' // On vide le mot de passe pour la sécurité
      }, 2000)
    }
  } catch (error: any) {
    if (error.response && error.response.data) {
      // Affiche directement le message d'erreur retourné par le backend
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

        <!-- Le champ email n'apparaît qu'en mode Inscription -->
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
  min-height: 70vh;
  padding: 20px;
}

.auth-card {
  background: white;
  width: 100%;
  max-width: 420px;
  border-radius: 12px;
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.08);
  padding: 40px;
  transition: all 0.3s ease;
}

.auth-header {
  text-align: center;
  margin-bottom: 30px;
}

.auth-header h2 {
  margin: 0 0 10px;
  color: #333;
  font-size: 1.8rem;
}

.auth-header .subtitle {
  color: #666;
  margin: 0;
}

.auth-form {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
  text-align: left;
}

.form-group label {
  font-weight: 600;
  font-size: 0.9rem;
  color: #444;
}

.input-wrapper {
  position: relative;
  display: flex;
  align-items: center;
}

.input-icon {
  position: absolute;
  left: 15px;
  color: #888;
}

.input-wrapper input {
  width: 100%;
  padding: 12px 15px 12px 42px;
  border: 1px solid #ddd;
  border-radius: 8px;
  font-size: 1rem;
  transition: border-color 0.2s, box-shadow 0.2s;
  box-sizing: border-box;
}

.input-wrapper input:focus {
  outline: none;
  border-color: #646cff;
  box-shadow: 0 0 0 3px rgba(100, 108, 255, 0.1);
}

.alert {
  padding: 12px 15px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  gap: 10px;
  font-weight: 500;
  font-size: 0.95rem;
  text-align: left;
}

.alert.error {
  background-color: #fee2e2;
  color: #b71c1c;
  border: 1px solid #ef9a9a;
}

.alert.success {
  background-color: #eef2ff;
  color: #4338ca;
  border: 1px solid #c7d2fe;
}

.submit-btn {
  background-color: #646cff;
  color: white;
  border: none;
  padding: 14px;
  border-radius: 8px;
  font-size: 1.05rem;
  font-weight: bold;
  cursor: pointer;
  transition: background-color 0.2s, transform 0.1s;
  margin-top: 10px;
  display: flex;
  justify-content: center;
  gap: 10px;
  align-items: center;
}

.submit-btn:hover:not(:disabled) {
  background-color: #535bf2;
}

.submit-btn:active:not(:disabled) {
  transform: translateY(2px);
}

.submit-btn:disabled {
  background-color: #c7d2fe;
  cursor: not-allowed;
}

.auth-footer {
  text-align: center;
  margin-top: 25px;
  font-size: 0.95rem;
  color: #666;
}

.toggle-link {
  color: #646cff;
  font-weight: 600;
  text-decoration: none;
  transition: color 0.2s;
}

.toggle-link:hover {
  color: #535bf2;
  text-decoration: underline;
}

/* =============================
   Mode Sombre (Night Mode)
   ============================= */
body.night-mode-body .auth-card {
  background: #2a2a2a;
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.3);
  border: 1px solid #444;
}

body.night-mode-body .auth-header h2 {
  color: #eee;
}

body.night-mode-body .auth-header .subtitle {
  color: #aaa;
}

body.night-mode-body .form-group label {
  color: #bbb;
}

body.night-mode-body .input-wrapper input {
  background-color: #333;
  border-color: #555;
  color: #eee;
}

body.night-mode-body .input-wrapper input:focus {
  border-color: #646cff;
  box-shadow: 0 0 0 3px rgba(100, 108, 255, 0.15);
}

body.night-mode-body .input-icon {
  color: #777;
}

body.night-mode-body .auth-footer {
  color: #aaa;
}

body.night-mode-body .toggle-link {
  color: #646cff;
}

body.night-mode-body .toggle-link:hover {
  color: #535bf2;
}

body.night-mode-body .alert.error {
  background-color: #3a1a1a;
  color: #ff8a80;
  border-color: #5c2323;
}

body.night-mode-body .alert.success {
  background-color: #1e1b4b;
  color: #c7d2fe;
  border-color: #312e81;
}
</style>
