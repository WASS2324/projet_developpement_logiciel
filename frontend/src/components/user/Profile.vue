<script setup lang="ts">
import { ref, onMounted } from 'vue'
import api from '../../services/api'
import ImageUpload from '../gallery/ImageUpload.vue'
import ImageGallery from '../gallery/ImageGallery.vue'

const name = ref('')
const email = ref('')
const errorMessage = ref('')
const activeTab = ref<'mine' | 'liked'>('mine')

// Force la mise à jour des galeries après un upload 
const refreshKey = ref(0)
const refreshGallery = () => {
  refreshKey.value++
}

const fetchProfile = async () => {
  try {
    const profileRes = await api.get("/auth/profile")
    if (profileRes.data.authenticated) {
       name.value = profileRes.data.username
       email.value = profileRes.data.email
    }
  } catch (error) {
    console.error(error)
    errorMessage.value = "Erreur lors de la récupération des données du profil."
  }
}

onMounted(() => {
  fetchProfile()
})
</script>

<template>
  <div class="profile-page">
    <!-- Header du Profil -->
    <div class="profile-header">
      <div class="header-main">
        <div class="user-avatar">
          <i class="fa-solid fa-circle-user"></i>
        </div>
        <div class="user-details">
          <h2 class="username">{{ name || 'Chargement...' }}</h2>
          <div class="email-box">
             <i class="fa-solid fa-envelope"></i>
             <span class="email-text">{{ email }}</span>
          </div>
        </div>
      </div>
      
      <!-- Upload simplifié intégré à droite -->
      <div class="header-actions">
        <ImageUpload @uploaded="refreshGallery" />
      </div>
    </div>

    <p v-if="errorMessage" class="error-banner">
      <i class="fa-solid fa-triangle-exclamation"></i> {{ errorMessage }}
    </p>

    <!-- Navigation des onglets avec icônes -->
    <div class="tabs-container">
      <button 
        :class="['tab-link', { active: activeTab === 'mine' }]" 
        @click="activeTab = 'mine'"
      >
        <i class="fa-solid fa-images"></i> Mes Créations
      </button>
      <button 
        :class="['tab-link', { active: activeTab === 'liked' }]" 
        @click="activeTab = 'liked'"
      >
        <i class="fa-solid fa-heart"></i> Mes Favoris
      </button>
    </div>

    <!-- Contenu des onglets -->
    <div class="gallery-section" :key="refreshKey">
      <ImageGallery 
        v-if="activeTab === 'mine'" 
        apiEndpoint="/images/mine" 
        title="" 
        :hideSearch="true" 
      />
      <ImageGallery 
        v-if="activeTab === 'liked'" 
        apiEndpoint="/images/favorites" 
        title="" 
        :hideSearch="true" 
      />
    </div>
  </div>
</template>

<style scoped>
.profile-page {
  display: flex;
  flex-direction: column;
  gap: 2.5rem;
  max-width: 1200px;
  margin: 0 auto;
}

.profile-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: rgba(255, 255, 255, 0.03);
  padding: 2rem;
  border-radius: 20px;
  border: 1px solid rgba(136, 136, 136, 0.15);
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.05);
}

.header-main {
  display: flex;
  align-items: center;
  gap: 1.5rem;
}

.user-avatar {
  font-size: 4rem;
  color: #646cff;
  line-height: 1;
}

.user-details {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}

.username {
  margin: 0;
  font-size: 2rem;
  font-weight: 800;
  color: inherit;
  letter-spacing: -0.02em;
}

.email-box {
  display: flex;
  align-items: center;
  gap: 8px;
  background: rgba(100, 108, 255, 0.1);
  color: #646cff;
  padding: 4px 12px;
  border-radius: 30px;
  font-size: 0.95rem;
  font-weight: 600;
}

.error-banner {
  background: #fff1f0;
  color: #ff4d4f;
  padding: 12px;
  border-radius: 12px;
  border: 1px solid #ffa39e;
  display: flex;
  align-items: center;
  gap: 10px;
  font-weight: bold;
}

.tabs-container {
  display: flex;
  gap: 1rem;
  border-bottom: 1px solid rgba(136, 136, 136, 0.2);
  padding-bottom: 0.5rem;
}

.tab-link {
  background: transparent;
  border: none;
  color: #888;
  font-size: 1.1rem;
  font-weight: 700;
  cursor: pointer;
  padding: 0.8rem 1.5rem;
  border-radius: 12px;
  transition: all 0.2s;
  display: flex;
  align-items: center;
  gap: 10px;
}

.tab-link:hover {
  color: #666;
  background: rgba(136, 136, 136, 0.05);
}

.tab-link.active {
  color: #646cff;
  background: rgba(100, 108, 255, 0.08);
}

.tab-link i {
  font-size: 1.2rem;
}

body.night-mode-body .profile-header {
  background: rgba(30, 41, 59, 0.3);
}

body.night-mode-body .username {
  color: #fff;
}

body.night-mode-body .tab-link {
  color: #aaa;
}

body.night-mode-body .tab-link:hover {
  color: #eee;
}

body.night-mode-body .tab-link.active {
  color: #818cf8;
  background: rgba(129, 140, 248, 0.1);
}

@media (max-width: 800px) {
  .profile-header {
    flex-direction: column;
    gap: 1.5rem;
    text-align: center;
    padding: 1.5rem;
  }
  .header-main {
    flex-direction: column;
  }
  .email-box {
    justify-content: center;
  }
}
</style>
