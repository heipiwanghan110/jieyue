<script setup>
defineProps({
  tabs: {
    type: Array,
    default: () => [],
  },
  activeKey: {
    type: String,
    default: "",
  },
});

const emit = defineEmits(["select", "close"]);

function handleSelect(key) {
  emit("select", key);
}

function handleClose(key, event) {
  event.stopPropagation();
  emit("close", key);
}
</script>

<template>
  <nav v-if="tabs.length" class="workspace-tabs" aria-label="工作区页签" data-test="workspace-tabs">
    <div class="workspace-tabs-inner">
      <button
        v-for="tab in tabs"
        :key="tab.key"
        class="workspace-tab"
        :class="{ active: tab.key === activeKey }"
        type="button"
        :data-test="`workspace-tab-${tab.key}`"
        :aria-selected="tab.key === activeKey"
        @click="handleSelect(tab.key)"
      >
        <span
          class="workspace-tab-indicator"
          :class="{ visible: tab.key === activeKey }"
          aria-hidden="true"
        ></span>
        <span class="workspace-tab-label">{{ tab.label }}</span>
        <span
          v-if="tabs.length > 1"
          class="workspace-tab-close"
          role="button"
          tabindex="-1"
          aria-label="关闭页签"
          :data-test="`workspace-tab-close-${tab.key}`"
          @click="handleClose(tab.key, $event)"
        >×</span>
      </button>
    </div>
  </nav>
</template>
