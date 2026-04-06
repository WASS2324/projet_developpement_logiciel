<script setup lang="ts">
/**
 * Composant ImageKeywords
 * Gère l'affichage, l'ajout et la suppression des mots-clés liés à une image.
 */
import { ref, watch, computed } from "vue"
import api from '../../services/api'
import { currentUserId } from '../../auth' // ID de l'utilisateur actuellement connecté

const props = defineProps<{
  imageId: number | null // ID de l'image de référence
}>()

const keywords = ref<string[]>([]) // Liste dynamique des mots-clés
const newKeyword = ref("") // Modèle pour le champ de saisie
const message = ref("") // Message d'état (erreur/succès)
const imageOwnerId = ref<number | null>(null) // ID du propriétaire de l'image (récupéré)

/**
 * Calcule si l'utilisateur connecté est le propriétaire de l'image.
 */
const isOwner = computed(() => {
  return currentUserId.value !== null && currentUserId.value === imageOwnerId.value
})

/**
 * Récupère les mots-clés et l'ID du propriétaire de l'image.
 */
const fetchKeywords = async () => {
  if (!props.imageId) return

  try {
    const response = await api.get(`/images`)
    const img = response.data.find((i:any) => i.id === props.imageId)
    keywords.value = img?.keywords ?? []
    imageOwnerId.value = img?.userId ?? null // On récupère l'ID du propriétaire
  } catch {
    message.value = "Erreur récupération mots-clés"
  }
}

/**
 * Ajoute un nouveau mot-clé en appelant l'endpoint backend dédié.
 * Rafraîchit la liste après succès.
 */
/**
 * Envoie une requête PUT pour ajouter un mot-clé.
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
 * Supprime un mot-clé spécifique.
 * @param tag Le mot-clé à retirer
 */
/**
 * Envoie une requête DELETE pour supprimer un mot-clé.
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
  margin-top: 1.5rem;
  padding: 1.5rem;
  background: rgba(100, 108, 255, 0.03);
  border: 1px solid rgba(136, 136, 136, 0.15);
  border-radius: 16px;
  text-align: left;
}

body.night-mode-body .keywords-container {
  background: rgba(255, 255, 255, 0.02);
  border-color: rgba(255, 255, 255, 0.08);
}

.keywords-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 1.2rem;
  color: #1e293b;
}

body.night-mode-body .keywords-header {
  color: #e2e8f0;
}

.keywords-header i {
  color: #646cff;
  font-size: 1.1rem;
}

.keywords-header h3 {
  margin: 0;
  font-size: 1.1rem;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.05em;
}

.tags-wrapper {
  margin-bottom: 1rem;
}

.tags-list {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.elegant-tag {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 6px 14px;
  background: white;
  border: 1px solid #e2e8f0;
  border-radius: 50px;
  font-size: 0.9rem;
  font-weight: 600;
  color: #475569;
  box-shadow: 0 2px 4px rgba(0,0,0,0.02);
  transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);
}

body.night-mode-body .elegant-tag {
  background: #1e293b;
  border-color: #334155;
  color: #cbd5e1;
}

.elegant-tag:hover {
  transform: translateY(-1px);
  border-color: #646cff;
  box-shadow: 0 4px 6px rgba(100, 108, 255, 0.1);
}

.tag-remove-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 18px;
  height: 18px;
  padding: 0;
  border: none;
  background: #f1f5f9;
  color: #94a3b8;
  border-radius: 50%;
  cursor: pointer;
  font-size: 0.7rem;
  transition: all 0.2s;
}

body.night-mode-body .tag-remove-btn {
  background: #334155;
  color: #64748b;
}

.tag-remove-btn:hover {
  background: #fee2e2;
  color: #ef4444;
}

/* Animations de liste */
.list-enter-active, .list-leave-active {
  transition: all 0.3s ease;
}
.list-enter-from, .list-leave-to {
  opacity: 0;
  transform: scale(0.8);
}

.add-tag-box {
  margin-top: 1.2rem;
  padding-top: 1.2rem;
  border-top: 1px dashed rgba(136, 136, 136, 0.2);
}

.input-group {
  display: flex;
  gap: 10px;
}

.input-group input {
  flex: 1;
  padding: 10px 15px;
  border: 2px solid #e2e8f0;
  border-radius: 10px;
  font-size: 0.95rem;
  background: white;
  transition: all 0.2s;
  font-family: inherit;
}

body.night-mode-body .input-group input {
  background: #0f172a;
  border-color: #334155;
  color: white;
}

.input-group input:focus {
  outline: none;
  border-color: #646cff;
}

.add-btn {
  width: 44px;
  height: 44px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #646cff;
  color: white;
  border: none;
  border-radius: 10px;
  cursor: pointer;
  transition: all 0.2s;
}

.add-btn:hover:not(:disabled) {
  background: #4f46e5;
  transform: scale(1.05);
}

.add-btn:disabled {
  background: #cbd5e1;
  cursor: not-allowed;
}

.status-msg {
  margin-top: 8px;
  font-size: 0.85rem;
  color: #10b981;
  font-weight: 500;
}

.status-msg.error {
  color: #ef4444;
}

.no-tags {
  color: #94a3b8;
  font-style: italic;
  font-size: 0.9rem;
}
</style>