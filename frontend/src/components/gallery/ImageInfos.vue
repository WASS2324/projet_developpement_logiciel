<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import api from '../../services/api'
import ImageKeywords from './ImageKeywords.vue'
import ImageSimilarity from './ImageSimilarity.vue'
import ImageSocial from './ImageSocial.vue'
import { currentUserId } from '../../auth'

const props = defineProps<{ 
  imageId: number, 
  imageName: string,
  ownerId?: number | null 
}>()

const isOwner = computed(() => {
  return currentUserId.value !== null && props.ownerId === currentUserId.value
})

const emit = defineEmits<{
  (e: 'deleted'): void
  (e: 'message', text: string, isError: boolean): void
  (e: 'select', id: number): void
}>()

const isDeleting = ref(false)
const isDownloading = ref(false)
const actionMessage = ref("")

const displayMessage = (text: string) => {
  actionMessage.value = text
  setTimeout(() => { actionMessage.value = "" }, 3000)
}

const deleteImage = async () => {
  if (!props.imageId || isDeleting.value) return
  isDeleting.value = true
  try {
    await api.delete(`/images/${props.imageId}`)
    displayMessage("Image supprimée avec succès")
    emit('deleted')
  } catch (error: any) {
    if (error.response && error.response.data && typeof error.response.data === 'string') {
      displayMessage(error.response.data)
    } else {
      displayMessage("Erreur suppression")
    }
  } finally {
    isDeleting.value = false
  }
}

const downloadImage = async () => {
  if (!props.imageId || isDownloading.value) return
  isDownloading.value = true
  try {
    const response = await api.get(`/images/${props.imageId}`, {
      responseType: "blob"
    })
    const url = window.URL.createObjectURL(new Blob([response.data]))
    const link = document.createElement("a")
    link.href = url
    link.setAttribute("download", props.imageName)
    document.body.appendChild(link)
    link.click()
    link.remove()
    window.URL.revokeObjectURL(url)
  } catch (error: any) {
    if (error.response && error.response.data instanceof Blob) {
      const text = await error.response.data.text()
      displayMessage(text || "Erreur téléchargement")
    } else if (error.response && typeof error.response.data === 'string') {
      displayMessage(error.response.data)
    } else {
      displayMessage("Erreur téléchargement")
    }
  } finally {
    isDownloading.value = false
  }
}

watch(() => props.imageId, () => {
  actionMessage.value = ""
})
</script>

<template>
  <div class="image-details-panel sticky-panel">
    
    <!-- Panel header with action buttons -->
    <div class="panel-header">
      <h3 class="panel-title">Détails de l'image</h3>
      <div class="panel-actions">
        <button
          class="action-icon-btn download"
          @click="downloadImage"
          :disabled="isDownloading"
          title="Télécharger l'image"
        >
          <i class="fa-solid fa-download" v-if="!isDownloading"></i>
          <i class="fa-solid fa-spinner fa-spin" v-else></i>
        </button>
        <button
          v-if="isOwner"
          class="action-icon-btn delete"
          @click="deleteImage"
          :disabled="isDeleting"
          title="Supprimer l'image"
        >
          <i class="fa-solid fa-trash-can" v-if="!isDeleting"></i>
          <i class="fa-solid fa-spinner fa-spin" v-else></i>
        </button>
      </div>
    </div>

    <!-- Ephemeral action message -->
    <transition name="fade">
      <div v-if="actionMessage" :class="['floating-msg', { 'error': actionMessage.includes('Erreur') }]">
        <i class="fa-solid fa-circle-check" v-if="!actionMessage.includes('Erreur')"></i>
        <i class="fa-solid fa-circle-exclamation" v-else></i>
        {{ actionMessage }}
      </div>
    </transition>

    <!-- Main content -->
    <div class="panel-content">
      <div class="main-preview-container">
        <img
          :src="`/images/${imageId}`"
          class="main-image-display"
        />
        <div class="image-meta-overlay">
          ID: #{{ imageId }}
        </div>
      </div>

      <div class="meta-section">
        <ImageKeywords :imageId="imageId" />
        <ImageSocial :imageId="imageId" />
      </div>

      <hr class="panel-divider" />

      <div class="similarity-section-wrapper">
        <ImageSimilarity :imageId="imageId" @select="(id) => emit('select', id)" />
      </div>
    </div>
  </div>
</template>

<style scoped>
.image-details-panel {
  background: var(--bg-elevated);
  border: 1px solid var(--border);
  padding: 1.5rem;
  border-radius: var(--r-xl);
  box-shadow: var(--shadow-lg);
}

.sticky-panel {
  position: sticky;
  top: 80px;
  max-height: calc(100vh - 100px);
  overflow-y: auto;
  scrollbar-width: thin;
  scrollbar-color: var(--border) transparent;
}

.sticky-panel::-webkit-scrollbar {
  width: 5px;
}
.sticky-panel::-webkit-scrollbar-thumb {
  background: var(--border);
  border-radius: var(--r-full);
}

/* Header */
.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 1.25rem;
}

.panel-title {
  font-size: 1rem;
  font-weight: 700;
  color: var(--text);
  letter-spacing: -0.01em;
  text-transform: uppercase;
  font-size: 0.78rem;
  letter-spacing: 0.08em;
  color: var(--text-muted);
}

.panel-actions {
  display: flex;
  gap: 6px;
}

.action-icon-btn {
  width: 36px;
  height: 36px;
  border-radius: var(--r-md);
  border: 1px solid var(--border);
  background: var(--bg-elevated);
  color: var(--text-secondary);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: background var(--t) var(--ease), color var(--t) var(--ease),
              border-color var(--t) var(--ease), transform var(--t) var(--ease);
  font-size: 1rem;
}

.action-icon-btn:hover:not(:disabled) {
  transform: translateY(-2px);
}

.action-icon-btn.download:hover:not(:disabled) {
  color: var(--accent);
  border-color: var(--accent);
  background: var(--accent-subtle);
}

.action-icon-btn.delete:hover:not(:disabled) {
  color: var(--danger);
  border-color: var(--danger);
  background: var(--danger-subtle);
}

.action-icon-btn:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

/* Notification */
.floating-msg {
  background: var(--success-subtle);
  color: var(--success);
  padding: 10px 14px;
  border-radius: var(--r-md);
  margin-bottom: 1rem;
  font-size: 0.875rem;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 8px;
  border: 1px solid var(--success-border);
}

.floating-msg.error {
  background: var(--danger-subtle);
  color: var(--danger);
  border-color: var(--danger-border);
}

/* Image preview */
.main-preview-container {
  position: relative;
  width: 100%;
  border-radius: var(--r-lg);
  overflow: hidden;
  background: var(--bg-subtle);
  margin-bottom: 1.25rem;
  box-shadow: var(--shadow-sm);
}

.main-image-display {
  width: 100%;
  display: block;
  object-fit: contain;
  max-height: 380px;
}

.image-meta-overlay {
  position: absolute;
  bottom: 10px;
  right: 10px;
  background: rgba(10, 15, 30, 0.72);
  color: #fff;
  padding: 3px 10px;
  border-radius: var(--r-sm);
  font-size: 0.72rem;
  font-weight: 700;
  letter-spacing: 0.03em;
  backdrop-filter: blur(6px);
  -webkit-backdrop-filter: blur(6px);
}

/* Sections */
.meta-section {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.panel-divider {
  border: 0;
  height: 1px;
  background: var(--border);
  margin: 1.25rem 0;
}

/* Transitions */
@media (max-width: 1100px) {
  .sticky-panel {
    position: static;
    max-height: none;
  }
}

.fade-enter-active, .fade-leave-active {
  transition: opacity 0.25s var(--ease);
}
.fade-enter-from, .fade-leave-to {
  opacity: 0;
}
</style>
