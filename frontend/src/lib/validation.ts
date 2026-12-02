export type Errors<T extends string> = Partial<Record<T, string>>;

const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

export function validateLogin(values: { email: string; password: string }): Errors<"email" | "password"> {
  const errors: Errors<"email" | "password"> = {};
  if (!values.email.trim()) errors.email = "Email is required";
  else if (!EMAIL.test(values.email.trim())) errors.email = "Enter a valid email address";
  if (!values.password) errors.password = "Password is required";
  return errors;
}

export function validatePassword(password: string): string | undefined {
  if (password.length < 10) return "Password must be at least 10 characters";
  if (password.length > 128) return "Password must be at most 128 characters";
  if (!/[A-Za-z]/.test(password) || !/\d/.test(password)) return "Password must contain letters and numbers";
  return undefined;
}

export function validateRegister(values: {
  email: string;
  password: string;
  confirmPassword: string;
  displayName: string;
}): Errors<"email" | "password" | "confirmPassword" | "displayName"> {
  const errors: Errors<"email" | "password" | "confirmPassword" | "displayName"> = {};
  const name = values.displayName.trim();
  if (name.length < 2) errors.displayName = "Name must be at least 2 characters";
  else if (name.length > 100) errors.displayName = "Name must be at most 100 characters";
  if (!values.email.trim()) errors.email = "Email is required";
  else if (!EMAIL.test(values.email.trim())) errors.email = "Enter a valid email address";
  const passwordError = validatePassword(values.password);
  if (passwordError) errors.password = passwordError;
  if (values.confirmPassword !== values.password) errors.confirmPassword = "Passwords do not match";
  return errors;
}

export function hasErrors(errors: object): boolean {
  return Object.values(errors).some(Boolean);
}
