<script setup lang="ts">
/**
 * ImageKeywords component
 * Manages the display, addition and removal of keywords associated with an image.
 */
import { ref, watch, computed } from "vue"
import api from '../../services/api'
import { currentUserId } from '../../auth' // ID of the currently authenticated user

const props = defineProps<{
  imageId: number | null // ID of the reference image
}>()

const keywords = ref<string[]>([]) // Dynamic list of keywords
const newKeyword = ref("") // Model for the input field
const message = ref("") // Status message (error/success)
const imageOwnerId = ref<number | null>(null) // ID of the image owner (fetched from API)

/**
 * Computes whether the authenticated user is the owner of the image.
 */
const isOwner = computed(() => {
  return currentUserId.value !== null && currentUserId.value === imageOwnerId.value
})

/**
 * Fetches the keywords and owner ID for the image.
 */
const fetchKeywords = async () => {
  if (!props.imageId) return

  try {
    const response = await api.get(`/images`)
    const img = response.data.find((i:any) => i.id === props.imageId)
    keywords.value = img?.keywords ?? []
    imageOwnerId.value = img?.userId ?? null // Fetch the owner's ID
  } catch {
    message.value = "Erreur récupération mots-clés"
  }
}

/**
 * Sends a PUT request to add a keyword.
 * Refreshes the list on success.
 */
const addKeyword = async () => {
  if (!props.imageId || !newKeyword.value.trim() || !isOwner.value) return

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

/**
 * Sends a DELETE request to remove a specific keyword.
 * @param tag The keyword to remove
 */
const removeKeyword = async (tag:string) => {
  if (!props.imageId || !isOwner.value) return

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
  <div v-if="imageId" class="keywords-container">
    <div class="keywords-header">
      <i class="fa-solid fa-tags"></i>
      <h3>Mots-clés</h3>
    </div>

    <div class="tags-wrapper">
      <div v-if="keywords.length === 0 && !isOwner" class="no-tags">
        Aucun mot-clé pour cette image.
      </div>
      
      <transition-group name="list" tag="div" class="tags-list">
        <span v-for="tag in keywords" :key="tag" class="elegant-tag">
          <span class="tag-text">{{ tag }}</span>
          <button 
            v-if="isOwner" 
            @click="removeKeyword(tag)" 
            class="tag-remove-btn" 
            title="Supprimer"
          >
            <i class="fa-solid fa-xmark"></i>
          </button>
        </span>
      </transition-group>
    </div>

    <!-- Interface d'ajout Premium -->
    <div v-if="isOwner" class="add-tag-box">
      <div class="input-group">
        <input 
          v-model="newKeyword" 
          placeholder="Ajouter un mot-clé..." 
          @keyup.enter="addKeyword"
          maxlength="20"
        />
        <button @click="addKeyword" class="add-btn" :disabled="!newKeyword.trim()">
          <i class="fa-solid fa-plus"></i>
        </button>
      </div>
      <p v-if="message" class="status-msg" :class="{ error: message.includes('Erreur') }">
        {{ message }}
      </p>
    </div>
  </div>
</template>

<style scoped>
.keywords-container {
  padding: 1.25rem;
  background: var(--accent-subtle);
  border: 1px solid var(--border);
  border-radius: var(--r-lg);
  text-align: left;
}

.keywords-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 1rem;
}

.keywords-header i {
  color: var(--accent);
  font-size: 0.95rem;
}

.keywords-header h3 {
  font-size: 0.72rem;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.09em;
  color: var(--text-muted);
}

.tags-wrapper {
  margin-bottom: 0.75rem;
}

.tags-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.elegant-tag {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 5px 12px;
  background: var(--bg-elevated);
  border: 1px solid var(--border);
  border-radius: var(--r-full);
  font-size: 0.825rem;
  font-weight: 500;
  color: var(--text-secondary);
  transition: border-color var(--t) var(--ease), box-shadow var(--t) var(--ease),
              transform var(--t) var(--ease);
}

.elegant-tag:hover {
  transform: translateY(-1px);
  border-color: var(--accent);
  box-shadow: var(--shadow-xs);
}

.tag-remove-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 16px;
  height: 16px;
  padding: 0;
  border: none;
  background: var(--bg-subtle);
  color: var(--text-muted);
  border-radius: 50%;
  cursor: pointer;
  font-size: 0.65rem;
  transition: background var(--t) var(--ease), color var(--t) var(--ease);
}

.tag-remove-btn:hover {
  background: var(--danger-subtle);
  color: var(--danger);
}

/* List animations */
.list-enter-active, .list-leave-active {
  transition: all 0.2s var(--ease);
}
.list-enter-from, .list-leave-to {
  opacity: 0;
  transform: scale(0.85);
}

/* Add keyword */
.add-tag-box {
  margin-top: 1rem;
  padding-top: 1rem;
  border-top: 1px dashed var(--border);
}

.input-group {
  display: flex;
  gap: 8px;
}

.input-group input {
  flex: 1;
  padding: 9px 13px;
  border: 1px solid var(--border);
  border-radius: var(--r-md);
  font-size: 0.875rem;
  font-family: inherit;
  background: var(--bg-input);
  color: var(--text);
  transition: border-color var(--t) var(--ease), box-shadow var(--t) var(--ease);
}

.input-group input::placeholder {
  color: var(--text-muted);
}

.input-group input:focus {
  outline: none;
  border-color: var(--accent);
  box-shadow: 0 0 0 3px var(--accent-ring);
}

.add-btn {
  width: 40px;
  height: 40px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--accent);
  color: #fff;
  border: none;
  border-radius: var(--r-md);
  cursor: pointer;
  font-size: 0.9rem;
  transition: background var(--t) var(--ease), transform var(--t) var(--ease);
}

.add-btn:hover:not(:disabled) {
  background: var(--accent-hover);
  transform: scale(1.05);
}

.add-btn:disabled {
  background: var(--border);
  color: var(--text-muted);
  cursor: not-allowed;
  transform: none;
}

.status-msg {
  margin-top: 7px;
  font-size: 0.82rem;
  color: var(--success);
  font-weight: 500;
}

.status-msg.error {
  color: var(--danger);
}

.no-tags {
  color: var(--text-muted);
  font-style: italic;
  font-size: 0.875rem;
}
</style>