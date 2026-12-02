"use client";

import { useRouter, useSearchParams } from "next/navigation";
import { useState, type FormEvent } from "react";
import { Button } from "@/components/ui/button";
import { Field, Input } from "@/components/ui/form";
import { InlineNotice } from "@/components/ui/states";
import { api, errorMessage } from "@/lib/api";
import { hasErrors, validateLogin, type Errors } from "@/lib/validation";

function safeNext(next: string | null): string {
  // Only allow same-origin relative paths to prevent open redirects.
  return next && next.startsWith("/") && !next.startsWith("//") ? next : "/dashboard";
}

export function LoginForm() {
  const router = useRouter();
  const params = useSearchParams();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [errors, setErrors] = useState<Errors<"email" | "password">>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  async function onSubmit(e: FormEvent) {
    e.preventDefault();
    const validation = validateLogin({ email, password });
    setErrors(validation);
    setFormError(null);
    if (hasErrors(validation)) return;
    setSubmitting(true);
    try {
      await api.post("/api/auth/login", { email: email.trim(), password });
      router.replace(safeNext(params.get("next")));
      router.refresh();
    } catch (err) {
      setFormError(errorMessage(err));
      setSubmitting(false);
    }
  }

  return (
    <form onSubmit={onSubmit} noValidate className="space-y-4">
      {params.get("expired") && <InlineNotice tone="warning">Your session expired. Please log in again.</InlineNotice>}
      {formError && (
        <p role="alert" className="rounded-md border border-danger/30 bg-danger/10 px-3 py-2 text-sm text-danger">
          {formError}
        </p>
      )}
      <Field label="Email" error={errors.email}>
        {(p) => <Input {...p} type="email" autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} />}
      </Field>
      <Field label="Password" error={errors.password}>
        {(p) => <Input {...p} type="password" autoComplete="current-password" value={password} onChange={(e) => setPassword(e.target.value)} />}
      </Field>
      <Button type="submit" className="w-full" loading={submitting}>
        Log in
      </Button>
    </form>
  );
}
