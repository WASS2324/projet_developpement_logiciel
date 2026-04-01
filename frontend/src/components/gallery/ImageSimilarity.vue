<script setup lang="ts">
/**
 * Composant ImageSimilarity
 * Gère la recherche et l'affichage des images similaires (par l'image entière ou par sous-région/ROI).
 */
import { ref, watch} from "vue"
import api from '../../services/api'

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
  <div v-if="imageId" class="similarity-section">
    <h3>Images similaires</h3>

    <div class="sim-controls">
      <label>
        Nombre
        <input type="number" v-model.number="simCount" min="1" max="50" />
      </label>


      <label>
        Descripteur
        <select v-model="descriptor">
          <option value="rgb">RGB 3D</option>
          <option value="hsv">HSV</option>
          <option value="gradient">Gradient</option>
          <option value="ai">Intelligence Artificielle (ResNet50)</option>
        </select>
      </label>

      <button @click="fetchSimilarImages">Image entière</button>
      <button @click="toggleRoiMode" class="roi-btn">
        {{ isRoiMode ? 'Annuler Zone' : 'Sélectionner Zone (ROI)' }}
      </button>
    </div>

    <div v-if="isRoiMode" class="roi-container">
      <p>Dessinez un rectangle sur l'image ci-dessous puis lancez la recherche :</p>
      
      <div class="canvas-overlay-wrapper">
        <img :src="`/images/${imageId}`" ref="imageRef" class="roi-image" @load="matchCanvasSize" />
        
        <canvas
          ref="roiCanvas"
          class="roi-canvas"
          @mousedown="onMouseDown"
          @mousemove="onMouseMove"
          @mouseup="onMouseUp"
          @mouseleave="onMouseUp"
        ></canvas>
      </div>
      
      <button @click="fetchSimilarImagesROI" class="search-roi-btn" :disabled="currentW === 0">
        Chercher sur cette zone
      </button>
    </div>

    <p class="error-msg" v-if="error">{{ error }}</p>

    <div v-if="similarImages.length" class="sim-grid">
      <div v-for="sim in similarImages" :key="sim.id" class="sim-item">
        <img :src="`/images/${sim.id}`" />
        <p>ID {{ sim.id }}</p>
        <p>Score {{ sim.score.toFixed(2) }}</p>
      </div>
    </div>
  </div>
</template>

<style scoped>
.error-msg { color: red; }

.similarity-section {
  margin-top: 30px;
  padding: 20px;
  background-color: transparent;
  border-radius: 8px;
  text-align: left;
}

.sim-controls {
  display: flex;
  gap: 15px;
  align-items: center;
  margin-bottom: 20px;
}

.sim-grid {
  display: flex;
  gap: 20px;
  flex-wrap: wrap;
}

.sim-item {
  background: transparent;
  border: 1px solid rgba(136,136,136,0.2);
  padding: 15px;
  text-align: center;
  border-radius: 8px;
  box-shadow: 0 2px 4px rgba(0,0,0,0.1);
  transition: background-color 0.3s, border-color 0.3s;
}

.sim-item img {
  max-width: 200px;
  max-height: 200px;
  object-fit: contain;
  margin-bottom: 10px;
}

input, select {
  background-color: transparent;
  color: inherit;
  border: 1px solid rgba(136,136,136,0.4);
  padding: 8px;
  border-radius: 4px;
}

select option {
  background-color: #242424;
  color: white;
}

body.night-mode-body .sim-item {
  border-color: rgba(255,255,255,0.2);
  background: #2a2a2a;
}

body.night-mode-body input,
body.night-mode-body select {
   background-color: #2a2a2a;
   color: #e0e0e0;
   border-color: rgba(255,255,255,0.3);
}

body.night-mode-body button {
    background-color: #333;
    color: #e0e0e0;
    border: 1px solid rgba(255,255,255,0.3);
}

body.night-mode-body button:hover {
    background-color: #444;
}
/* --- Styles pour le ROI --- */
.roi-btn {
  background-color: #646cff;
  color: white;
  border-color: #535bf2;
}
.roi-btn:hover { background-color: #535bf2; }

.roi-container {
  margin-top: 15px;
  margin-bottom: 25px;
  padding: 15px;
  background: rgba(100, 108, 255, 0.05);
  border: 1px dashed #646cff;
  border-radius: 8px;
  text-align: center;
}

.canvas-overlay-wrapper {
  position: relative;
  display: inline-block; /* S'adapte à la taille de l'image */
  margin: 10px 0;
  max-width: 100%;
}

.roi-image {
  display: block;
  max-width: 100%;
  max-height: 400px; /* On limite la hauteur pour ne pas prendre tout l'écran */
  object-fit: contain;
  border-radius: 4px;
}

.roi-canvas {
  position: absolute;
  top: 0;
  left: 0;
  z-index: 10;
  cursor: crosshair;
}

.search-roi-btn {
  background-color: #ff4d4f;
  color: white;
  border: none;
  margin-top: 10px;
}
.search-roi-btn:disabled {
  background-color: #cccccc;
  cursor: not-allowed;
}
</style>