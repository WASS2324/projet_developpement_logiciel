<script setup lang="ts">
/**
 * ImageSimilarity component
 * Manages the search and display of similar images (whole image or sub-region/ROI).
 */
import { ref, watch } from "vue"
import api from '../../services/api'

const emit = defineEmits<{
  (e: 'select', id: number): void
}>()

const props = defineProps<{
  imageId: number | null // ID of the reference image for the search
}>()

// --- General state variables ---
const similarImages = ref<{id:number,score:number}[]>([]) // List of similarity results
const simCount = ref(5) // Maximum number of similar images to return
const descriptor = ref("rgb") // Descriptor algorithm in use (rgb, hsv, gradient)
const error = ref("") // Error message for the user

// --- ROI (Region Of Interest) variables ---
const isRoiMode = ref(false) // Toggle for the region selection interface
const roiCanvas = ref<HTMLCanvasElement | null>(null) // Reference to the drawing canvas
const imageRef = ref<HTMLImageElement | null>(null) // Reference to the displayed image element

// Selection rectangle drawing state
const isDrawing = ref(false)
const startX = ref(0) // Starting X position
const startY = ref(0) // Starting Y position
const currentW = ref(0) // Current rectangle width
const currentH = ref(0) // Current rectangle height

/**
 * Searches for similar images based on the entire reference image.
 * Calls the backend endpoint `/images/{id}/similar` with the selected parameters.
 */
const fetchSimilarImages = async () => {
  if (!props.imageId) return
  try {
    error.value = ""
    similarImages.value = []
    const response = await api.get(`/images/${props.imageId}/similar`, {
      params: { number: simCount.value, descriptor: descriptor.value }
    })
    similarImages.value = response.data
  } catch (e:any) {
    handleError(e)
  }
}

/**
 * Searches for similar images based on a sub-region of the image (ROI / Region Of Interest).
 * Converts display pixels (canvas) to actual source image pixels
 * to send the correct crop coordinates to the backend.
 */
const fetchSimilarImagesROI = async () => {
  if (!props.imageId || currentW.value <= 0 || currentH.value <= 0) {
    error.value = "Veuillez dessiner une zone valide sur l'image."
    return
  }
  
  // Compute the display-to-source scale ratio
  const img = imageRef.value!
  const canvas = roiCanvas.value!

  const scaleX = img.naturalWidth / canvas.width
  const scaleY = img.naturalHeight / canvas.height

  // Convert screen pixels to actual file pixels
  const realX = Math.round(startX.value * scaleX)
  const realY = Math.round(startY.value * scaleY)
  const realW = Math.round(currentW.value * scaleX)
  const realH = Math.round(currentH.value * scaleY)

  try {
    error.value = ""
    similarImages.value = []
    const response = await api.get(`/images/${props.imageId}/similar-roi`, {
      params: {
        x: realX, y: realY, w: realW, h: realH,
        number: simCount.value, descriptor: descriptor.value
      }
    })
    similarImages.value = response.data
    isRoiMode.value = false // Close drawing mode after the search
  } catch (e:any) {
    handleError(e)
  }
}

/**
 * Centralizes error handling for API call failures.
 */
const handleError = (e:any) => {
  if (e.response?.status === 400) error.value = "Descripteur invalide ou zone hors limite"
  else error.value = "Erreur de recherche de similarité"
}

// --- Canvas drawing logic ---

/**
 * Matches the canvas size to the displayed image in the DOM.
 * This ensures the drawn region corresponds exactly to the displayed image.
 */
const matchCanvasSize = () => {
  if (imageRef.value && roiCanvas.value) {
    roiCanvas.value.width = imageRef.value.clientWidth
    roiCanvas.value.height = imageRef.value.clientHeight
    clearCanvas()
  }
}

/**
 * Toggles the ROI drawing interface.
 * Adjusts the canvas size after the image is displayed and scrolls to it.
 */
const toggleRoiMode = () => {
  isRoiMode.value = !isRoiMode.value
  if (isRoiMode.value) {
    // Wait briefly for the image to appear before reading its dimensions
    setTimeout(() => {
      matchCanvasSize()
      // Scroll automatically to the drawing area
      roiCanvas.value?.scrollIntoView({ behavior: 'smooth', block: 'center' })
    }, 100)
  }
}

/**
 * Clears the previous rectangle from the canvas.
 */
const clearCanvas = () => {
  const ctx = roiCanvas.value?.getContext('2d')
  if (ctx && roiCanvas.value) {
    ctx.clearRect(0, 0, roiCanvas.value.width, roiCanvas.value.height)
  }
}

/**
 * Triggered on mouse press on the canvas.
 * Records the starting point of the selection rectangle.
 */
const onMouseDown = (e: MouseEvent) => {
  isDrawing.value = true
  startX.value = e.offsetX
  startY.value = e.offsetY
  currentW.value = 0
  currentH.value = 0
}

/**
 * Triggered on mouse move over the canvas.
 * Dynamically redraws the bounding rectangle (semi-transparent red) to visualize the selection.
 */
const onMouseMove = (e: MouseEvent) => {
  if (!isDrawing.value || !roiCanvas.value) return
  const ctx = roiCanvas.value.getContext('2d')
  if (!ctx) return

  currentW.value = e.offsetX - startX.value
  currentH.value = e.offsetY - startY.value

  // Clear and redraw the rectangle
  clearCanvas()
  ctx.strokeStyle = '#ff0000'
  ctx.lineWidth = 2
  ctx.fillStyle = 'rgba(255, 0, 0, 0.2)'
  ctx.fillRect(startX.value, startY.value, currentW.value, currentH.value)
  ctx.strokeRect(startX.value, startY.value, currentW.value, currentH.value)
}

/**
 * Triggered on mouse release or when leaving the canvas.
 * If the selection was drawn in reverse, normalizes coordinates and dimensions.
 */
const onMouseUp = () => {
  isDrawing.value = false
  // If drawn in reverse (upward/leftward), correct the coordinates
  if (currentW.value < 0) { startX.value += currentW.value; currentW.value = Math.abs(currentW.value) }
  if (currentH.value < 0) { startY.value += currentH.value; currentH.value = Math.abs(currentH.value) }
}

/**
 * Watches for image ID changes (e.g. when selecting a different image in the gallery).
 * Resets results and hides ROI mode.
 */
watch(() => props.imageId, () => {
  similarImages.value = []
  isRoiMode.value = false
})
</script>

<template>
  <div v-if="imageId" class="similarity-container">
    <div class="similarity-header">
      <i class="fa-solid fa-wand-magic-sparkles"></i>
      <h4>Recherche de similarité</h4>
    </div>

    <!-- Contrôles de recherche -->
    <div class="similarity-controls-bar">
      <div class="control-item">
        <span class="control-label">Images</span>
        <input type="number" v-model.number="simCount" min="1" max="50" class="small-input" />
      </div>

      <div class="control-item">
        <span class="control-label">Type</span>
        <select v-model="descriptor" class="modern-select">
          <option value="rgb">RGB (Basique)</option>
          <option value="hsv">HSV (Couleurs)</option>
          <option value="gradient">Gradient (Formes)</option>
          <option value="ai">IA (ResNet50)</option>
        </select>
      </div>

      <div class="control-actions">
        <button @click="fetchSimilarImages" class="sim-action-btn" title="Rechercher sur l'image entière">
          <i class="fa-solid fa-image"></i>
          <span>Entière</span>
        </button>
        <button @click="toggleRoiMode" :class="['sim-action-btn', { 'roi-active': isRoiMode }]" title="Sélectionner une zone spécifique">
          <i class="fa-solid fa-vector-square"></i>
          <span>Zone (ROI)</span>
        </button>
      </div>
    </div>

    <!-- Interface ROI -->
    <transition name="expand">
      <div v-if="isRoiMode" class="roi-drawing-zone">
        <p class="roi-hint">
          <i class="fa-solid fa-mouse-pointer"></i> Tracez un rectangle sur l'image pour cibler une zone
        </p>
        
        <div class="roi-canvas-wrapper shadow-lg">
          <img :src="`/images/${imageId}`" ref="imageRef" class="base-image" @load="matchCanvasSize" />
          <canvas
            ref="roiCanvas"
            class="roi-interactive-canvas"
            @mousedown="onMouseDown"
            @mousemove="onMouseMove"
            @mouseup="onMouseUp"
            @mouseleave="onMouseUp"
          ></canvas>
        </div>
        
        <button @click="fetchSimilarImagesROI" class="btn-primary-gradient roi-search-trigger" :disabled="currentW === 0">
          Rechercher dans cette zone
        </button>
      </div>
    </transition>

    <div v-if="error" class="sim-error">
      <i class="fa-solid fa-circle-exclamation"></i> {{ error }}
    </div>

    <!-- Résultats -->
    <div v-if="similarImages.length" class="similarity-results">
      <div 
        v-for="sim in similarImages" 
        :key="sim.id" 
        class="result-card-small clickable"
        @click="emit('select', sim.id)"
        title="Ouvrir cette image"
      >
        <div class="result-thumb">
          <img :src="`/images/${sim.id}`" loading="lazy" />
          <div class="score-badge">{{ (100 - sim.score * 100).toFixed(0) }}%</div>
        </div>
        <div class="result-info">
          <span class="result-id">#{{ sim.id }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.similarity-container {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.similarity-header {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--accent);
}

.similarity-header h4 {
  font-size: 0.72rem;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.09em;
  color: var(--text-muted);
}

/* Controls */
.similarity-controls-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  background: var(--bg-subtle);
  padding: 10px 14px;
  border-radius: var(--r-md);
  border: 1px solid var(--border);
}

.control-item {
  display: flex;
  align-items: center;
  gap: 7px;
}

.control-label {
  font-size: 0.8rem;
  font-weight: 600;
  color: var(--text-muted);
}

.small-input {
  width: 58px;
  padding: 5px 8px;
  border-radius: var(--r-sm);
  border: 1px solid var(--border);
  font-size: 0.875rem;
  font-family: inherit;
  background: var(--bg-input);
  color: var(--text);
  transition: border-color var(--t) var(--ease);
}

.small-input:focus {
  outline: none;
  border-color: var(--accent);
}

.modern-select {
  padding: 5px 8px;
  border-radius: var(--r-sm);
  border: 1px solid var(--border);
  font-size: 0.875rem;
  font-family: inherit;
  background: var(--bg-input);
  color: var(--text);
  cursor: pointer;
  transition: border-color var(--t) var(--ease);
}

.modern-select:focus {
  outline: none;
  border-color: var(--accent);
}

.control-actions {
  display: flex;
  gap: 6px;
  margin-left: auto;
}

.sim-action-btn {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border-radius: var(--r-md);
  border: 1px solid var(--accent);
  background: transparent;
  color: var(--accent);
  font-family: inherit;
  font-weight: 600;
  font-size: 0.825rem;
  cursor: pointer;
  transition: background var(--t) var(--ease), color var(--t) var(--ease);
}

.sim-action-btn:hover {
  background: var(--accent-subtle);
}

.sim-action-btn.roi-active {
  background: var(--accent);
  color: #fff;
}

/* ROI zone */
.roi-drawing-zone {
  background: var(--accent-subtle);
  border: 2px dashed var(--accent);
  padding: 1.25rem;
  border-radius: var(--r-lg);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 1rem;
}

.roi-hint {
  font-size: 0.875rem;
  font-weight: 500;
  color: var(--accent);
  margin: 0;
}

.roi-canvas-wrapper {
  position: relative;
  border-radius: var(--r-md);
  overflow: hidden;
  background: #000;
  box-shadow: var(--shadow-md);
}

.base-image {
  max-height: 340px;
  display: block;
  object-fit: contain;
}

.roi-interactive-canvas {
  position: absolute;
  top: 0;
  left: 0;
  cursor: crosshair;
}

.roi-search-trigger {
  padding: 9px 22px;
  border-radius: var(--r-full);
  border: none;
  background: var(--accent);
  color: #fff;
  font-family: inherit;
  font-weight: 700;
  font-size: 0.875rem;
  cursor: pointer;
  transition: background var(--t) var(--ease), transform var(--t) var(--ease);
}

.roi-search-trigger:hover:not(:disabled) {
  background: var(--accent-hover);
  transform: scale(1.04);
}

.roi-search-trigger:disabled {
  opacity: 0.45;
  cursor: not-allowed;
  transform: none;
}

/* Error */
.sim-error {
  color: var(--danger);
  background: var(--danger-subtle);
  border: 1px solid var(--danger-border);
  padding: 10px 14px;
  border-radius: var(--r-md);
  font-size: 0.875rem;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 8px;
}

/* Results */
.similarity-results {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(120px, 1fr));
  gap: 0.75rem;
}

.result-card-small {
  background: var(--bg-elevated);
  border: 1px solid var(--border);
  border-radius: var(--r-md);
  overflow: hidden;
  transition: transform 0.2s var(--ease), box-shadow 0.2s var(--ease), border-color 0.2s var(--ease);
  box-shadow: var(--shadow-xs);
  cursor: pointer;
}

.result-card-small:hover {
  transform: translateY(-3px);
  box-shadow: var(--shadow-md);
  border-color: var(--accent);
}

.result-thumb {
  position: relative;
  aspect-ratio: 1;
  background: var(--bg-subtle);
}

.result-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.score-badge {
  position: absolute;
  top: 5px;
  right: 5px;
  background: rgba(22, 163, 74, 0.88);
  color: #fff;
  padding: 2px 7px;
  border-radius: var(--r-sm);
  font-size: 0.68rem;
  font-weight: 800;
  letter-spacing: 0.02em;
  backdrop-filter: blur(4px);
}

.result-info {
  padding: 6px 8px;
  text-align: center;
}

.result-id {
  font-size: 0.78rem;
  font-weight: 600;
  color: var(--text-muted);
}

/* Transitions */
.expand-enter-active, .expand-leave-active {
  transition: max-height 0.3s var(--ease), opacity 0.3s var(--ease);
  max-height: 700px;
  opacity: 1;
  overflow: hidden;
}
.expand-enter-from, .expand-leave-to {
  max-height: 0;
  opacity: 0;
}
</style>