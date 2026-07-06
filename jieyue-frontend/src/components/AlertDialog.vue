<script setup>
import { alertAccept, useAlertState } from "../lib/alert";

const state = useAlertState();
</script>

<template>
  <div
    v-if="state.visible"
    class="modal-backdrop confirm-backdrop"
    data-test="app-alert-dialog"
    @click.self="alertAccept"
  >
    <div class="confirm-dialog" role="alertdialog" aria-modal="true" aria-live="assertive">
      <p class="confirm-dialog-title" data-test="app-alert-title">{{ state.title }}</p>
      <p class="confirm-dialog-message" data-test="app-alert-message">{{ state.message }}</p>
      <div class="confirm-dialog-actions">
        <button
          class="primary-action confirm-dialog-ok"
          data-test="app-alert-ok"
          type="button"
          @click="alertAccept"
        >
          确定
        </button>
      </div>
    </div>
  </div>
</template>
