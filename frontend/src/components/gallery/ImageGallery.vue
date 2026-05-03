<script setup lang="ts">
/**
 * ImageGallery component
 * Manages the image grid display with infinite scrolling and search.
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
 * Handles infinite scrolling.
 * Loads more images when the bottom of the page is reached.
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
 * Fetches the initial list of images from the server.
 */
const fetchImages = async () => {
  try {
    const response = await api.get(props.apiEndpoint)
    images.value = response.data
    currentPage.value = 1
  } catch (error) {
    console.error("Error fetching images:", error)
  }
}

/**
 * Searches images according to the selected filters (ID, Name, Keyword).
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

    // Rebuild the list by filtering with the returned IDs
    images.value = ids.map(
      id => all.find(img => img.id === id) ?? { id, name: `Image ${id}` }
    )
    currentPage.value = 1

  } catch (error) {
    console.error("Error during search:", error)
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
/* === Search bar ======================================================== */

.search-wrapper {
  margin-bottom: 1.75rem;
  width: 100%;
}

.search-main-bar {
  display: flex;
  align-items: center;
  background: var(--bg-elevated);
  border: 1px solid var(--border);
  border-radius: var(--r-lg);
  padding: 6px 10px;
  gap: 10px;
  box-shadow: var(--shadow-sm);
  transition: border-color var(--t) var(--ease), box-shadow var(--t) var(--ease);
}

.search-main-bar:focus-within {
  border-color: var(--accent);
  box-shadow: 0 0 0 3px var(--accent-ring);
}

.search-left-actions {
  display: flex;
  gap: 2px;
}

.search-icon-btn {
  background: transparent;
  border: none;
  width: 32px;
  height: 32px;
  border-radius: var(--r-sm);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: background var(--t) var(--ease), color var(--t) var(--ease);
  font-size: 0.95rem;
}

.action-search {
  color: var(--accent);
}
.action-search:hover {
  background: var(--accent-subtle);
}

.action-reset {
  color: var(--text-muted);
}
.action-reset:hover {
  background: var(--danger-subtle);
  color: var(--danger);
}

.modern-search-input {
  flex: 1;
  border: none;
  outline: none;
  font-size: 0.925rem;
  font-family: inherit;
  color: var(--text);
  background: transparent;
  padding: 4px 0;
}

.modern-search-input::placeholder {
  color: var(--text-muted);
}

.search-type-selector {
  display: flex;
  background: var(--bg-subtle);
  padding: 3px;
  border-radius: var(--r-sm);
  gap: 2px;
}

.type-pill {
  border: none;
  background: transparent;
  padding: 4px 10px;
  font-size: 0.78rem;
  font-weight: 600;
  font-family: inherit;
  color: var(--text-muted);
  border-radius: 4px;
  cursor: pointer;
  transition: background var(--t) var(--ease), color var(--t) var(--ease);
  white-space: nowrap;
  letter-spacing: 0.01em;
}

.type-pill:hover {
  color: var(--text);
}

.type-pill.active {
  background: var(--bg-elevated);
  color: var(--accent);
  box-shadow: var(--shadow-xs);
}

/* === Layout ============================================================ */

.gallery-main-layout {
  display: flex;
  gap: 2rem;
  align-items: flex-start;
}

.gallery-left {
  flex: 1;
  min-width: 0;
}

.gallery-right {
  width: 680px;
  flex-shrink: 0;
}

/* === Grid ============================================================== */

.image-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
  gap: 1rem;
  margin-bottom: 2rem;
}

.image-card {
  background: var(--bg-elevated);
  border: 1px solid var(--border);
  border-radius: var(--r-lg);
  overflow: hidden;
  cursor: pointer;
  transition: transform 0.25s var(--ease), box-shadow 0.25s var(--ease), border-color 0.25s var(--ease);
  display: flex;
  flex-direction: column;
}

.image-card:hover {
  transform: translateY(-4px);
  box-shadow: var(--shadow-md);
  border-color: var(--accent);
}

.image-card.is-selected {
  border-color: var(--accent);
  box-shadow: 0 0 0 2px var(--accent), var(--shadow-sm);
  background: var(--accent-subtle);
}

.card-img-wrapper {
  aspect-ratio: 1;
  overflow: hidden;
  background: var(--bg-subtle);
}

.card-img-wrapper img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.45s var(--ease);
  display: block;
}

.image-card:hover .card-img-wrapper img {
  transform: scale(1.07);
}

.card-info {
  padding: 10px 12px;
}

.image-name {
  font-size: 0.8rem;
  font-weight: 500;
  color: var(--text-secondary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  display: block;
}

/* === Sidebar controls ================================================== */

.sidebar-header-actions {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 12px;
}

.close-sidebar-btn {
  background: var(--bg-subtle);
  border: 1px solid var(--border);
  padding: 6px 14px;
  border-radius: var(--r-md);
  font-size: 0.82rem;
  font-weight: 600;
  font-family: inherit;
  color: var(--text-secondary);
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 7px;
  transition: background var(--t) var(--ease), color var(--t) var(--ease), border-color var(--t) var(--ease);
}

.close-sidebar-btn:hover {
  background: var(--border);
  color: var(--text);
}

/* === Responsive ======================================================== */

@media (max-width: 1100px) {
  .gallery-main-layout {
    flex-direction: column;
  }
  .gallery-right {
    width: 100%;
  }
}
</style>