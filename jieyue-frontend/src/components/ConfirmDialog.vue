<script setup>
import { confirmAccept, confirmCancel, useConfirmState } from "../lib/confirm";

const state = useConfirmState();
</script>

<template>
  <div
    v-if="state.visible"
    class="modal-backdrop confirm-backdrop"
    data-test="app-confirm-dialog"
    @click.self="confirmCancel"
  >
    <div class="confirm-dialog" role="alertdialog" aria-modal="true" aria-live="assertive">
      <p class="confirm-dialog-message" data-test="app-confirm-message">{{ state.message }}</p>
      <div class="confirm-dialog-actions">
        <button
          class="ghost-action confirm-dialog-cancel"
          data-test="app-confirm-cancel"
          type="button"
          @click="confirmCancel"
        >
          取消
        </button>
        <button
          class="primary-action confirm-dialog-ok"
          data-test="app-confirm-ok"
          type="button"
          @click="confirmAccept"
        >
          确定
        </button>
      </div>
    </div>
  </div>
</template>
