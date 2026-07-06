import { describe, expect, it } from "vitest";
import { hasFieldErrors, validateLoginForm } from "./validation";

describe("validateLoginForm", () => {
  it("requires username and password", () => {
    const errors = validateLoginForm("", "");
    expect(errors.username).toBeTruthy();
    expect(errors.password).toBeTruthy();
    expect(hasFieldErrors(errors)).toBe(true);
  });

  it("rejects invalid username format", () => {
    const errors = validateLoginForm("a", "admin123");
    expect(errors.username).toContain("2–32");
  });

  it("passes valid credentials", () => {
    const errors = validateLoginForm("admin", "admin123");
    expect(hasFieldErrors(errors)).toBe(false);
  });
});
