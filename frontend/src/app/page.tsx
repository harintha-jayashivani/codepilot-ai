import { Bug, FileCode2, FlaskConical, GitBranch, MessageSquareCode, ShieldCheck } from "lucide-react";
import Link from "next/link";

const FEATURES = [
  { icon: FileCode2, title: "AI code review", text: "Readability, maintainability, performance and duplication findings with concrete fixes." },
  { icon: Bug, title: "Bug detection", text: "Deterministic static analysis combined with AI interpretation — clearly labelled." },
  { icon: MessageSquareCode, title: "Code explanation", text: "Line-by-line, function and algorithm explanations with follow-up questions." },
  { icon: FlaskConical, title: "Test generation", text: "JUnit 5, pytest, Jest and Vitest suites covering edge cases and failures." },
  { icon: GitBranch, title: "GitHub analysis", text: "Connect GitHub, pick files, and get a repository-level summary." },
  { icon: ShieldCheck, title: "Secure by design", text: "Code is never executed; secrets are redacted; tokens never reach the browser." },
];

export default function LandingPage() {
  return (
    <div className="min-h-screen">
      <header className="mx-auto flex max-w-6xl items-center justify-between px-6 py-5">
        <span className="flex items-center gap-2 text-sm font-semibold text-text">
          <span className="flex size-6 items-center justify-center rounded-md bg-accent font-mono text-[11px] font-bold text-accent-text">{"</>"}</span>
          CodePilot AI
        </span>
        <nav className="flex items-center gap-2 text-sm">
          <Link href="/login" className="rounded-md px-3 py-1.5 text-muted hover:text-text">
            Log in
          </Link>
          <Link href="/register" className="rounded-md bg-accent px-3 py-1.5 font-medium text-accent-text hover:bg-accent-hover">
            Get started
          </Link>
        </nav>
      </header>
      <main className="mx-auto max-w-6xl px-6 pb-24 pt-16">
        <p className="font-mono text-xs uppercase tracking-widest text-accent">AI-powered developer productivity</p>
        <h1 className="mt-4 max-w-3xl text-4xl font-semibold tracking-tight text-text sm:text-5xl">
          Ship better code with a second pair of eyes that never gets tired.
        </h1>
        <p className="mt-5 max-w-2xl text-base text-muted">
          CodePilot AI combines deterministic static analysis with large language models to review code, surface bugs,
          explain unfamiliar logic, generate unit tests and analyse GitHub repositories.
        </p>
        <div className="mt-8 flex gap-3">
          <Link href="/register" className="rounded-md bg-accent px-4 py-2 text-sm font-medium text-accent-text hover:bg-accent-hover">
            Create a free account
          </Link>
          <Link href="/login" className="rounded-md border border-border bg-surface px-4 py-2 text-sm text-text hover:bg-surface-2">
            I already have an account
          </Link>
        </div>
        <div className="mt-20 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {FEATURES.map(({ icon: Icon, title, text }) => (
            <div key={title} className="rounded-lg border border-border bg-surface p-5">
              <Icon className="size-5 text-accent" />
              <h2 className="mt-3 text-sm font-semibold text-text">{title}</h2>
              <p className="mt-1.5 text-sm text-muted">{text}</p>
            </div>
          ))}
        </div>
      </main>
    </div>
  );
}
