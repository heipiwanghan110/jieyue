<script setup>
import { onUnmounted, reactive, ref } from "vue";
import { login } from "../api/auth";
import { hasFieldErrors, validateLoginForm } from "../lib/validation";

const emit = defineEmits(["success"]);

const form = reactive({ username: "", password: "" });
const fieldErrors = reactive({ username: "", password: "" });
const formError = ref("");
const submitting = ref(false);
let submitTimer = null;
let inFlight = false;

function clearFieldError(key) {
  fieldErrors[key] = "";
}

function resetFieldErrors() {
  fieldErrors.username = "";
  fieldErrors.password = "";
}

async function submitLogin() {
  if (inFlight) {
    return;
  }

  const nextErrors = validateLoginForm(form.username, form.password);
  resetFieldErrors();
  Object.assign(fieldErrors, nextErrors);
  formError.value = "";

  if (hasFieldErrors(nextErrors)) {
    return;
  }

  inFlight = true;
  submitting.value = true;

  try {
    const user = await login(form.username.trim(), form.password);
    form.password = "";
    emit("success", user);
  } catch (error) {
    formError.value = error.message || "登录失败，请稍后重试";
  } finally {
    inFlight = false;
    submitting.value = false;
  }
}

function handleSubmit() {
  if (submitTimer) {
    clearTimeout(submitTimer);
  }
  submitTimer = setTimeout(() => {
    submitTimer = null;
    void submitLogin();
  }, 400);
}

onUnmounted(() => {
  if (submitTimer) {
    clearTimeout(submitTimer);
  }
});
</script>

<template>
  <section class="login-screen">
    <form class="login-card" data-test="login-form" novalidate @submit.prevent="handleSubmit">
      <div class="login-brand">
        <span class="login-brand-mark" aria-hidden="true">AW</span>
        <div>
          <p class="eyebrow" translate="no">AW</p>
          <h1 class="login-title">订单与提成系统</h1>
        </div>
      </div>

      <label class="field" for="login-username">
        <span class="field-label">用户名</span>
        <input
          id="login-username"
          v-model="form.username"
          data-test="login-username"
          name="username"
          autocomplete="username"
          placeholder="例如 admin…"
          spellcheck="false"
          :aria-invalid="Boolean(fieldErrors.username)"
          @input="clearFieldError('username')"
        />
        <p v-if="fieldErrors.username" class="field-error" role="alert">{{ fieldErrors.username }}</p>
      </label>

      <label class="field" for="login-password">
        <span class="field-label">密码</span>
        <input
          id="login-password"
          v-model="form.password"
          data-test="login-password"
          name="password"
          type="password"
          autocomplete="current-password"
          placeholder="请输入密码…"
          spellcheck="false"
          :aria-invalid="Boolean(fieldErrors.password)"
          @input="clearFieldError('password')"
        />
        <p v-if="fieldErrors.password" class="field-error" role="alert">{{ fieldErrors.password }}</p>
      </label>

      <p
        v-if="formError"
        class="login-error login-error-box"
        data-test="login-error"
        role="alert"
        aria-live="polite"
      >
        {{ formError }}
      </p>

      <button
        class="primary-action login-submit"
        data-test="login-submit"
        type="submit"
        :disabled="submitting"
        :aria-busy="submitting"
      >
        {{ submitting ? "登录中…" : "登录" }}
      </button>

      <p class="login-accounts">
        测试账号：管理员 <span translate="no">admin / admin123</span>；销售员
        <span translate="no">sales / sales123</span>
      </p>
    </form>
  </section>
</template>

<style scoped>
.login-screen {
  min-height: 100vh;
  min-height: 100dvh;
  display: grid;
  place-items: center;
  padding: max(18px, env(safe-area-inset-top)) max(16px, env(safe-area-inset-right))
    max(18px, env(safe-area-inset-bottom)) max(16px, env(safe-area-inset-left));
  background:
    radial-gradient(circle at 20% 18%, rgba(240, 180, 90, 0.26), transparent 28%),
    radial-gradient(circle at 82% 20%, rgba(79, 155, 115, 0.16), transparent 30%),
    var(--jy-bg-gradient);
  color: var(--jy-text-primary);
}

.login-card {
  width: min(390px, 100%);
  display: grid;
  gap: 16px;
  padding: 28px;
  border: 1px solid var(--jy-card-border);
  border-radius: 28px;
  background: rgba(255, 255, 255, 0.84);
  box-shadow: var(--jy-card-shadow);
  backdrop-filter: blur(16px);
}

.login-brand {
  display: flex;
  gap: 12px;
  align-items: center;
  margin-bottom: 2px;
}

.login-brand-mark {
  display: grid;
  flex-shrink: 0;
  width: 46px;
  height: 46px;
  place-items: center;
  border-radius: 16px;
  background: var(--jy-brand-mark-bg);
  color: var(--jy-brand-mark-text);
  font-weight: 800;
  letter-spacing: 0.02em;
}

.login-brand :deep(.eyebrow) {
  margin: 0 0 3px;
  font-size: 12px;
}

.login-title {
  margin: 0;
  font-size: 1.28rem;
  line-height: 1.25;
  color: var(--jy-text-primary);
}

.field {
  display: grid;
  gap: 7px;
}

.field-label {
  font-size: 13px;
  font-weight: 700;
  color: var(--jy-text-primary);
}

.field input {
  width: 100%;
  padding: 13px 14px;
  border: 1px solid rgba(22, 51, 47, 0.12);
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.86);
  color: var(--jy-text-primary);
  font: inherit;
  font-size: 15px;
  touch-action: manipulation;
  transition: border-color 0.2s ease, box-shadow 0.2s ease, background-color 0.2s ease;
}

.field input::placeholder {
  color: #89938f;
}

.field input:hover {
  border-color: rgba(22, 51, 47, 0.22);
  background: #fff;
}

.field input:focus-visible {
  outline: 2px solid var(--jy-focus);
  outline-offset: 2px;
  border-color: var(--jy-focus);
  background: #fff;
  box-shadow: 0 0 0 4px rgba(79, 155, 115, 0.12);
}

.field-error {
  margin: 0;
  color: #b42318;
  font-size: 0.82rem;
}

.login-error {
  margin: 0;
  color: #b42318;
}

.login-error-box {
  padding: 10px 12px;
  border: 1px solid rgba(180, 35, 24, 0.1);
  border-radius: 16px;
  background: rgba(180, 35, 24, 0.06);
  font-size: 0.86rem;
  line-height: 1.5;
}

.login-submit {
  width: 100%;
  min-height: 48px;
  margin-top: 4px;
  font-weight: 700;
  box-shadow: 0 14px 28px rgba(217, 141, 50, 0.22);
}

.login-accounts {
  margin: 0;
  color: var(--jy-text-muted);
  font-size: 0.78rem;
  line-height: 1.6;
  text-align: center;
}

@media (prefers-reduced-motion: reduce) {
  .field input {
    transition: none;
  }
}

@media (max-width: 560px) {
  .login-screen {
    place-items: stretch;
  }

  .login-card {
    border-radius: 24px;
    padding: 22px 20px;
  }
}
</style>
