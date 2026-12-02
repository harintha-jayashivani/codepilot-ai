import type { Settings } from "./types";

export type Theme = Settings["theme"];

export function applyTheme(theme: Theme) {
  if (typeof window === "undefined") return;
  try {
    localStorage.setItem("cp-theme", theme);
  } catch {
    // storage may be unavailable (private mode); theme still applies for this page view
  }
  const dark = theme === "DARK" || (theme === "SYSTEM" && window.matchMedia("(prefers-color-scheme: dark)").matches);
  document.documentElement.classList.toggle("dark", dark);
}

export function currentTheme(): Theme {
  try {
    const stored = localStorage.getItem("cp-theme");
    if (stored === "LIGHT" || stored === "DARK" || stored === "SYSTEM") return stored;
  } catch {
    // ignore
  }
  return "DARK";
}
