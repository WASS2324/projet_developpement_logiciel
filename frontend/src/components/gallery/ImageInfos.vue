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
    
    <!-- En-tête du panneau avec actions -->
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

    <!-- Message d'action éphémère -->
    <transition name="fade">
      <div v-if="actionMessage" :class="['floating-msg', { 'error': actionMessage.includes('Erreur') }]">
        <i class="fa-solid fa-circle-check" v-if="!actionMessage.includes('Erreur')"></i>
        <i class="fa-solid fa-circle-exclamation" v-else></i>
        {{ actionMessage }}
      </div>
    </transition>

    <!-- Contenu principal -->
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
  background: white;
  border: 1px solid #e2e8f0;
  padding: 1.5rem;
  border-radius: 20px;
  box-shadow: 0 10px 15px -3px rgba(0, 0, 0, 0.1);
  transition: all 0.3s ease;
}

.sticky-panel {
  position: sticky;
  top: 1.5rem;
  max-height: calc(100vh - 3rem);
  overflow-y: auto;
  border: 1px solid rgba(136, 136, 136, 0.15);
}

.sticky-panel::-webkit-scrollbar {
  width: 6px;
}
.sticky-panel::-webkit-scrollbar-thumb {
  background: rgba(136, 136, 136, 0.2);
  border-radius: 10px;
}

.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 1.5rem;
}

.panel-title {
  margin: 0;
  font-size: 1.25rem;
  font-weight: 700;
  color: #1e293b;
}

.panel-actions {
  display: flex;
  gap: 8px;
}

.action-icon-btn {
  width: 38px;
  height: 38px;
  border-radius: 10px;
  border: 1px solid #e2e8f0;
  background: white;
  color: #64748b;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.2s;
  font-size: 1.1rem;
}

.action-icon-btn:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 4px 6px rgba(0,0,0,0.05);
}

.action-icon-btn.download:hover {
  color: #1890ff;
  border-color: #1890ff;
  background: rgba(24, 144, 255, 0.05);
}

.action-icon-btn.delete:hover {
  color: #ff4d4f;
  border-color: #ff4d4f;
  background: rgba(255, 77, 79, 0.05);
}

.action-icon-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.floating-msg {
  background: #f0fdf4;
  color: #166534;
  padding: 10px 16px;
  border-radius: 10px;
  margin-bottom: 1rem;
  font-size: 0.9rem;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 8px;
  border: 1px solid #bbf7d0;
}

.floating-msg.error {
  background: #fef2f2;
  color: #991b1b;
  border-color: #fecaca;
}

.main-preview-container {
  position: relative;
  width: 100%;
  border-radius: 12px;
  overflow: hidden;
  background: #f8fafc;
  margin-bottom: 1.5rem;
  box-shadow: 0 4px 12px rgba(0,0,0,0.08);
}

.main-image-display {
  width: 100%;
  display: block;
  object-fit: contain;
  max-height: 400px;
  transition: transform 0.3s;
}

.image-meta-overlay {
  position: absolute;
  bottom: 10px;
  right: 10px;
  background: rgba(15, 23, 42, 0.7);
  color: white;
  padding: 4px 10px;
  border-radius: 6px;
  font-size: 0.75rem;
  font-weight: 700;
  backdrop-filter: blur(4px);
}

.meta-section {
  display: flex;
  flex-direction: column;
  gap: 1.25rem;
}

.panel-divider {
  border: 0;
  height: 1px;
  background: #e2e8f0;
  margin: 1.5rem 0;
}

/* Mode Nuit */
body.night-mode-body .image-details-panel {
  background: #1e293b;
  border-color: #334155;
  box-shadow: 0 10px 15px -3px rgba(0, 0, 0, 0.3);
}

body.night-mode-body .panel-title {
  color: #f1f5f9;
}

body.night-mode-body .action-icon-btn {
  background: #0f172a;
  border-color: #334155;
  color: #94a3b8;
}

body.night-mode-body .panel-divider {
  background: #334155;
}

body.night-mode-body .main-preview-container {
  background: #0f172a;
}

body.night-mode-body .floating-msg {
  background: rgba(22, 101, 52, 0.2);
  color: #4ade80;
  border-color: rgba(74, 222, 128, 0.3);
}

body.night-mode-body .floating-msg.error {
  background: rgba(153, 27, 27, 0.2);
  color: #f87171;
  border-color: rgba(248, 113, 113, 0.3);
}

@media (max-width: 1100px) {
  .sticky-panel {
    position: static;
    max-height: none;
  }
}

.fade-enter-active, .fade-leave-active {
  transition: opacity 0.3s;
}
.fade-enter-from, .fade-leave-to {
  opacity: 0;
}
</style>
