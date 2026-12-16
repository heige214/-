<template>
  <RouterView />
  <Transition name="fade">
    <div v-if="text" class="sv-toast" :class="{ err: isError }">{{ text }}</div>
  </Transition>
</template>

<script setup lang="ts">
import { RouterView } from 'vue-router'
import { useToast } from '@/composables/useToast'

const { text, isError } = useToast()
</script>

<style>
.fade-enter-active,
.fade-leave-active { transition: opacity 0.2s; }
.fade-enter-from,
.fade-leave-to { opacity: 0; }
</style>
