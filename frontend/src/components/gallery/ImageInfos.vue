<script setup lang="ts">
import { ref } from 'vue'
import api from '../../services/api'
import ImageKeywords from './ImageKeywords.vue'
import ImageSimilarity from './ImageSimilarity.vue'
import ImageSocial from './ImageSocial.vue'

const props = defineProps<{ imageId: number, imageName: string }>()

const emit = defineEmits<{
  (e: 'deleted'): void
  (e: 'message', text: string, isError: boolean): void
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

import { watch } from 'vue'
watch(() => props.imageId, () => {
  actionMessage.value = ""
})
</script>

<template>
  <div class="image-preview sticky-preview">
    <h3>Image sélectionnée</h3>

    <div class="action-buttons">
      <button
        class="delete-btn"
        @click="deleteImage"
        :disabled="isDeleting"
      >
        {{ isDeleting ? 'Suppression...' : 'Supprimer' }}
      </button>

      <button
        class="download-btn"
        @click="downloadImage"
        :disabled="isDownloading"
      >
        {{ isDownloading ? 'Téléchargement...' : 'Télécharger' }}
      </button>
    </div>

    <div class="preview-details">
      <img
        :src="`/images/${imageId}`"
        class="selected-image-main"
      />
      <ImageKeywords :imageId="imageId" />
    </div>

    <ImageSocial :imageId="imageId" />
    
    <hr class="preview-divider" />

    <ImageSimilarity :imageId="imageId" />
    
    <p v-if="actionMessage" :class="{ 'success-msg': actionMessage.includes('succès'), 'error-msg': actionMessage.includes('Erreur') }">
      {{ actionMessage }}
    </p>
  </div>
</template>

<style scoped>
.success-msg { color: green; margin-top: 15px; font-weight: bold; }
.error-msg { color: red; margin-top: 15px; font-weight: bold; }

.action-buttons {
  display: flex;
  gap: 10px;
  margin-bottom: 10px;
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

.download-btn {
  background-color: #1890ff;
  color: white;
  border: none;
  padding: 8px 16px;
  cursor: pointer;
  border-radius: 4px;
}
.download-btn:hover { background-color: #40a9ff; }

.sticky-preview {
  position: sticky;
  top: 1.5rem;
  max-height: calc(100vh - 3rem);
  overflow-y: auto;
  padding-right: 0.5rem;
}
.sticky-preview::-webkit-scrollbar {
  width: 6px;
}
.sticky-preview::-webkit-scrollbar-thumb {
  background: rgba(136, 136, 136, 0.2);
  border-radius: 10px;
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
  .sticky-preview {
    position: static;
    max-height: none;
  }
  .preview-details {
    flex-direction: row;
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
