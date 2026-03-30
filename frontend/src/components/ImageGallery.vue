<script setup lang="ts">
import { ref, watch, onMounted } from "vue"
import axios from "axios"
import ImageKeywords from './ImageKeywords.vue'
import ImageSimilarity from './ImageSimilarity.vue'
import ImageSocial from './ImageSocial.vue'
import { isAuthenticated} from '../auth'

interface Image {
  id: number
  name: string
  keywords?: string[]
}

const images = ref<Image[]>([])
const selectedId = ref<number | null>(null)

const searchQuery = ref("")
const searchById = ref(true)
const searchByName = ref(true)
const searchByKeyword = ref(true)

const uploadMessage = ref("")

const fetchImages = async () => {
  try {
    const response = await axios.get("/images")
    images.value = response.data
  } catch (error) {
    console.error("Erreur récupération images:", error)
  }
}

const searchImages = async () => {
  if (!searchQuery.value.trim()) {
    fetchImages()
    return
  }

  try {
    const response = await axios.post("/images/search", {
      query: searchQuery.value,
      searchId: searchById.value,
      searchName: searchByName.value,
      searchKeyword: searchByKeyword.value
    })

    const ids: number[] = response.data
    const all = images.value

    images.value = ids.map(
      id => all.find(img => img.id === id) ?? { id, name: `Image ${id}` }
    )

  } catch (error) {
    console.error("Erreur recherche:", error)
  }
}

const deleteImage = async () => {
  if (!selectedId.value) return

  try {
    await axios.delete(`/images/${selectedId.value}`)

    uploadMessage.value = "Image supprimée avec succès"

    selectedId.value = null
    fetchImages()

  } catch {
    uploadMessage.value = "Erreur suppression"
  }
}

const downloadImage = async () => {
  if (!selectedId.value) return

  try {
    const response = await axios.get(`/images/${selectedId.value}`, {
      responseType: "blob"
    })

    const url = window.URL.createObjectURL(new Blob([response.data]))

    const link = document.createElement("a")
    link.href = url

    const img = images.value.find(i => i.id === selectedId.value)
    const fileName = img?.name || `image_${selectedId.value}.jpg`

    link.setAttribute("download", fileName)

    document.body.appendChild(link)
    link.click()
    link.remove()

    window.URL.revokeObjectURL(url)

  } catch {
    uploadMessage.value = "Erreur téléchargement"
  }
}

onMounted(fetchImages)

watch(selectedId, () => {
  uploadMessage.value = ""
})
</script>

<template>

<div class="gallery-container">

<div class="gallery-main-layout">
  
  <div class="gallery-left">
    <h2>Available images</h2>

    <div class="search-group">
      <div class="search-bar-row">
        <input
          class="search-input"
          v-model="searchQuery"
          placeholder="Rechercher..."
          @keyup.enter="searchImages"
        />

        <div class="search-options">
          <label class="search-type-label">Type :</label>
          <label><input type="checkbox" v-model="searchById"> ID</label>
          <label><input type="checkbox" v-model="searchByName"> Nom</label>
          <label><input type="checkbox" v-model="searchByKeyword"> Keyword</label>
        </div>
      </div>

      <div class="search-buttons">
        <button @click="searchImages">Rechercher</button>
        <button class="reset-btn" @click="() => { searchQuery=''; fetchImages() }">Réinitialiser</button>
      </div>
    </div>

    <div class="image-grid">
      <div 
        v-for="image in (images as Image[])" 
        :key="image.id" 
        class="image-card"
        :class="{ 'is-selected': selectedId === image.id }"
        @click="selectedId = image.id"
      >
        <div class="card-img-wrapper">
          <img :src="`/images/${image.id}`" :alt="image.name" loading="lazy" />
        </div>
        <div class="card-info">
          <span class="image-name">{{ image.name }} ({{ image.id }})</span>
        </div>
      </div>
    </div>
  </div>

  <div class="gallery-right" v-if="selectedId">
    <div class="image-preview sticky-preview">
      <h3>Image sélectionnée</h3>

      <div class="action-buttons">
        <button
          class="delete-btn"
          @click="deleteImage"
        >
          Supprimer
        </button>

        <button
          class="download-btn"
          @click="downloadImage"
        >
          Télécharger
        </button>
      </div>

      <div class="preview-details">
        <img
          :src="`/images/${selectedId}`"
          class="selected-image-main"
        />
        <ImageKeywords :imageId="selectedId" />
        
      </div>
      <template v-if="isAuthenticated">
          <ImageSocial :imageId="selectedId" />
        </template>
      <hr class="preview-divider" />

      <ImageSimilarity :imageId="selectedId" />
      
    </div>
  </div>

</div>

<p v-if="uploadMessage" :class="{ 'success-msg': uploadMessage.includes('succès'), 'error-msg': uploadMessage.includes('Erreur') }">
{{ uploadMessage }}
</p>

</div>

</template>

<style scoped>
.success-msg { color: green; }
.error-msg { color: red; }

.search-input {
  flex: 1;
  padding: 8px;
  box-sizing: border-box;
}

.search-bar-row {
  display: flex;
  gap: 12px;
  align-items: center;
}

.search-type-label {
  font-weight: 600;
  margin-right: 4px;
}

.search-group {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-bottom: 12px;
}

.search-options {
  display: flex;
  gap: 12px;
  align-items: center;
}

.delete-btn {
  background-color: #ff4d4f;
  color: white;
  border: none;
  padding: 8px 16px;
  cursor: pointer;
  border-radius: 4px;
}
.delete-btn:hover { background-color: #ff7875; }

.action-buttons {
  display: flex;
  gap: 10px;
  margin-bottom: 10px;
}

.download-btn {
  background-color: #1890ff;
  color: white;
  border: none;
  padding: 8px 16px;
  cursor: pointer;
  border-radius: 4px;
}
.download-btn:hover { background-color: #40a9ff; }

.reset-btn {
  background-color: transparent;
  border: 1px solid rgba(136,136,136,0.4);
  padding: 6px 12px;
  border-radius: 4px;
  cursor: pointer;
  color: inherit;
}

.gallery-main-layout {
  display: flex;
  gap: 2.5rem;
  align-items: flex-start;
}

.gallery-left {
  flex: 1;
  min-width: 0;
}

.gallery-right {
  width: 700px;
  flex-shrink: 0;
}

.sticky-preview {
  position: sticky;
  top: 1.5rem;
  max-height: calc(100vh - 3rem);
  overflow-y: auto;
  padding-right: 0.5rem;
}

/* Custom scrollbar for sticky preview if needed */
.sticky-preview::-webkit-scrollbar {
  width: 6px;
}
.sticky-preview::-webkit-scrollbar-thumb {
  background: rgba(136, 136, 136, 0.2);
  border-radius: 10px;
}

.image-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
  gap: 1.25rem;
  margin-bottom: 2rem;
}

.image-card {
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(136, 136, 136, 0.2);
  border-radius: 12px;
  overflow: hidden;
  cursor: pointer;
  transition: transform 0.3s, box-shadow 0.3s, border-color 0.3s;
  display: flex;
  flex-direction: column;
}

.image-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 10px 20px rgba(0,0,0,0.1);
  border-color: #646cff;
}

.image-card.is-selected {
  border-color: #646cff;
  box-shadow: 0 0 0 2px #646cff;
  background: rgba(100, 108, 255, 0.1);
}

.card-img-wrapper {
  aspect-ratio: 1;
  overflow: hidden;
  background: rgba(0,0,0,0.05);
  display: flex;
  align-items: center;
  justify-content: center;
}

.card-img-wrapper img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s;
}

.image-card:hover .card-img-wrapper img {
  transform: scale(1.1);
}

.card-info {
  padding: 0.75rem;
  text-align: center;
}

.image-name {
  font-size: 0.9rem;
  font-weight: 500;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  display: block;
}

body.night-mode-body .image-card {
  background: rgba(255, 255, 255, 0.03);
  border-color: rgba(255, 255, 255, 0.1);
}

body.night-mode-body .image-card:hover {
  background: rgba(255, 255, 255, 0.05);
}

body.night-mode-body .search-input {
   background-color: #2a2a2a;
   color: #e0e0e0;
   border-color: rgba(255,255,255,0.3);
}

body.night-mode-body button:not(.delete-btn):not(.download-btn) {
    background-color: #333;
    color: #e0e0e0;
    border: 1px solid rgba(255,255,255,0.3);
}

body.night-mode-body button:not(.delete-btn):not(.download-btn):hover {
    background-color: #444;
}

.image-preview {
   background: rgba(255, 255, 255, 0.05);
   border: 1px solid rgba(136, 136, 136, 0.2);
   padding: 1.5rem;
   border-radius: 16px;
}

body.night-mode-body .image-preview {
  background: rgba(30, 41, 59, 0.4);
}

.preview-details {
  display: flex;
  gap: 1.5rem;
  margin-bottom: 2rem;
  align-items: flex-start;
}

.selected-image-main {
  width: 280px;
  flex-shrink: 0;
  object-fit: contain;
  border-radius: 12px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.2);
}

.preview-details > :not(.selected-image-main) {
  flex: 1;
  min-width: 0;
}

.preview-divider {
  border: 0;
  height: 1px;
  background: rgba(136, 136, 136, 0.2);
  margin: 1.5rem 0;
}

@media (max-width: 1400px) {
  .preview-details {
    flex-direction: column;
  }
  .selected-image-main {
    width: 100%;
    max-height: 300px;
  }
}

@media (max-width: 1100px) {
  .gallery-main-layout {
    flex-direction: column;
  }
  .gallery-right {
    width: 100%;
  }
  .sticky-preview {
    position: static;
    max-height: none;
  }
  .preview-details {
    flex-direction: row; /* Allow side-by-side again when column is full width */
  }
  .selected-image-main {
    width: 300px;
  }
}

@media (max-width: 700px) {
  .preview-details {
    flex-direction: column;
  }
  .selected-image-main {
    width: 100%;
  }
}
</style>