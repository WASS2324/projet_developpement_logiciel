<script setup lang="ts">
import { ref, onMounted, computed, onUnmounted } from "vue"
import api from '../services/api'
import ImageInfos from './ImageInfos.vue'
import { isAuthenticated} from '../auth'

interface Image {
  id: number
  name: string
  keywords?: string[]
}

const props = withDefaults(defineProps<{
  apiEndpoint?: string
  title?: string
  hideSearch?: boolean
}>(), {
  apiEndpoint: '/images',
  title: 'Available images',
  hideSearch: false
})

const images = ref<Image[]>([])
const selectedId = ref<number | null>(null)

const searchQuery = ref("")
const searchById = ref(true)
const searchByName = ref(true)
const searchByKeyword = ref(true)

const currentPage = ref(1)
const itemsPerPage = 20

const visibleImages = computed(() => {
  return images.value.slice(0, currentPage.value * itemsPerPage)
})

const handleScroll = () => {
  // on regarde si on est proche du bas de la page
  const scrollY = window.scrollY
  const documentHeight = document.documentElement.scrollHeight
  const windowHeight = window.innerHeight
  
  if (scrollY + windowHeight >= documentHeight - 300) {
    if (visibleImages.value.length < images.value.length) {
      currentPage.value++
    }
  }
}

const fetchImages = async () => {
  try {
    const response = await api.get(props.apiEndpoint)
    images.value = response.data
    currentPage.value = 1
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
    const response = await api.post("/images/search", {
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
    currentPage.value = 1

  } catch (error) {
    console.error("Erreur recherche:", error)
  }
}

onMounted(() => {
  fetchImages()
  window.addEventListener("scroll", handleScroll)
})

onUnmounted(() => {
  window.removeEventListener("scroll", handleScroll)
})
</script>

<template>

<div class="gallery-container">

<div class="gallery-main-layout">
  
  <div class="gallery-left">
    <h2 v-if="props.title">{{ props.title }}</h2>

    <div class="search-group" v-if="!props.hideSearch">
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
        v-for="image in (visibleImages as Image[])" 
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
    <ImageInfos
      :imageId="selectedId"
      :imageName="images.find(img => img.id === selectedId)?.name || 'image.jpg'"
      @deleted="() => { selectedId = null; fetchImages() }"
    />
  </div>

</div>

</div>

</template>

<style scoped>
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

@media (max-width: 1100px) {
  .gallery-main-layout {
    flex-direction: column;
  }
  .gallery-right {
    width: 100%;
  }
}
</style>