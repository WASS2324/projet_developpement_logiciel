<script setup lang="ts">
import { ref } from 'vue'

const isNightMode = ref(false)

const toggleNightMode = () => {
  isNightMode.value = !isNightMode.value
  document.body.classList.toggle('dark', isNightMode.value)
}
</script>

<template>
  <button class="theme-toggle-switch" :class="{ 'is-active': isNightMode }" @click="toggleNightMode" :title="isNightMode ? 'Passer au mode clair' : 'Passer au mode sombre'">
    <div class="toggle-track">
      <div class="toggle-thumb">
        <i class="fa-solid fa-moon" v-if="isNightMode"></i>
        <i class="fa-solid fa-sun" v-else></i>
      </div>
    </div>
  </button>
</template>

<style scoped>
.theme-toggle-switch {
  background: transparent;
  border: none;
  cursor: pointer;
  padding: 0;
  display: flex;
  align-items: center;
}

.toggle-track {
  width: 46px;
  height: 24px;
  background: var(--bg-subtle);
  border-radius: var(--r-full);
  position: relative;
  transition: background 0.25s var(--ease);
  border: 1px solid var(--border);
  box-shadow: inset 0 1px 3px rgba(0,0,0,0.08);
}

.theme-toggle-switch.is-active .toggle-track {
  background: #1E293B;
  border-color: #334155;
}

.toggle-thumb {
  position: absolute;
  top: 1px;
  left: 1px;
  width: 20px;
  height: 20px;
  background: #fff;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: transform 0.28s cubic-bezier(0.4, 0, 0.2, 1);
  box-shadow: 0 1px 4px rgba(0,0,0,0.18);
}

.theme-toggle-switch.is-active .toggle-thumb {
  transform: translateX(22px);
  background: #334155;
}

.toggle-thumb i {
  font-size: 0.7rem;
}

.fa-sun  { color: #F59E0B; }
.fa-moon { color: #94A3B8; }
</style>