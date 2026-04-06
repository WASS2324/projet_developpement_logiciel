<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue';
import api from '../../services/api';
import { isAuthenticated } from '../../auth';

const canvasRef = ref<HTMLCanvasElement | null>(null);
const ctx = ref<CanvasRenderingContext2D | null>(null); // Contexte de dessin
const isDrawing = ref(false); // État du tracé (en cours ou non)
const color = ref('#000000'); // Couleur actuelle
const lineWidth = ref(5); // Épaisseur du trait
const opacity = ref(1) // Opacité (1 = opaque)
const message = ref(''); // Message de statut
const tool = ref<'pen' | 'eraser' | 'fill'>('pen') // Outil sélectionné
const undoStack = ref<ImageData[]>([]) // Pile pour Annuler
const redoStack = ref<ImageData[]>([]) // Pile pour Rétablir
const isFullscreen = ref(false) // État plein écran
const filename = ref('') // Nom du fichier pour l'export

/**
 * Initialisation du canvas et du contexte 2D au montage.
 */
onMounted(() => {
  if (canvasRef.value) {
    ctx.value = canvasRef.value.getContext('2d')
    if (ctx.value) {
      // Fond blanc par défaut pour éviter la transparence lors de l'export PNG
      ctx.value.fillStyle = '#ffffff'
      ctx.value.fillRect(0, 0, canvasRef.value.width, canvasRef.value.height)
      
      ctx.value.lineCap = 'round'
      ctx.value.lineJoin = 'round'
    }
  }
})

/**
 * Commence une action de dessin ou de remplissage.
 */
const startDrawing = (e: MouseEvent) => {
  saveState()
  if (tool.value === 'fill') {
    fill(e)
    return
  }
  isDrawing.value = true
  draw(e)
}

/**
 * Termine l'action de tracé.
 */
const stopDrawing = () => {
  isDrawing.value = false
  if (ctx.value) {
    ctx.value.beginPath()
  }
}

/**
 * Fonction de tracé continue.
 */
const draw = (e: MouseEvent) => {
  if (!isDrawing.value || !ctx.value || !canvasRef.value) return

  // Calcul des coordonnées tenant compte du redimensionnement du canvas
  const rect = canvasRef.value.getBoundingClientRect()
  const scaleX = canvasRef.value.width / rect.width
  const scaleY = canvasRef.value.height / rect.height
  const x = (e.clientX - rect.left) * scaleX
  const y = (e.clientY - rect.top) * scaleY

  ctx.value.lineWidth = lineWidth.value

if (tool.value === 'pen') {
  ctx.value.strokeStyle = color.value
  ctx.value.globalAlpha = opacity.value
  ctx.value.globalCompositeOperation = 'source-over'
}

if (tool.value === 'eraser') {
  ctx.value.globalCompositeOperation = 'destination-out' // Mode gomme
  ctx.value.globalAlpha = 1
}


  ctx.value.lineTo(x, y) 
  ctx.value.stroke() 
  ctx.value.beginPath() 
  ctx.value.moveTo(x, y) 

}

const hexToRgba = (hex: string, opacity: number): [number, number, number, number] => {
  const r = parseInt(hex.slice(1, 3), 16)
  const g = parseInt(hex.slice(3, 5), 16)
  const b = parseInt(hex.slice(5, 7), 16)
  const a = Math.round(opacity * 255)
  return [r, g, b, a]
}

const fill = (e: MouseEvent) => {
  if (!ctx.value || !canvasRef.value) return

  // Get the pixel color at the mouse position
  const rect = canvasRef.value.getBoundingClientRect()
  const scaleX = canvasRef.value.width / rect.width
  const scaleY = canvasRef.value.height / rect.height
  // using Math.floor to get the integer part of the pixel
  const startX = Math.floor((e.clientX - rect.left) * scaleX)
  const startY = Math.floor((e.clientY - rect.top) * scaleY)

  const width = canvasRef.value.width
  const height = canvasRef.value.height
  const imageData = ctx.value.getImageData(0, 0, width, height)
  const data = imageData.data
  
  const startPos = (startY * width + startX) * 4
  const startR = data[startPos]
  const startG = data[startPos + 1]
  const startB = data[startPos + 2]
  const startA = data[startPos + 3] // alpha channel
  
  const [fillR, fillG, fillB, fillA] = hexToRgba(color.value, opacity.value)

  if (startR === fillR && startG === fillG && startB === fillB && startA === fillA) {
    return
  }

  const matchStartColor = (pos: number) => {
    return data[pos] === startR &&
           data[pos + 1] === startG &&
           data[pos + 2] === startB &&
           data[pos + 3] === startA
  }

  const colorPixel = (pos: number) => {
    data[pos] = fillR
    data[pos + 1] = fillG
    data[pos + 2] = fillB
    data[pos + 3] = fillA
  }
  // stack to store the pixels to be colored
  const stack: [number, number][] = [[startX, startY]]
  
  while (stack.length > 0) { // while there are pixels to be colored
    const item = stack.pop() // get the last pixel to be colored
    if (!item) break // if the stack is empty, break the loop
    const [x, y] = item // get the x and y coordinates of the pixel
    let pos = (y * width + x) * 4 // get the position of the pixel in the data array
    let currentY = y // set the current y coordinate to the y coordinate of the pixel


    // move up until we find a pixel that doesn't match the start color
    while (currentY >= 0 && matchStartColor(pos)) { // while the current y coordinate is greater than or equal to 0 and the pixel color matches the start color
      currentY-- // decrement the current y coordinate
      pos -= width * 4 // move to the previous pixel with the same x coordinate in the data array (4 bytes per pixel: r, g, b, a)
    }
    // move down until we find a pixel that doesn't match the start color
    pos += width * 4 // move to the next pixel with the same x coordinate in the data array (4 bytes per pixel: r, g, b, a)
    currentY++ // increment the current y coordinate
    
    
    // scan the line and color the pixels that match the start color
    while (currentY < height && matchStartColor(pos)) {
      colorPixel(pos)
      
      if (x > 0) {
        if (matchStartColor(pos - 4)) {
            stack.push([x - 1, currentY]) // add the pixel to the left to the stack
      }
      
      if (x < width - 1) {
        if (matchStartColor(pos + 4)) {
            stack.push([x + 1, currentY])
          }
        }
      }
      // move to the next pixel
      currentY++
      pos += width * 4 // move to the next pixel with the same y coordinate in the data array (4 bytes per pixel: r, g, b, a)
    }
  }
  
  ctx.value.putImageData(imageData, 0, 0)
}

const clearCanvas = () => {
  if (ctx.value && canvasRef.value) {
    ctx.value.fillStyle = '#ffffff'
    ctx.value.fillRect(0, 0, canvasRef.value.width, canvasRef.value.height)
    ctx.value.beginPath() // Réinitialiser le tracé
  }
}

const saveState = () => {
  if (canvasRef.value) {
    undoStack.value.push(ctx.value!.getImageData(0, 0, canvasRef.value.width, canvasRef.value.height))
    redoStack.value = []
  }
}

const undo = () => {
  if (undoStack.value.length > 0) {
    redoStack.value.push(ctx.value!.getImageData(0, 0, canvasRef.value!.width, canvasRef.value!.height))
    ctx.value!.putImageData(undoStack.value.pop()!, 0, 0)
  }
}

const redo = () => {
  if (redoStack.value.length > 0) {
    undoStack.value.push(ctx.value!.getImageData(0, 0, canvasRef.value!.width, canvasRef.value!.height))
    ctx.value!.putImageData(redoStack.value.pop()!, 0, 0)
  }
}

/**
 * Sauvegarde le dessin actuel sur le serveur (format PNG).
 */
const saveImage = async () => {
  if (!canvasRef.value) return

  canvasRef.value.toBlob(async (blob) => {
    if (!blob) return
    const formData = new FormData()
    const finalName = filename.value.trim() ? filename.value.trim() : 'dessin'
    formData.append('file', blob, finalName + '.png')

    try {
      await api.post('/images', formData)
      message.value = "Dessin sauvegardé avec succès ! Rechargez la page pour le voir."
      
      // Nettoyage après sauvegarde
      const ctx = canvasRef.value!.getContext('2d')
      if (ctx) {
        const isNightMode = document.body.classList.contains('night-mode-body')
        ctx.fillStyle = isNightMode ? '#1e1e1e' : '#ffffff'
        ctx.fillRect(0, 0, canvasRef.value!.width, canvasRef.value!.height)
      }
      filename.value = ''
    } catch (e: any) {
      message.value = "Erreur lors de l'envoi de l'image."
    }
  }, 'image/png')
}

const downloadImage = () => {
  if (!canvasRef.value) return

  //Convert canva into image (blob)
  canvasRef.value.toBlob((blob) => {
    if (!blob) return

    // Create a temporary URL for the blob
    const url = window.URL.createObjectURL(blob)

    // Create a link <a> to download
    const link = document.createElement('a')
    link.href = url
    const finalName = filename.value.trim() ? filename.value.trim() : 'dessin'
    link.download = finalName + '.png'

    // Simulate the click to trigger the download
    document.body.appendChild(link)
    link.click()
    link.remove()

    // Free up memory
    window.URL.revokeObjectURL(url)
  }, 'image/png')
}



const handleKeyDown = (e: KeyboardEvent) => {
  if (e.ctrlKey) {
    if (e.key.toLowerCase() === 'z') {
      e.preventDefault()
      undo()
    } else if (e.key.toLowerCase() === 'y') {
      e.preventDefault()
      redo()
    }
  }
}

onMounted(() => {
  window.addEventListener('keydown', handleKeyDown)
})

onUnmounted(() => {
  window.removeEventListener('keydown', handleKeyDown)
})
</script>

<template>
  <div class="paint-studio-wrapper" :class="{ 'is-fullscreen': isFullscreen }">
    <div class="studio-header">
      <h2 v-if="!isFullscreen">Studio de Dessin</h2>
      <div v-if="message" :class="['studio-toast', {'success': message.includes('succès'), 'error': message.includes('Erreur')}]">
        <i class="fa-solid" :class="message.includes('succès') ? 'fa-check-circle' : 'fa-circle-exclamation'"></i>
        {{ message }}
      </div>
    </div>

    <div class="studio-layout">
      <!-- Barre d'outils latérale (Verticale) -->
      <aside class="sidebar-tools">
        <div class="tool-group">
          <button @click="tool = 'pen'" :class="{ active: tool === 'pen' }" title="Pinceau">
            <i class="fa-solid fa-pen-nib"></i>
          </button>
          <button @click="tool = 'eraser'" :class="{ active: tool === 'eraser' }" title="Gomme">
            <i class="fa-solid fa-eraser"></i>
          </button>
          <button @click="tool = 'fill'" :class="{ active: tool === 'fill' }" title="Remplissage">
            <i class="fa-solid fa-fill-drip"></i>
          </button>
        </div>

        <div class="divider"></div>

        <div class="tool-group">
          <button @click="undo" :disabled="undoStack.length === 0" title="Annuler (Ctrl+Z)">
            <i class="fa-solid fa-arrow-rotate-left"></i>
          </button>
          <button @click="redo" :disabled="redoStack.length === 0" title="Rétablir (Ctrl+Y)">
            <i class="fa-solid fa-arrow-rotate-right"></i>
          </button>
          <button @click="clearCanvas" class="danger-icon" title="Tout effacer">
            <i class="fa-solid fa-trash-can"></i>
          </button>
        </div>

        <div class="divider"></div>

        <div class="tool-group">
          <button @click="isFullscreen = !isFullscreen" title="Plein écran">
            <i class="fa-solid" :class="isFullscreen ? 'fa-compress' : 'fa-expand'"></i>
          </button>
        </div>
      </aside>

      <!-- Zone centrale : Canvas + Barre de propriétés -->
      <main class="canvas-area">
        <div class="top-property-bar">
          <div class="prop-item">
            <span class="prop-label">Taille</span>
            <input type="range" min="1" max="50" v-model.number="lineWidth" class="modern-range" />
            <span class="prop-value">{{ lineWidth }}px</span>
          </div>

          <div class="prop-item">
            <span class="prop-label">Opacité</span>
            <input type="range" min="0" max="1" step="0.01" v-model.number="opacity" class="modern-range" />
            <span class="prop-value">{{ Math.round(opacity * 100) }}%</span>
          </div>

          <!-- Nouvelle Palette de Couleurs -->
          <div class="color-palette">
            <div 
              v-for="c in ['#000000', '#ffffff', '#ff4d4f', '#4caf50', '#1890ff', '#fadb14', '#722ed1']" 
              :key="c"
              class="color-swatch"
              :style="{ backgroundColor: c }"
              :class="{ selected: color === c }"
              @click="color = c"
            ></div>
            <div class="custom-color-wrapper">
              <input type="color" v-model="color" class="hidden-color-input" id="customColor" />
              <label for="customColor" class="custom-color-btn" :style="{ backgroundColor: color }">
                <i class="fa-solid fa-plus"></i>
              </label>
            </div>
          </div>

          <div class="export-actions">
            <input type="text" v-model="filename" placeholder="Nom..." class="studio-filename" />
            <button v-if="isAuthenticated" @click="saveImage" class="action-btn save" title="Publier">
              <i class="fa-solid fa-cloud-arrow-up"></i>
            </button>
            <button @click="downloadImage" class="action-btn download" title="Télécharger">
              <i class="fa-solid fa-download"></i>
            </button>
          </div>
        </div>

        <div class="canvas-viewport shadow-pro">
          <canvas
            ref="canvasRef"
            width="1000"
            height="600"
            @mousedown="startDrawing"
            @mousemove="draw"
            @mouseup="stopDrawing"
            @mouseleave="stopDrawing"
          ></canvas>
        </div>
      </main>
    </div>
  </div>
</template>

<style scoped>
.paint-studio-wrapper {
  --studio-bg: #f8fafc;
  --panel-bg: #ffffff;
  --accent: #646cff;
  --danger: #ef4444;
  --border: #e2e8f0;
  --text: #1e293b;
  --text-light: #64748b;
  
  display: flex;
  flex-direction: column;
  gap: 1.5rem;
  background: var(--studio-bg);
  padding: 1.5rem;
  border-radius: 20px;
  min-height: 700px;
  transition: all 0.3s ease;
}

body.night-mode-body .paint-studio-wrapper {
  --studio-bg: #0f172a;
  --panel-bg: #1e293b;
  --border: #334155;
  --text: #f1f5f9;
  --text-light: #94a3b8;
}

.studio-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.studio-header h2 {
  margin: 0;
  font-size: 1.5rem;
  font-weight: 800;
  background: linear-gradient(135deg, var(--accent), #818cf8);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.studio-toast {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 16px;
  border-radius: 12px;
  font-weight: 600;
  font-size: 0.9rem;
  animation: slideIn 0.3s ease;
}

.studio-toast.success { background: #f0fdf4; color: #166534; border: 1px solid #bbf7d0; }
.studio-toast.error { background: #fef2f2; color: #991b1b; border: 1px solid #fecaca; }

/* Layout Grid */
.studio-layout {
  display: flex;
  gap: 1.5rem;
  flex: 1;
}

/* Sidebar Tools */
.sidebar-tools {
  display: flex;
  flex-direction: column;
  gap: 1rem;
  background: var(--panel-bg);
  padding: 12px;
  border-radius: 16px;
  border: 1px solid var(--border);
  box-shadow: 0 4px 12px rgba(0,0,0,0.05);
  height: fit-content;
}

.tool-group {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.sidebar-tools button {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  border: 1px solid transparent;
  background: transparent;
  color: var(--text-light);
  font-size: 1.2rem;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.2s;
}

.sidebar-tools button:hover:not(:disabled) {
  background: rgba(100, 108, 255, 0.1);
  color: var(--accent);
}

.sidebar-tools button.active {
  background: var(--accent);
  color: white;
  box-shadow: 0 4px 12px rgba(100, 108, 255, 0.4);
}

.sidebar-tools button:disabled {
  opacity: 0.3;
  cursor: not-allowed;
}

.sidebar-tools button.danger-icon:hover {
  background: rgba(239, 68, 68, 0.1);
  color: var(--danger);
}

.divider {
  height: 1px;
  background: var(--border);
  margin: 5px 0;
}

/* Canvas Area */
.canvas-area {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 1.5rem;
}

.top-property-bar {
  display: flex;
  align-items: center;
  gap: 2rem;
  background: var(--panel-bg);
  padding: 12px 24px;
  border-radius: 16px;
  border: 1px solid var(--border);
  box-shadow: 0 4px 12px rgba(0,0,0,0.05);
  flex-wrap: wrap;
}

.prop-item {
  display: flex;
  align-items: center;
  gap: 12px;
}

.prop-label {
  font-size: 0.8rem;
  font-weight: 700;
  text-transform: uppercase;
  color: var(--text-light);
  letter-spacing: 0.05em;
}

.prop-value {
  font-size: 0.85rem;
  font-weight: 600;
  min-width: 40px;
}

.modern-range {
  -webkit-appearance: none;
  width: 100px;
  height: 6px;
  background: var(--border);
  border-radius: 3px;
  outline: none;
}

.modern-range::-webkit-slider-thumb {
  -webkit-appearance: none;
  width: 16px;
  height: 16px;
  background: var(--accent);
  border-radius: 50%;
  cursor: pointer;
  border: 2px solid white;
  box-shadow: 0 2px 4px rgba(0,0,0,0.2);
}

/* Color Palette */
.color-palette {
  display: flex;
  gap: 8px;
  align-items: center;
}

.color-swatch {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  cursor: pointer;
  border: 2px solid transparent;
  transition: transform 0.2s, border-color 0.2s;
  box-shadow: inset 0 0 0 1px rgba(0,0,0,0.1);
}

.color-swatch:hover { transform: scale(1.2); }
.color-swatch.selected { border-color: var(--accent); transform: scale(1.1); }

.custom-color-wrapper {
  position: relative;
  margin-left: 5px;
}

.hidden-color-input {
  position: absolute;
  width: 0;
  height: 0;
  opacity: 0;
}

.custom-color-btn {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  border: 2px solid var(--border);
  color: white;
  text-shadow: 0 1px 2px rgba(0,0,0,0.5);
  font-size: 0.8rem;
}

/* Export Actions */
.export-actions {
  display: flex;
  gap: 10px;
  margin-left: auto;
  align-items: center;
}

.studio-filename {
  background: var(--studio-bg);
  border: 1px solid var(--border);
  padding: 8px 12px;
  border-radius: 8px;
  font-size: 0.9rem;
  color: var(--text);
  width: 150px;
}

.action-btn {
  height: 40px;
  padding: 0 16px;
  border-radius: 10px;
  border: none;
  font-weight: 700;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 8px;
  transition: all 0.2s;
}

.action-btn.save { background: var(--accent); color: white; }
.action-btn.download { background: var(--border); color: var(--text); }

.action-btn:hover { transform: translateY(-2px); box-shadow: 0 4px 12px rgba(0,0,0,0.1); }

/* Viewport */
.canvas-viewport {
  background: #ffffff;
  border-radius: 16px;
  overflow: hidden;
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 2rem;
  border: 1px solid var(--border);
}

.shadow-pro { box-shadow: 0 20px 25px -5px rgba(0, 0, 0, 0.1), 0 10px 10px -5px rgba(0, 0, 0, 0.04); }

canvas {
  background: white;
  cursor: crosshair;
  max-width: 100%;
  box-shadow: 0 0 40px rgba(0,0,0,0.05);
}

/* Fullscreen Mode */
.paint-studio-wrapper.is-fullscreen {
  position: fixed;
  top: 0;
  left: 0;
  width: 100vw;
  height: 100vh;
  z-index: 9999;
  border-radius: 0;
  padding: 10px;
}

.is-fullscreen .studio-layout {
  height: calc(100vh - 80px);
}

.is-fullscreen .canvas-viewport {
  flex: 1;
  padding: 0;
  background: #f1f5f9;
}

body.night-mode-body .is-fullscreen .canvas-viewport {
  background: #0f172a;
}

.is-fullscreen canvas {
  height: 90%;
  width: auto;
}

@keyframes slideIn {
  from { transform: translateY(-20px); opacity: 0; }
  to { transform: translateY(0); opacity: 1; }
}

@media (max-width: 1000px) {
  .studio-layout { flex-direction: column-reverse; }
  .sidebar-tools { flex-direction: row; width: 100%; justify-content: center; }
  .top-property-bar { justify-content: center; }
}
</style>
