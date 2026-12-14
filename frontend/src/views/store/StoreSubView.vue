<template>
  <div class="sub-view">
    <h2>{{ title }}</h2>
    <div class="sub-body paper-card">
      <p>{{ title }} · 页面占位</p>
      <small>将在对应里程碑填充真实内容 · 演示数据</small>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const title = computed(() => (route.meta.title as string) ?? '页面')
</script>

<style scoped>
h2 {
  font-family: var(--font-serif);
  font-size: 18px;
  margin: 4px 0 16px;
  font-weight: 500;
}
.sub-body {
  padding: 48px 20px;
  text-align: center;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.sub-body p {
  margin: 0;
  font-size: 14px;
  color: var(--ink-soft);
}
.sub-body small {
  font-size: 11px;
  color: var(--ink-faint);
}
</style>
