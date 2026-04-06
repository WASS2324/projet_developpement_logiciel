<script setup lang="ts">
/**
 * Composant ImageSimilarity
 * Gère la recherche et l'affichage des images similaires (par l'image entière ou par sous-région/ROI).
 */
import { ref, watch } from "vue"
import api from '../../services/api'

const emit = defineEmits<{
  (e: 'select', id: number): void
}>()

// Paramètres reçus par le composant
const props = defineProps<{
  imageId: number | null // ID de l'image de référence pour la recherche
}>()

// --- Variables d'état générales ---
const similarImages = ref<{id:number,score:number}[]>([]) // Liste des résultats de similarité
const simCount = ref(5) // Nombre limite d'images similaires à retourner
const descriptor = ref("rgb") // Algorithme de descripteur utilisé (rgb, hsv, gradient)
const error = ref("") // Message d'erreur éventuel pour l'utilisateur

// --- Variables pour le ROI (Region Of Interest) ---
const isRoiMode = ref(false) // Toggle pour l'interface de sélection de zone
const roiCanvas = ref<HTMLCanvasElement | null>(null) // Référence au canvas de dessin
const imageRef = ref<HTMLImageElement | null>(null) // Référence à l'élément image affiché

// État de dessin du rectangle de sélection
const isDrawing = ref(false)
const startX = ref(0) // Position de départ en X
const startY = ref(0) // Position de départ en Y
const currentW = ref(0) // Largeur actuelle du rectangle
const currentH = ref(0) // Hauteur actuelle du rectangle

/**
 * Recherche des similarités sur la totalité de l'image de référence.
 * Requête l'endpoint backend `/images/{id}/similar` avec les paramètres sélectionnés.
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
 * Recherche des similarités sur une sous-partie de l'image (ROI / Region Of Interest).
 * Fait la conversion entre les pixels d'affichage (canvas) et les pixels réels de l'image source
 * pour envoyer les bonnes coordonnés de recadrage au backend.
 */
const fetchSimilarImagesROI = async () => {
  if (!props.imageId || currentW.value <= 0 || currentH.value <= 0) {
    error.value = "Veuillez dessiner une zone valide sur l'image."
    return
  }
  
  // LE CALCUL CRUCIAL : Le ratio d'affichage
  const img = imageRef.value!
  const canvas = roiCanvas.value!
  
  const scaleX = img.naturalWidth / canvas.width
  const scaleY = img.naturalHeight / canvas.height

  // On convertit les pixels de l'écran en pixels réels du fichier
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
    isRoiMode.value = false // On ferme le mode dessin après la recherche
  } catch (e:any) {
    handleError(e)
  }
}

/**
 * Centralise et affiche la gestion des erreurs liées aux appels de l'API.
 */
const handleError = (e:any) => {
  if (e.response?.status === 400) error.value = "Descripteur invalide ou zone hors limite"
  else error.value = "Erreur de recherche de similarité"
}

// --- Logique du Canvas (Le tracé) ---

/**
 * Superpose parfaitement le canvas sur l'image affichée dans le DOM.
 * Cette étape est nécessaire pour assurer que la zone dessinée correspond bien à l'image affichée.
 */
const matchCanvasSize = () => {
  if (imageRef.value && roiCanvas.value) {
    roiCanvas.value.width = imageRef.value.clientWidth
    roiCanvas.value.height = imageRef.value.clientHeight
    clearCanvas()
  }
}

/**
 * Bascule l'activation de l'interface de tracé (ROI). 
 * Ajuste la taille du canvas après l'affichage de l'image et positionne l'écran.
 */
const toggleRoiMode = () => {
  isRoiMode.value = !isRoiMode.value
  if (isRoiMode.value) {
    // On attend un court instant que l'image apparaisse pour prendre ses dimensions
    setTimeout(() => {
      matchCanvasSize()
      // Optionnel : fait descendre l'écran automatiquement sur la zone de dessin
      roiCanvas.value?.scrollIntoView({ behavior: 'smooth', block: 'center' })
    }, 100)
  }
}

/**
 * Efface le tracé du rectangle précédent sur le canvas.
 */
const clearCanvas = () => {
  const ctx = roiCanvas.value?.getContext('2d')
  if (ctx && roiCanvas.value) {
    ctx.clearRect(0, 0, roiCanvas.value.width, roiCanvas.value.height)
  }
}

/**
 * Événement déclenché lors du début du clic (pression) sur le canvas.
 * Enregistre le point de départ du rectangle de sélection.
 */
const onMouseDown = (e: MouseEvent) => {
  isDrawing.value = true
  startX.value = e.offsetX
  startY.value = e.offsetY
  currentW.value = 0
  currentH.value = 0
}

/**
 * Événement déclenché lors du déplacement de la souris sur le canvas.
 * Redessine dynamiquement le rectangle englobant (rouge transparent) pour visualiser la sélection.
 */
const onMouseMove = (e: MouseEvent) => {
  if (!isDrawing.value || !roiCanvas.value) return
  const ctx = roiCanvas.value.getContext('2d')
  if (!ctx) return

  currentW.value = e.offsetX - startX.value
  currentH.value = e.offsetY - startY.value

  // On efface et on redessine le rectangle
  clearCanvas()
  ctx.strokeStyle = '#ff0000'
  ctx.lineWidth = 2
  ctx.fillStyle = 'rgba(255, 0, 0, 0.2)'
  ctx.fillRect(startX.value, startY.value, currentW.value, currentH.value)
  ctx.strokeRect(startX.value, startY.value, currentW.value, currentH.value)
}

/**
 * Événement de fin de clic (relâchement ou sortie de zone).
 * Si la sélection s'est faite "à l'envers", normalise les coordonnées et les dimensions.
 */
const onMouseUp = () => {
  isDrawing.value = false
  // Si on a dessiné à l'envers (vers le haut/gauche), on corrige les coordonnées
  if (currentW.value < 0) { startX.value += currentW.value; currentW.value = Math.abs(currentW.value) }
  if (currentH.value < 0) { startY.value += currentH.value; currentH.value = Math.abs(currentH.value) }
}

/**
 * Observe les changements de l'ID de l'image (si on sélectionne une autre image dans la galerie par ex).
 * Réinitialise les résultats et masque le mode ROI.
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
  margin-top: 1.5rem;
  display: flex;
  flex-direction: column;
  gap: 1.25rem;
}

.similarity-header {
  display: flex;
  align-items: center;
  gap: 10px;
  color: #646cff;
}

.similarity-header h4 {
  margin: 0;
  font-size: 1.1rem;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.05em;
}

.similarity-controls-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 1rem;
  background: rgba(136, 136, 136, 0.05);
  padding: 10px 15px;
  border-radius: 12px;
  border: 1px solid rgba(136, 136, 136, 0.1);
}

.control-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.control-label {
  font-size: 0.85rem;
  font-weight: 600;
  color: #64748b;
}

.small-input {
  width: 60px;
  padding: 4px 8px;
  border-radius: 6px;
  border: 1px solid #e2e8f0;
  font-size: 0.9rem;
}

.modern-select {
  padding: 4px 8px;
  border-radius: 6px;
  border: 1px solid #e2e8f0;
  font-size: 0.9rem;
  background: white;
  cursor: pointer;
}

.control-actions {
  display: flex;
  gap: 8px;
  margin-left: auto;
}

.sim-action-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 14px;
  border-radius: 8px;
  border: 1px solid #646cff;
  background: transparent;
  color: #646cff;
  font-weight: 600;
  font-size: 0.9rem;
  cursor: pointer;
  transition: all 0.2s;
}

.sim-action-btn:hover {
  background: rgba(100, 108, 255, 0.1);
}

.sim-action-btn.roi-active {
  background: #646cff;
  color: white;
}

/* ROI Zone */
.roi-drawing-zone {
  background: rgba(100, 108, 255, 0.05);
  border: 2px dashed #646cff;
  padding: 1.5rem;
  border-radius: 16px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 1rem;
}

.roi-hint {
  font-size: 0.9rem;
  font-weight: 500;
  color: #646cff;
  margin: 0;
}

.roi-canvas-wrapper {
  position: relative;
  border-radius: 8px;
  overflow: hidden;
  background: black;
}

.base-image {
  max-height: 350px;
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
  padding: 10px 24px;
  border-radius: 30px;
  border: none;
  background: linear-gradient(135deg, #646cff 0%, #818cf8 100%);
  color: white;
  font-weight: 700;
  cursor: pointer;
  transition: transform 0.2s;
}

.roi-search-trigger:hover:not(:disabled) {
  transform: scale(1.05);
}

.roi-search-trigger:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

/* Results */
.similarity-results {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(130px, 1fr));
  gap: 1rem;
}

.result-card-small {
  background: white;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  overflow: hidden;
  transition: transform 0.2s;
  box-shadow: 0 2px 4px rgba(0,0,0,0.05);
}

.result-card-small:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 16px rgba(0,0,0,0.1);
}

.result-thumb {
  position: relative;
  aspect-ratio: 1;
  background: #f8fafc;
}

.result-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.score-badge {
  position: absolute;
  top: 5px;
  right: 5px;
  background: rgba(66, 185, 131, 0.9);
  color: white;
  padding: 2px 6px;
  border-radius: 4px;
  font-size: 0.7rem;
  font-weight: 800;
}

.result-info {
  padding: 6px;
  text-align: center;
}

.result-card-small.clickable {
  cursor: pointer;
}

.result-card-small.clickable:hover {
  border-color: #646cff;
  transform: translateY(-4px);
}

.result-id {
  font-size: 0.8rem;
  font-weight: 600;
  color: #64748b;
}

.sim-error {
  color: #ef4444;
  background: #fef2f2;
  padding: 10px;
  border-radius: 8px;
  font-size: 0.9rem;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 8px;
}

/* Mode Nuit */
body.night-mode-body .similarity-controls-bar {
  background: #0f172a;
  border-color: #334155;
}

body.night-mode-body .small-input,
body.night-mode-body .modern-select {
  background: #1e293b;
  border-color: #334155;
  color: #f1f5f9;
}

body.night-mode-body .result-card-small {
  background: #1e293b;
  border-color: #334155;
}

body.night-mode-body .result-thumb {
  background: #0f172a;
}

.expand-enter-active, .expand-leave-active {
  transition: all 0.3s ease-out;
  max-height: 600px;
  opacity: 1;
  overflow: hidden;
}
.expand-enter-from, .expand-leave-to {
  max-height: 0;
  opacity: 0;
  padding-top: 0;
  padding-bottom: 0;
  margin-top: 0;
  margin-bottom: 0;
}
</style>