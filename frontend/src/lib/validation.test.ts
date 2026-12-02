import { describe, expect, it } from "vitest";
import { hasErrors, validateLogin, validatePassword, validateRegister } from "./validation";

describe("validateLogin", () => {
  it("requires a valid email and a password", () => {
    expect(validateLogin({ email: "", password: "" })).toEqual({ email: "Email is required", password: "Password is required" });
    expect(validateLogin({ email: "nope", password: "x" }).email).toBe("Enter a valid email address");
    expect(hasErrors(validateLogin({ email: "a@b.co", password: "x" }))).toBe(false);
  });
});

describe("validatePassword", () => {
  it("mirrors the backend policy", () => {
    expect(validatePassword("short1")).toMatch(/at least 10/);
    expect(validatePassword("onlyletterspassword")).toMatch(/letters and numbers/);
    expect(validatePassword("1234567890123")).toMatch(/letters and numbers/);
    expect(validatePassword("Password1234")).toBeUndefined();
  });
});

describe("validateRegister", () => {
  it("validates every field and password confirmation", () => {
    const errors = validateRegister({ displayName: "A", email: "bad", password: "Password1234", confirmPassword: "Password12345" });
    expect(errors.displayName).toBeDefined();
    expect(errors.email).toBeDefined();
    expect(errors.password).toBeUndefined();
    expect(errors.confirmPassword).toBe("Passwords do not match");
  });

  it("passes for valid input", () => {
    expect(hasErrors(validateRegister({ displayName: "Ada", email: "ada@example.com", password: "Password1234", confirmPassword: "Password1234" }))).toBe(false);
  });
});
