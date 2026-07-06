type ErrorListener = (message: string) => void;

const listeners = new Set<ErrorListener>();

export function subscribeGlobalError(listener: ErrorListener) {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

export function notifyGlobalError(message: string) {
  listeners.forEach((listener) => listener(message));
}

export function installGlobalErrorHandlers() {
  if (typeof window === "undefined") {
    return () => undefined;
  }

  const onError = (event: ErrorEvent) => {
    notifyGlobalError(event.error instanceof Error ? event.error.message : "页面发生未知错误");
  };

  const onUnhandledRejection = (event: PromiseRejectionEvent) => {
    const reason = event.reason;
    notifyGlobalError(reason instanceof Error ? reason.message : "请求处理失败，请稍后重试");
  };

  window.addEventListener("error", onError);
  window.addEventListener("unhandledrejection", onUnhandledRejection);

  return () => {
    window.removeEventListener("error", onError);
    window.removeEventListener("unhandledrejection", onUnhandledRejection);
  };
}
