import { Component, type ErrorInfo, type ReactNode } from "react";

type ErrorBoundaryProps = {
  children: ReactNode;
};

type ErrorBoundaryState = {
  message: string | null;
};

export class ErrorBoundary extends Component<ErrorBoundaryProps, ErrorBoundaryState> {
  state: ErrorBoundaryState = { message: null };

  static getDerivedStateFromError(error: Error): ErrorBoundaryState {
    return { message: error.message || "页面渲染失败" };
  }

  componentDidCatch(error: Error, info: ErrorInfo) {
    console.error("[ErrorBoundary]", error, info.componentStack);
  }

  render() {
    if (this.state.message) {
      return (
        <main className="login-screen" role="alert">
          <section className="login-card">
            <h1>系统异常</h1>
            <p className="login-error">{this.state.message}</p>
            <button
              type="button"
              className="login-submit"
              onClick={() => this.setState({ message: null })}
            >
              重新加载
            </button>
          </section>
        </main>
      );
    }

    return this.props.children;
  }
}
