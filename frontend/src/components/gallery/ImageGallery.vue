<script setup lang="ts">
/**
 * Composant ImageGallery
 * Gère l'affichage de la grille d'images avec défilement infini et recherche.
 */
import { ref, onMounted, computed, onUnmounted } from "vue"
import api from '../../services/api'
import ImageInfos from './ImageInfos.vue'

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

/**
 * Gère le défilement infini (Infinite Scroll).
 * Charge plus d'images quand on arrive en bas de la page.
 */
const handleScroll = () => {
  const scrollY = window.scrollY
  const documentHeight = document.documentElement.scrollHeight
  const windowHeight = window.innerHeight
  
  if (scrollY + windowHeight >= documentHeight - 300) {
    if (visibleImages.value.length < images.value.length) {
      currentPage.value++
    }
  }
}

/**
 * Récupère la liste initiale des images depuis le serveur.
 */
const fetchImages = async () => {
  try {
    const response = await api.get(props.apiEndpoint)
    images.value = response.data
    currentPage.value = 1
  } catch (error) {
    console.error("Erreur récupération images:", error)
  }
}

/**
 * Recherche des images selon les filtres sélectionnés (ID, Nom, Mot-clé).
 */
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

    // On reconstruit la liste en filtrant par les IDs retournés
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

    <div class="search-wrapper" v-if="!props.hideSearch">
      <div class="search-main-bar">
        <!-- Actions à gauche -->
        <div class="search-left-actions">
          <button @click="searchImages" class="search-icon-btn action-search" title="Rechercher">
            <i class="fa-solid fa-magnifying-glass"></i>
          </button>
          <button @click="() => { searchQuery=''; fetchImages() }" class="search-icon-btn action-reset" title="Réinitialiser">
            <i class="fa-solid fa-rotate-left"></i>
          </button>
        </div>

        <!-- Input central -->
        <input
          class="modern-search-input"
          v-model="searchQuery"
          placeholder="Rechercher une image..."
          @keyup.enter="searchImages"
        />

        <!-- Sélecteur de type à droite -->
        <div class="search-type-selector">
          <button 
            :class="['type-pill', { active: searchById }]" 
            @click="searchById = !searchById"
            title="Chercher par ID"
          >
            ID
          </button>
          <button 
            :class="['type-pill', { active: searchByName }]" 
            @click="searchByName = !searchByName"
            title="Chercher par Nom"
          >
            Nom
          </button>
          <button 
            :class="['type-pill', { active: searchByKeyword }]" 
            @click="searchByKeyword = !searchByKeyword"
            title="Chercher par Mot-clé"
          >
            Mot-clé
          </button>
        </div>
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
    <div class="sidebar-header-actions">
      <button class="close-sidebar-btn" @click="selectedId = null">
        <i class="fa-solid fa-xmark"></i> Fermer les détails
      </button>
    </div>
    <ImageInfos
      :imageId="selectedId"
      :imageName="images.find(img => img.id === selectedId)?.name || 'image.jpg'"
      :ownerId="(images.find(img => img.id === selectedId) as any)?.userId"
      @deleted="() => { selectedId = null; fetchImages() }"
      @select="(id) => selectedId = id"
    />
  </div>

</div>

</div>

</template>

<style scoped>
.search-wrapper {
  margin-bottom: 2rem;
  width: 100%;
}

.search-main-bar {
  display: flex;
  align-items: center;
  background: white;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  padding: 6px 12px;
  gap: 12px;
  box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.05), 0 2px 4px -1px rgba(0, 0, 0, 0.03);
  transition: all 0.3s ease;
}

.search-main-bar:focus-within {
  border-color: #646cff;
  box-shadow: 0 0 0 3px rgba(100, 108, 255, 0.1);
}

.search-left-actions {
  display: flex;
  gap: 4px;
}

.search-icon-btn {
  background: transparent;
  border: none;
  width: 32px;
  height: 32px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.2s;
  font-size: 1rem;
}

.action-search {
  color: #646cff;
}
.action-search:hover {
  background: rgba(100, 108, 255, 0.1);
}

.action-reset {
  color: #94a3b8;
}
.action-reset:hover {
  background: rgba(148, 163, 184, 0.1);
  color: #ef4444;
}

.modern-search-input {
  flex: 1;
  border: none;
  outline: none;
  font-size: 1rem;
  color: #1e293b;
  background: transparent;
  padding: 4px 0;
}

.search-type-selector {
  display: flex;
  background: #f1f5f9;
  padding: 3px;
  border-radius: 8px;
  gap: 2px;
}

.type-pill {
  border: none;
  background: transparent;
  padding: 4px 12px;
  font-size: 0.8rem;
  font-weight: 600;
  color: #64748b;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.2s;
  white-space: nowrap;
}

.type-pill:hover {
  color: #1e293b;
}

.type-pill.active {
  background: white;
  color: #646cff;
  box-shadow: 0 1px 3px rgba(0,0,0,0.1);
}

/* Mode Nuit */
body.night-mode-body .search-main-bar {
  background: #1e293b;
  border-color: #334155;
  box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.2);
}

body.night-mode-body .modern-search-input {
  color: #f1f5f9;
}

body.night-mode-body .search-type-selector {
  background: #0f172a;
}

body.night-mode-body .type-pill {
  color: #94a3b8;
}

body.night-mode-body .type-pill.active {
  background: #334155;
  color: #818cf8;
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

@media (max-width: 1100px) {
  .gallery-main-layout {
    flex-direction: column;
  }
  .gallery-right {
    width: 100%;
  }
}
.sidebar-header-actions {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 10px;
}

.close-sidebar-btn {
  background: #f1f5f9;
  border: 1px solid #e2e8f0;
  padding: 6px 12px;
  border-radius: 8px;
  font-size: 0.85rem;
  font-weight: 600;
  color: #64748b;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 8px;
  transition: all 0.2s;
}

.close-sidebar-btn:hover {
  background: #e2e8f0;
  color: #1e293b;
}

body.night-mode-body .close-sidebar-btn {
  background: #1e293b;
  border-color: #334155;
  color: #94a3b8;
}
</style>