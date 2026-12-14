import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import type { ScenarioKey, Store } from '@/types'
import { stores } from '@/mock'

const STORE_KEY = 'qinghe-current-store'

export const useDemoStore = defineStore('demo', () => {
  const scenario = ref<ScenarioKey>('chain-tea')
  const liveEnabled = ref(true)

  const storeList = ref<Store[]>(stores)
  const savedId = localStorage.getItem(STORE_KEY)
  const currentStoreId = ref(
    storeList.value.some((s) => s.id === savedId) ? savedId! : storeList.value[0].id,
  )

  const currentStore = computed(
    () => storeList.value.find((s) => s.id === currentStoreId.value) ?? storeList.value[0],
  )

  function setScenario(key: ScenarioKey) {
    scenario.value = key
  }

  function setCurrentStore(id: string) {
    if (storeList.value.some((s) => s.id === id)) {
      currentStoreId.value = id
      localStorage.setItem(STORE_KEY, id)
    }
  }

  return {
    scenario,
    liveEnabled,
    storeList,
    currentStoreId,
    currentStore,
    setScenario,
    setCurrentStore,
  }
})
