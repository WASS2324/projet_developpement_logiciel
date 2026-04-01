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
    <div class="profile-header">
      <div class="user-info">
        <h2>Profil de {{ name }}</h2>
        <p><strong>Email :</strong> <span class="badge">{{ email }}</span></p>
      </div>
      <div class="upload-wrapper">
        <ImageUpload @uploaded="refreshGallery" />
      </div>
    </div>

    <p v-if="errorMessage" class="error">{{ errorMessage }}</p>

    <!-- Navigation des onglets -->
    <div class="tabs">
      <button 
        :class="['tab-btn', { active: activeTab === 'mine' }]" 
        @click="activeTab = 'mine'"
      >
        Mes Uploads (Postés)
      </button>
      <button 
        :class="['tab-btn', { active: activeTab === 'liked' }]" 
        @click="activeTab = 'liked'"
      >
        Mes Favoris (Likés)
      </button>
    </div>

    <!-- Contenu des onglets (ImageGallery devient générique) -->
    <div class="tab-content" :key="refreshKey">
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
  gap: 2rem;
}

.profile-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: rgba(255, 255, 255, 0.05);
  padding: 1.5rem;
  border-radius: 12px;
  border: 1px solid rgba(136, 136, 136, 0.2);
}

.user-info h2 {
  margin: 0 0 0.5rem 0;
  color: #646cff;
}

.user-info p {
  margin: 0;
  font-size: 1.1rem;
}

.badge {
  background-color: #646cff;
  color: white;
  padding: 2px 8px;
  border-radius: 6px;
  font-weight: bold;
}

.error {
  color: red;
  font-weight: bold;
}

.tabs {
  display: flex;
  gap: 1rem;
  border-bottom: 2px solid rgba(136, 136, 136, 0.2);
  padding-bottom: 1rem;
}

.tab-btn {
  background: transparent;
  border: none;
  color: #666;
  font-size: 1.2rem;
  font-weight: bold;
  cursor: pointer;
  padding: 0.5rem 1rem;
  border-radius: 8px;
  transition: all 0.2s;
}

.tab-btn:hover {
  background: rgba(136, 136, 136, 0.1);
}

.tab-btn.active {
  color: #646cff;
  background: rgba(100, 108, 255, 0.1);
  box-shadow: 0 2px 5px rgba(0,0,0,0.1);
}

body.night-mode-body .profile-header {
  background: rgba(30, 41, 59, 0.4);
}

body.night-mode-body .tab-btn {
  color: #aaa;
}

body.night-mode-body .tab-btn.active {
  color: #818cf8;
  background: rgba(129, 140, 248, 0.15);
}

@media (max-width: 900px) {
  .profile-header {
    flex-direction: column;
    gap: 1rem;
    align-items: flex-start;
  }
}
</style>
