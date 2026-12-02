"use client";

import { LogOut, Menu, Moon, Sun, X } from "lucide-react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { useState, useSyncExternalStore, type ReactNode } from "react";
import { api } from "@/lib/api";
import { useAuth } from "@/lib/auth";
import { cn } from "@/lib/cn";
import { applyTheme } from "@/lib/theme";
import type { Settings } from "@/lib/types";
import { NAV_SECTIONS } from "./nav";

function Logo() {
  return (
    <Link href="/dashboard" className="flex items-center gap-2 px-2 text-sm font-semibold tracking-tight text-text">
      <span className="flex size-6 items-center justify-center rounded-md bg-accent font-mono text-[11px] font-bold text-accent-text">{"</>"}</span>
      CodePilot AI
    </Link>
  );
}

function Sidebar({ onNavigate }: { onNavigate?: () => void }) {
  const pathname = usePathname();
  return (
    <nav aria-label="Main navigation" className="flex-1 space-y-5 overflow-y-auto px-3 py-4">
      {NAV_SECTIONS.map((section, i) => (
        <div key={i}>
          {section.title && <p className="mb-1.5 px-2 text-[10px] font-semibold uppercase tracking-wider text-faint">{section.title}</p>}
          <ul className="space-y-0.5">
            {section.items.map(({ href, label, icon: Icon }) => {
              const active = pathname === href || pathname.startsWith(href + "/");
              return (
                <li key={href}>
                  <Link
                    href={href}
                    onClick={onNavigate}
                    aria-current={active ? "page" : undefined}
                    className={cn(
                      "flex items-center gap-2.5 rounded-md px-2 py-1.5 text-sm transition-colors",
                      active ? "bg-surface-3 text-text" : "text-muted hover:bg-surface-2 hover:text-text",
                    )}
                  >
                    <Icon className={cn("size-4", active ? "text-accent" : "text-faint")} />
                    {label}
                  </Link>
                </li>
              );
            })}
          </ul>
        </div>
      ))}
    </nav>
  );
}

function subscribeToThemeClass(callback: () => void) {
  const observer = new MutationObserver(callback);
  observer.observe(document.documentElement, { attributes: true, attributeFilter: ["class"] });
  return () => observer.disconnect();
}

function ThemeToggle() {
  const dark = useSyncExternalStore(
    subscribeToThemeClass,
    () => document.documentElement.classList.contains("dark"),
    () => true,
  );
  return (
    <button
      onClick={() => {
        const next = dark ? "LIGHT" : "DARK";
        applyTheme(next);
        // Persist to the user's settings so the choice follows them across devices (best effort).
        api
          .get<Settings>("/api/users/me/settings")
          .then((s) => api.put("/api/users/me/settings", { ...s, theme: next }))
          .catch(() => undefined);
      }}
      aria-label={dark ? "Switch to light theme" : "Switch to dark theme"}
      className="rounded-md p-1.5 text-muted hover:bg-surface-2 hover:text-text"
    >
      {dark ? <Sun className="size-4" /> : <Moon className="size-4" />}
    </button>
  );
}

export function AppShell({ children }: { children: ReactNode }) {
  const { user, logout } = useAuth();
  const [mobileOpen, setMobileOpen] = useState(false);

  return (
    <div className="flex min-h-screen">
      <a href="#main" className="sr-only focus:not-sr-only focus:absolute focus:left-2 focus:top-2 focus:z-50 focus:rounded focus:bg-surface focus:px-3 focus:py-2">
        Skip to content
      </a>
      <aside className="sticky top-0 hidden h-screen w-60 shrink-0 flex-col border-r border-border bg-surface lg:flex">
        <div className="flex h-14 items-center border-b border-border px-3">
          <Logo />
        </div>
        <Sidebar />
      </aside>

      {mobileOpen && (
        <div className="fixed inset-0 z-40 lg:hidden">
          <div className="absolute inset-0 bg-black/60" onClick={() => setMobileOpen(false)} aria-hidden="true" />
          <aside className="absolute inset-y-0 left-0 flex w-64 flex-col border-r border-border bg-surface">
            <div className="flex h-14 items-center justify-between border-b border-border px-3">
              <Logo />
              <button onClick={() => setMobileOpen(false)} aria-label="Close navigation" className="p-1.5 text-muted">
                <X className="size-4" />
              </button>
            </div>
            <Sidebar onNavigate={() => setMobileOpen(false)} />
          </aside>
        </div>
      )}

      <div className="flex min-w-0 flex-1 flex-col">
        <header className="sticky top-0 z-30 flex h-14 items-center justify-between gap-3 border-b border-border bg-bg/85 px-4 backdrop-blur lg:px-8">
          <button onClick={() => setMobileOpen(true)} aria-label="Open navigation" className="rounded-md p-1.5 text-muted hover:bg-surface-2 lg:hidden">
            <Menu className="size-5" />
          </button>
          <div className="flex-1" />
          <ThemeToggle />
          {user && (
            <div className="flex items-center gap-3">
              <Link href="/profile" className="hidden text-right sm:block">
                <p className="text-xs font-medium text-text">{user.displayName}</p>
                <p className="text-[11px] text-faint">{user.email}</p>
              </Link>
              <button onClick={() => void logout()} className="flex items-center gap-1.5 rounded-md px-2 py-1.5 text-xs text-muted hover:bg-surface-2 hover:text-text">
                <LogOut className="size-3.5" />
                Log out
              </button>
            </div>
          )}
        </header>
        <main id="main" className="mx-auto w-full max-w-7xl flex-1 px-4 py-6 lg:px-8 lg:py-8">
          {children}
        </main>
      </div>
    </div>
  );
}
