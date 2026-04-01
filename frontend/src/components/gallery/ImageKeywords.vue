<script setup lang="ts">
import { ref, watch } from "vue"
import api from '../../services/api'

const props = defineProps<{
  imageId: number | null
}>()

const keywords = ref<string[]>([])
const newKeyword = ref("")
const message = ref("")

const fetchKeywords = async () => {
  if (!props.imageId) return

  try {
    const response = await api.get(`/images`)
    const img = response.data.find((i:any) => i.id === props.imageId)
    keywords.value = img?.keywords ?? []
  } catch {
    message.value = "Erreur récupération mots-clés"
  }
}

const addKeyword = async () => {
  if (!props.imageId || !newKeyword.value.trim()) return

  try {
    await api.put(`/images/${props.imageId}/keywords`, null, {
      params: { tag: newKeyword.value.trim() }
    })

    newKeyword.value = ""
    fetchKeywords()

  } catch {
    message.value = "Erreur ajout mot-clé"
  }
}

const removeKeyword = async (tag:string) => {
  if (!props.imageId) return

  try {
    await api.delete(`/images/${props.imageId}/keywords`, {
      params: { tag }
    })

    fetchKeywords()

  } catch {
    message.value = "Erreur suppression mot-clé"
  }
}

watch(() => props.imageId, fetchKeywords)
</script>

<template>

<div v-if="imageId" class="keywords-section">

<h3>Mots-clés</h3>

<div v-if="keywords.length">

<span
v-for="kw in keywords"
:key="kw"
class="keyword-tag"
@click="removeKeyword(kw)"
>

{{ kw }} ✕
</span>

</div>

<p v-else>Aucun mot-clé</p>

<div class="keyword-add">

<input
v-model="newKeyword"
placeholder="Nouveau mot-clé"
@keyup.enter="addKeyword"
/>

<button @click="addKeyword">
Ajouter
</button>

</div>

<p v-if="message" class="error-msg">{{ message }}</p>

</div>

</template>

<style scoped>
.error-msg { color: red; }

.keywords-section {
  margin-top: 20px;
  padding: 16px 20px;
  border: 1px solid rgba(136,136,136,0.2);
  border-radius: 8px;
  text-align: left;
}

body.night-mode-body .keywords-section {
  border-color: rgba(255,255,255,0.2);
}

.keywords-section h3 {
  margin-top: 0;
  margin-bottom: 12px;
}

.keyword-tag {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  background-color: rgba(99, 179, 237, 0.12);
  border: 1px solid rgba(99, 179, 237, 0.35);
  padding: 4px 12px;
  border-radius: 20px;
  font-size: 0.85rem;
  cursor: pointer;
  transition: background-color 0.18s, border-color 0.18s;
  user-select: none;
  margin-right: 8px;
  margin-bottom: 8px;
}

.keyword-tag:hover {
  background-color: rgba(255, 77, 79, 0.18);
  border-color: rgba(255, 77, 79, 0.45);
}

.keyword-tag:hover .remove-x {
  opacity: 1;
  color: #ff4d4f;
}

body.night-mode-body .keyword-tag {
  background-color: rgba(99, 179, 237, 0.2);
  border-color: rgba(99, 179, 237, 0.4);
  color: #e0e0e0;
}

body.night-mode-body .keyword-tag:hover {
  background-color: rgba(255, 77, 79, 0.25);
  border-color: rgba(255, 77, 79, 0.5);
}

.keyword-add {
  display: flex;
  gap: 8px;
  align-items: center;
  margin-top: 4px;
}

.keyword-add input {
  flex: 1;
  padding: 6px 10px;
  background-color: transparent;
  color: inherit;
  border: 1px solid rgba(136,136,136,0.4);
  border-radius: 4px;
}

body.night-mode-body .keyword-add input {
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