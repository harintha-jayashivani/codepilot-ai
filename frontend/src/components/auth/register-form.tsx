"use client";

import { useRouter } from "next/navigation";
import { useState, type FormEvent } from "react";
import { Button } from "@/components/ui/button";
import { Field, Input } from "@/components/ui/form";
import { ApiError, api, errorMessage } from "@/lib/api";
import { hasErrors, validateRegister, type Errors } from "@/lib/validation";

type FieldName = "email" | "password" | "confirmPassword" | "displayName";

export function RegisterForm() {
  const router = useRouter();
  const [values, setValues] = useState({ displayName: "", email: "", password: "", confirmPassword: "" });
  const [errors, setErrors] = useState<Errors<FieldName>>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const set = (key: FieldName) => (e: React.ChangeEvent<HTMLInputElement>) => setValues((v) => ({ ...v, [key]: e.target.value }));

  async function onSubmit(e: FormEvent) {
    e.preventDefault();
    const validation = validateRegister(values);
    setErrors(validation);
    setFormError(null);
    if (hasErrors(validation)) return;
    setSubmitting(true);
    try {
      await api.post("/api/auth/register", {
        email: values.email.trim(),
        password: values.password,
        displayName: values.displayName.trim(),
      });
      router.replace("/dashboard");
      router.refresh();
    } catch (err) {
      if (err instanceof ApiError && Object.keys(err.fieldErrors).length) {
        setErrors(err.fieldErrors as Errors<FieldName>);
      }
      setFormError(errorMessage(err));
      setSubmitting(false);
    }
  }

  return (
    <form onSubmit={onSubmit} noValidate className="space-y-4">
      {formError && (
        <p role="alert" className="rounded-md border border-danger/30 bg-danger/10 px-3 py-2 text-sm text-danger">
          {formError}
        </p>
      )}
      <Field label="Name" error={errors.displayName}>
        {(p) => <Input {...p} autoComplete="name" value={values.displayName} onChange={set("displayName")} />}
      </Field>
      <Field label="Email" error={errors.email}>
        {(p) => <Input {...p} type="email" autoComplete="email" value={values.email} onChange={set("email")} />}
      </Field>
      <Field label="Password" error={errors.password} hint="At least 10 characters with letters and numbers">
        {(p) => <Input {...p} type="password" autoComplete="new-password" value={values.password} onChange={set("password")} />}
      </Field>
      <Field label="Confirm password" error={errors.confirmPassword}>
        {(p) => <Input {...p} type="password" autoComplete="new-password" value={values.confirmPassword} onChange={set("confirmPassword")} />}
      </Field>
      <Button type="submit" className="w-full" loading={submitting}>
        Create account
      </Button>
    </form>
  );
}
