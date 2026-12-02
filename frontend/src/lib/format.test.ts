import { describe, expect, it } from "vitest";
import { categoryLabel, languageFromFileName, lineRange, relativeTime, validateSourceFile, MAX_UPLOAD_BYTES } from "./format";

describe("languageFromFileName", () => {
  it.each([
    ["Main.java", "JAVA"],
    ["app.PY", "PYTHON"],
    ["index.mjs", "JAVASCRIPT"],
    ["Component.tsx", "TYPESCRIPT"],
  ])("detects %s as %s", (name, expected) => {
    expect(languageFromFileName(name)).toBe(expected);
  });

  it("returns null for unsupported files", () => {
    expect(languageFromFileName("script.sh")).toBeNull();
    expect(languageFromFileName(".env")).toBeNull();
  });
});

describe("validateSourceFile", () => {
  it("accepts supported files within the size limit", () => {
    expect(validateSourceFile({ name: "a.py", size: 10 })).toEqual({ ok: true, language: "PYTHON" });
  });

  it("rejects unsupported, empty and oversized files", () => {
    expect(validateSourceFile({ name: "a.exe", size: 10 }).ok).toBe(false);
    expect(validateSourceFile({ name: "a.ts", size: 0 }).ok).toBe(false);
    expect(validateSourceFile({ name: "a.ts", size: MAX_UPLOAD_BYTES + 1 }).ok).toBe(false);
  });
});

describe("formatting helpers", () => {
  it("formats line ranges", () => {
    expect(lineRange(undefined, undefined)).toBeNull();
    expect(lineRange(3, 3)).toBe("L3");
    expect(lineRange(3, 7)).toBe("L3–7");
  });

  it("formats categories", () => {
    expect(categoryLabel("RESOURCE_MANAGEMENT")).toBe("Resource Management");
  });

  it("formats relative times", () => {
    const now = new Date("2026-01-10T12:00:00Z");
    expect(relativeTime("2026-01-10T11:59:30Z", now)).toBe("just now");
    expect(relativeTime("2026-01-10T11:00:00Z", now)).toBe("1h ago");
    expect(relativeTime("2026-01-08T12:00:00Z", now)).toBe("2d ago");
  });
});
