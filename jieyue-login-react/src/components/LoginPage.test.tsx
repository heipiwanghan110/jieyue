import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { LoginPage } from "./LoginPage";

describe("LoginPage", () => {
  beforeEach(() => {
    vi.stubGlobal("fetch", vi.fn());
    sessionStorage.clear();
  });

  it("shows validation errors for empty form", async () => {
    const user = userEvent.setup();
    render(<LoginPage onSuccess={vi.fn()} />);

    await user.click(screen.getByTestId("login-submit"));

    expect(await screen.findByText("请输入用户名")).toBeInTheDocument();
    expect(screen.getByText("请输入密码")).toBeInTheDocument();
  });

  it("shows server error when login fails", async () => {
    const user = userEvent.setup();
    vi.mocked(fetch).mockResolvedValueOnce(
      new Response(JSON.stringify({ message: "用户名或密码错误" }), { status: 401 }),
    );

    render(<LoginPage onSuccess={vi.fn()} />);

    await user.type(screen.getByLabelText("用户名"), "admin");
    await user.type(screen.getByLabelText("密码"), "wrong-password");
    await user.click(screen.getByTestId("login-submit"));

    expect(await screen.findByTestId("login-error")).toHaveTextContent("用户名或密码错误");
  });

  it("calls onSuccess and stores token in sessionStorage", async () => {
    const user = userEvent.setup();
    const onSuccess = vi.fn();

    vi.mocked(fetch).mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          token: "react-token",
          username: "admin",
          displayName: "管理员",
          role: "ADMIN",
          roleLabel: "管理员",
          menus: [{ key: "dashboard", label: "首页" }],
        }),
        { status: 200 },
      ),
    );

    render(<LoginPage onSuccess={onSuccess} />);

    await user.type(screen.getByLabelText("用户名"), "admin");
    await user.type(screen.getByLabelText("密码"), "admin123");
    await user.click(screen.getByTestId("login-submit"));

    await waitFor(() => {
      expect(onSuccess).toHaveBeenCalledWith(
        expect.objectContaining({ username: "admin", displayName: "管理员" }),
      );
    });
    expect(sessionStorage.getItem("jieyue_auth_token")).toBe("react-token");
  });
});
