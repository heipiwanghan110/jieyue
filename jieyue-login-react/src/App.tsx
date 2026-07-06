import { lazy, Suspense, useCallback, useEffect, useState } from "react";
import { ErrorBoundary } from "./components/ErrorBoundary";
import { fetchCurrentUser, logoutRequest } from "./lib/auth";
import { installGlobalErrorHandlers, subscribeGlobalError } from "./lib/globalError";
import type { AuthUser } from "./types/auth";
import "./styles/global.css";

const LoginPage = lazy(() =>
  import("./components/LoginPage").then((module) => ({ default: module.LoginPage })),
);

export function App() {
  const [authReady, setAuthReady] = useState(false);
  const [currentUser, setCurrentUser] = useState<AuthUser | null>(null);
  const [globalError, setGlobalError] = useState("");

  useEffect(() => {
    let active = true;

    fetchCurrentUser()
      .then((user) => {
        if (active) {
          setCurrentUser(user);
        }
      })
      .finally(() => {
        if (active) {
          setAuthReady(true);
        }
      });

    return () => {
      active = false;
    };
  }, []);

  useEffect(() => subscribeGlobalError(setGlobalError), []);

  useEffect(() => installGlobalErrorHandlers(), []);

  const handleLoginSuccess = useCallback((user: AuthUser) => {
    setCurrentUser(user);
    setGlobalError("");
  }, []);

  const handleLogout = useCallback(async () => {
    await logoutRequest();
    setCurrentUser(null);
  }, []);

  if (!authReady) {
    return (
      <main className="auth-loading" aria-live="polite">
        正在加载…
      </main>
    );
  }

  if (!currentUser) {
    return (
      <ErrorBoundary>
        {globalError ? (
          <p className="global-error" role="alert" aria-live="polite">
            {globalError}
          </p>
        ) : null}
        <Suspense fallback={<main className="auth-loading">正在加载登录页…</main>}>
          <LoginPage onSuccess={handleLoginSuccess} />
        </Suspense>
      </ErrorBoundary>
    );
  }

  return (
    <main className="app-shell">
      <header className="app-header">
        <div>
          <p className="eyebrow">捷粤科技</p>
          <h1>欢迎，{currentUser.displayName}</h1>
          <p className="role">{currentUser.roleLabel}</p>
        </div>
        <button type="button" className="ghost-action" onClick={() => void handleLogout()}>
          退出登录
        </button>
      </header>
      <section className="menu-preview" aria-label="授权菜单">
        {currentUser.menus.map((menu) => (
          <span key={menu.key} className="menu-chip">
            {menu.label}
          </span>
        ))}
      </section>
    </main>
  );
}
