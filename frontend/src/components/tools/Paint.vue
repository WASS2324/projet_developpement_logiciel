<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue';
import api from '../../services/api';
import { isAuthenticated } from '../../auth';

const canvasRef = ref<HTMLCanvasElement | null>(null);
const ctx = ref<CanvasRenderingContext2D | null>(null); //paint context
const isDrawing = ref(false); //drawing state
const color = ref('#000000'); //default color
const lineWidth = ref(5); //default line width
const opacity = ref(1) // 1 = opaque, 0 = transparent
const message = ref(''); //message state 
const tool = ref<'pen' | 'eraser' | 'fill'>('pen')
const undoStack = ref<ImageData[]>([])
const redoStack = ref<ImageData[]>([])
const isFullscreen = ref(false)

onMounted(() => {
  if (canvasRef.value) {
    ctx.value = canvasRef.value.getContext('2d')
    if (ctx.value) {
      // white background by default so that the image is not transparent
      ctx.value.fillStyle = '#ffffff'
      ctx.value.fillRect(0, 0, canvasRef.value.width, canvasRef.value.height)
      
      ctx.value.lineCap = 'round'
      ctx.value.lineJoin = 'round'
    }
  }
})

const startDrawing = (e: MouseEvent) => {
  saveState()
  if (tool.value === 'fill') {
    fill(e)
    return
  }
  isDrawing.value = true
  draw(e) //draw a point immediately when the mouse is pressed
}

const stopDrawing = () => {
  isDrawing.value = false
  if (ctx.value) {
    ctx.value.beginPath()
  }
}

const draw = (e: MouseEvent) => {
  if (!isDrawing.value || !ctx.value || !canvasRef.value) return

  // Allows to draw exactly under the mouse regardless of the scale
  const rect = canvasRef.value.getBoundingClientRect()
  // calculating the scale factor between the canvas and the display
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
  ctx.value.globalCompositeOperation = 'destination-out'
  ctx.value.globalAlpha = 1
}


  ctx.value.lineTo(x, y) // add the current position to the path
  ctx.value.stroke() // draw the line
  ctx.value.beginPath() // reset the path
  ctx.value.moveTo(x, y) // move to the new position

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

const saveImage = async () => {
  if (!canvasRef.value) return

  canvasRef.value.toBlob(async (blob) => {
    if (!blob) return
    const formData = new FormData()
    formData.append('file', blob, 'dessin_' + Date.now() + '.png')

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
    link.download = 'dessin_' + Date.now() + '.png' // File name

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
  <div class="paint-container" :class="{ 'fullscreen-mode': isFullscreen }">
    <h2>Créer un dessin</h2>
    
    <div class="controls">
      <div class="control-group">
        <label>Couleur</label>
        <input type="color" v-model="color" />
      </div>
      
      <div class="control-group">
        <label>Épaisseur ({{ lineWidth }}px)</label>
        <input type="range" min="1" max="50" v-model.number="lineWidth" />
        <label>Transparence ({{ Math.round(opacity * 100) }}%)</label>
        <input type="range" min="0" max="1" step="0.01" v-model.number="opacity" />
      </div>
      
      <div class="actions">
        <button @click="undo" class="btn-tool" :disabled="undoStack.length === 0" title="Annuler"><i class="fa-solid fa-rotate-left"></i></button>
        <button @click="redo" class="btn-tool" :disabled="redoStack.length === 0" title="Rétablir"><i class="fa-solid fa-rotate-right"></i></button>
        <button @click="tool = 'pen'" class="btn-tool" :class="{active: tool === 'pen'}" title="Pinceau"> <i class="fa-solid fa-pen"></i></button>
        <button @click="tool = 'eraser'" class="btn-tool" :class="{active: tool === 'eraser'}" title="Gomme"> <i class="fa-solid fa-eraser"></i></button>
        <button @click="tool = 'fill'" class="btn-tool" :class="{active: tool === 'fill'}" title="Remplissage (Pot de peinture)"> <i class="fa-solid fa-fill-drip"></i></button>
        <button @click="isFullscreen = !isFullscreen" class="btn-tool" :class="{active: isFullscreen}" title="Plein écran"><i class="fa-solid" :class="isFullscreen ? 'fa-compress' : 'fa-expand'"></i></button>
        <button @click="clearCanvas" class="btn-clear" title="Tout effacer"><i class="fa-solid fa-trash-can"></i></button>
        <button v-if="isAuthenticated" @click="saveImage" class="btn-save" title="Sauvegarder"><i class="fa-solid fa-paper-plane"></i></button>
        <button @click="downloadImage" class="btn-download" title="Télécharger"><i class="fa-solid fa-download"></i></button>
      </div>
    </div>
    
    <p v-if="message" :class="{'success-msg': message.includes('succès'), 'error-msg': message.includes('Erreur')}">
      {{ message }}
    </p>

    <div class="canvas-wrapper">
      <canvas
        ref="canvasRef"
        width="800"
        height="500"
        @mousedown="startDrawing"
        @mousemove="draw"
        @mouseup="stopDrawing"
        @mouseleave="stopDrawing"
      ></canvas>
    </div>
  </div>
</template>

<style scoped>
.paint-container {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 15px;
  margin: 20px 0;
  padding: 20px;
  border: 1px solid rgba(136,136,136,0.2);
}

.controls {
  display: flex;
  gap: 20px;
  align-items: center;
  flex-wrap: wrap;
  padding: 15px;
  background-color: rgba(136,136,136,0.1);
  border-radius: 8px;
  width: 100%;
  max-width: 800px;
  justify-content: center;
}

.control-group {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 500;
}

input[type="color"] {
  border: none;
  border-radius: 4px;
  width: 40px;
  height: 30px;
  padding: 0;
  cursor: pointer;
}

input[type="range"] {
  cursor: pointer;
}

.actions {
  display: flex;
  gap: 10px;
}

.canvas-wrapper {
  border: 2px solid #ccc;
  border-radius: 6px;
  overflow: hidden;
  background-color: #fff;
  cursor: crosshair;
  box-shadow: 0 4px 6px rgba(0,0,0,0.1);
}

canvas {
  display: block;
  max-width: 100%;
  height: auto;
  touch-action: none; /* Empêche le défilement sur mobile en dessinant */
}

button {
  padding: 10px 18px;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  font-weight: bold;
  font-size: 0.95rem;
  transition: all 0.2s;
  display: flex;
  align-items: center;
  gap: 6px;
}

button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
  background-color: #eee !important;
  color: #aaa !important;
  border-color: #ddd !important;
}

.btn-clear {
  background-color: #ffebee;
  color: #c62828;
  border: 1px solid #ffcdd2;
}

.btn-clear:hover {
  background-color: #ffcdd2;
}

.btn-save {
  background-color: #e8f5e9;
  color: #2e7d32;
  border: 1px solid #c8e6c9;
}

.btn-save:hover {
  background-color: #c8e6c9;
}
/* Boutons d'outils (Stylo / Gomme) */
.btn-tool {
  background-color: #f5f5f5;
  color: #333;
  border: 1px solid #ddd;
}

.btn-tool:hover {
  background-color: #e0e0e0;
}

/* État actif quand l'outil est sélectionné */
.btn-tool.active {
  background-color: #2196F3;
  color: white;
  border-color: #1976D2;
  box-shadow: inset 0 2px 4px rgba(0,0,0,0.2);
}

.success-msg { color: #4CAF50; font-weight: bold; background: rgba(76, 175, 80, 0.1); padding: 8px 16px; border-radius: 4px; }
.error-msg { color: #f44336; font-weight: bold; background: rgba(244, 67, 54, 0.1); padding: 8px 16px; border-radius: 4px; }

/* Mode Nuit */
body.night-mode-body .paint-container {
  border-color: rgba(255,255,255,0.2);
}

body.night-mode-body .controls {
  background-color: rgba(255,255,255,0.05);
}

body.night-mode-body .canvas-wrapper {
  border-color: #555;
}

body.night-mode-body .btn-clear {
  background-color: #4a1c1c;
  color: #ffb4b4;
  border-color: #6a2a2a;
}
body.night-mode-body .btn-save {
  background-color: #1b3a1d;
  color: #b3ebb6;
  border-color: #2a5a2d;
}
/* --- Mode Nuit : Outils --- */
body.night-mode-body .btn-tool {
  background-color: #333;
  color: #ddd;
  border-color: #555;
}

body.night-mode-body .btn-tool:hover {
  background-color: #444;
}

body.night-mode-body .btn-tool.active {
  background-color: #1976d2; /* Bleu foncé pour le mode nuit */
  color: #ffffff;
  border-color: #0d47a1;
}

/* Vous aviez déjà ça pour les autres boutons, gardez-les ! */
body.night-mode-body .btn-clear {
  background-color: #4a1c1c;
  color: #ffb4b4;
  border-color: #6a2a2a;
}
body.night-mode-body .btn-clear:hover {
  background-color: #5c2323;
}

body.night-mode-body .btn-save {
  background-color: #1b3a1d;
  color: #b3ebb6;
  border-color: #2a5a2d;
}
body.night-mode-body .btn-save:hover {
  background-color: #234c26;
}

/* Plein écran */
.paint-container.fullscreen-mode {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  width: 100vw;
  height: 100vh;
  margin: 0;
  padding: 10px;
  background-color: #f9f9f9;
  z-index: 9999;
  box-sizing: border-box;
}

body.night-mode-body .paint-container.fullscreen-mode {
  background-color: #121212;
}

.paint-container.fullscreen-mode h2 {
  display: none;
}

.paint-container.fullscreen-mode .canvas-wrapper {
  flex-grow: 1;
  width: 100%;
  border: none;
  background-color: transparent;
  display: flex;
  justify-content: center;
  align-items: center;
  margin-top: 10px;
  height: calc(100vh - 120px);
}

.paint-container.fullscreen-mode canvas {
  width: auto;
  height: 100%;
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
  border: 2px solid #ccc;
  border-radius: 6px;
  box-shadow: 0 4px 6px rgba(0,0,0,0.1);
}

body.night-mode-body .paint-container.fullscreen-mode canvas {
  border-color: #555;
}
</style>
