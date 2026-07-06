import { reactive } from "vue";

const state = reactive({
  visible: false,
  message: "",
  resolve: null,
});

export function useConfirmState() {
  return state;
}

export function showConfirm(message) {
  return new Promise((resolve) => {
    state.message = message;
    state.visible = true;
    state.resolve = resolve;
  });
}

export function confirmAccept() {
  state.visible = false;
  state.resolve?.(true);
  state.resolve = null;
  state.message = "";
}

export function confirmCancel() {
  state.visible = false;
  state.resolve?.(false);
  state.resolve = null;
  state.message = "";
}
