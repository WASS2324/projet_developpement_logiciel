<script setup lang="ts">
import { ref } from 'vue'

const isNightMode = ref(false)

const toggleNightMode = () => {
  isNightMode.value = !isNightMode.value

  if (isNightMode.value) {
    document.body.classList.add('night-mode-body')
  } else {
    document.body.classList.remove('night-mode-body')
  }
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
  width: 50px;
  height: 26px;
  background-color: #e2e8f0;
  border-radius: 30px;
  position: relative;
  transition: background-color 0.3s ease;
  box-shadow: inset 0 2px 4px rgba(0,0,0,0.1);
  border: 1px solid #cbd5e1;
}

.theme-toggle-switch.is-active .toggle-track {
  background-color: #334155;
  border-color: #1e293b;
}

.toggle-thumb {
  position: absolute;
  top: 1px;
  left: 1px;
  width: 22px;
  height: 22px;
  background-color: white;
  border-radius: 50%;
  border: 1px solid #e2e8f0;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: transform 0.3s cubic-bezier(0.4, 0.0, 0.2, 1);
  box-shadow: 0 1px 3px rgba(0,0,0,0.2);
}

.theme-toggle-switch.is-active .toggle-thumb {
  transform: translateX(24px);
  background-color: #1e293b;
  border-color: #475569;
}

.toggle-thumb i {
  font-size: 0.75rem;
}

.fa-sun {
  color: #f59e0b;
}

.fa-moon {
  color: #cbd5e1;
}
</style>