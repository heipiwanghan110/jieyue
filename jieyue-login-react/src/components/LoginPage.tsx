import { useLoginForm } from "../hooks/useLoginForm";
import type { AuthUser } from "../types/auth";
import { LoginField } from "./LoginField";
import styles from "./LoginPage.module.css";

type LoginPageProps = {
  onSuccess: (user: AuthUser) => void;
};

export function LoginPage({ onSuccess }: LoginPageProps) {
  const {
    username,
    password,
    fieldErrors,
    formError,
    submitting,
    handleSubmit,
    updateUsername,
    updatePassword,
  } = useLoginForm({ onSuccess });

  return (
    <main className={styles.screen}>
      <form
        className={styles.card}
        data-testid="login-form"
        noValidate
        onSubmit={handleSubmit}
      >
        <p className={styles.eyebrow} translate="no">
          捷粤科技
        </p>
        <h1 className={styles.title}>订单与提成系统</h1>
        <p className={styles.hint}>请登录后继续访问业务页面。</p>

        <LoginField
          id="login-username"
          label="用户名"
          name="username"
          value={username}
          autoComplete="username"
          placeholder="例如 admin…"
          error={fieldErrors.username}
          onChange={updateUsername}
        />

        <LoginField
          id="login-password"
          label="密码"
          type="password"
          name="password"
          value={password}
          autoComplete="current-password"
          placeholder="请输入密码…"
          error={fieldErrors.password}
          onChange={updatePassword}
        />

        {formError ? (
          <p className={styles.formError} data-testid="login-error" role="alert" aria-live="polite">
            {formError}
          </p>
        ) : null}

        <button
          type="submit"
          className={styles.submit}
          data-testid="login-submit"
          disabled={submitting}
          aria-busy={submitting}
        >
          {submitting ? "登录中…" : "登录"}
        </button>

        <p className={styles.accounts}>
          测试账号：管理员 admin / admin123；销售员 sales / sales123
        </p>
      </form>
    </main>
  );
}
