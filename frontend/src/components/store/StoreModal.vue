<template>
  <Teleport to="body">
    <div v-if="modelValue" class="sv-mask" @click.self="close">
      <div class="sv-modal" :class="{ wide }">
        <div class="sv-modal-head">
          <h3>{{ title }}</h3>
          <button class="sv-modal-close" aria-label="关闭" @click="close">×</button>
        </div>
        <div class="sv-modal-body">
          <slot />
        </div>
        <div v-if="$slots.footer" class="sv-modal-foot">
          <slot name="footer" />
        </div>
      </div>
    </div>
  </Teleport>
</template>

<script setup lang="ts">
defineProps<{ modelValue: boolean; title: string; wide?: boolean }>()
const emit = defineEmits<{ 'update:modelValue': [value: boolean] }>()
function close() { emit('update:modelValue', false) }
</script>
