<script setup lang="ts">
import { ref, watch } from "vue"
import axios from "axios"

const props = defineProps<{
  imageId: number | null
}>()

const similarImages = ref<{id:number,score:number}[]>([])
const simCount = ref(5)
const descriptor = ref("rgb")
const error = ref("")

const fetchSimilarImages = async () => {

  if (!props.imageId) return

  try {

    error.value = ""
    similarImages.value = []

    const response = await axios.get(
      `/images/${props.imageId}/similar`,
      {
        params: {
          number: simCount.value,
          descriptor: descriptor.value
        }
      }
    )

    similarImages.value = response.data

  } catch (e:any) {

    if (e.response?.status === 400)
      error.value = "Descripteur invalide"
    else
      error.value = "Erreur recherche similarité"

  }
}

watch(() => props.imageId, () => {
  similarImages.value = []
})
</script>

<template>

<div v-if="imageId" class="similarity-section">

<h3>Images similaires</h3>

<div class="sim-controls">

<label>
Nombre
<input
type="number"
v-model.number="simCount"
min="1"
max="50"
/>
</label>

<label>
Descripteur
<select v-model="descriptor">
<option value="rgb">RGB 3D</option>
<option value="hsv">HSV</option>
<option value="gradient">Gradient</option>
</select>
</label>

<button @click="fetchSimilarImages">
Chercher
</button>

</div>

<p class="error-msg" v-if="error">{{ error }}</p>

<div v-if="similarImages.length" class="sim-grid">

<div
v-for="sim in similarImages"
:key="sim.id"
class="sim-item"
>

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
</style>