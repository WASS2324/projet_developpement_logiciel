<script setup lang="ts">
import { ref, onMounted } from 'vue'
import api from '../services/api'
import ImageUpload from './ImageUpload.vue'
import ImageInfos from './ImageInfos.vue'

interface Image {
  id: number
  name: string
  keywords: string[]
}

const name = ref('')
const email = ref('')
const errorMessage = ref('')
const myImages = ref<Image[]>([])
const likedImages = ref<Image[]>([])

const selectedId = ref<number | null>(null)

const selectImage = (id: number) => {
  selectedId.value = id
}

const handleDeleted = () => {
  selectedId.value = null
  fetchData() // Rafraîchir les listes
}

const fetchData = async () => {
  try {
    const profileRes = await api.get("/auth/profile")
    if (profileRes.data.authenticated) {
       name.value = profileRes.data.username
       email.value = profileRes.data.email
    }

    const mineRes = await api.get("/images/mine")
    myImages.value = mineRes.data

    const likedRes = await api.get("/images/liked")
    likedImages.value = likedRes.data

  } catch (error) {
    console.error(error)
    errorMessage.value = "Erreur lors de la récupération des données du profil."
  }
}

onMounted(() => {
  fetchData()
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
        <ImageUpload @uploaded="fetchData" />
      </div>
    </div>

    <p v-if="errorMessage" class="error">{{ errorMessage }}</p>

    <div class="content-split">
      <!-- Section listes d'images -->
      <div class="galleries-section">
        
        <div class="gallery-block">
          <h3>Mes Images ({{ myImages.length }})</h3>
          <div v-if="myImages.length === 0" class="empty-msg">Aucune image postée.</div>
          <div v-else class="image-grid">
            <div 
              v-for="img in myImages" 
              :key="'mine-'+img.id" 
              class="image-card"
              :class="{ 'is-selected': selectedId === img.id }"
              @click="selectImage(img.id)"
            >
              <img :src="`/images/${img.id}`" loading="lazy" />
              <div class="image-name">{{ img.name }}</div>
            </div>
          </div>
        </div>

        <div class="gallery-block">
          <h3>Mes Images Favorites ({{ likedImages.length }})</h3>
          <div v-if="likedImages.length === 0" class="empty-msg">Aucune image dans vos favoris.</div>
          <div v-else class="image-grid">
            <div 
              v-for="img in likedImages" 
              :key="'liked-'+img.id" 
              class="image-card"
              :class="{ 'is-selected': selectedId === img.id }"
              @click="selectImage(img.id)"
            >
              <img :src="`/images/${img.id}`" loading="lazy" />
              <div class="image-name">{{ img.name }}</div>
            </div>
          </div>
        </div>

      </div>

      <!-- Section Détails -->
      <div class="details-section" v-if="selectedId">
        <ImageInfos 
          :imageId="selectedId" 
          :imageName="'Image'" 
          @deleted="handleDeleted"
        />
      </div>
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

.content-split {
  display: flex;
  gap: 2rem;
  align-items: flex-start;
}

.galleries-section {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 2rem;
}

.details-section {
  width: 350px;
  flex-shrink: 0;
}

.gallery-block {
  background: rgba(255, 255, 255, 0.05);
  padding: 1.5rem;
  border-radius: 12px;
  border: 1px solid rgba(136, 136, 136, 0.2);
}

.gallery-block h3 {
  margin-top: 0;
  border-bottom: 2px solid rgba(136, 136, 136, 0.2);
  padding-bottom: 0.5rem;
}

.empty-msg {
  color: #888;
  font-style: italic;
}

.image-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(140px, 1fr));
  gap: 15px;
  margin-top: 1rem;
}

.image-card {
  position: relative;
  background: white;
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s;
  display: flex;
  flex-direction: column;
}

.image-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 4px 12px rgba(0,0,0,0.15);
}

.is-selected {
  outline: 3px solid #646cff;
  transform: translateY(-3px);
}

.image-card img {
  width: 100%;
  height: 140px;
  object-fit: cover;
  display: block;
}

.image-name {
  padding: 8px;
  text-align: center;
  font-size: 0.85rem;
  color: #333;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

body.night-mode-body .profile-header,
body.night-mode-body .gallery-block {
  background: rgba(30, 41, 59, 0.4);
}

body.night-mode-body .image-card {
  background: #2a2a2a;
}

body.night-mode-body .image-name {
  color: #eee;
}

@media (max-width: 900px) {
  .content-split {
    flex-direction: column;
  }
  .details-section {
    width: 100%;
  }
  .profile-header {
    flex-direction: column;
    gap: 1rem;
    align-items: flex-start;
  }
}
</style>
