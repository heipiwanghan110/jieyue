import { reactive } from "vue";

const state = reactive({
  visible: false,
  title: "提示",
  message: "",
  resolve: null,
});

export function useAlertState() {
  return state;
}

export function showAlert(message, title = "提示") {
  return new Promise((resolve) => {
    state.title = title;
    state.message = message;
    state.visible = true;
    state.resolve = resolve;
  });
}

export function alertAccept() {
  state.visible = false;
  state.resolve?.();
  state.resolve = null;
  state.message = "";
  state.title = "提示";
}
