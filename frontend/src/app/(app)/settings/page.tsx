"use client";

import { useState, type FormEvent } from "react";
import { Button } from "@/components/ui/button";
import { Card, CardBody, CardHeader } from "@/components/ui/card";
import { Field, Select } from "@/components/ui/form";
import { PageHeader } from "@/components/ui/page-header";
import { LoadingState } from "@/components/ui/spinner";
import { ErrorState } from "@/components/ui/states";
import { useToast } from "@/components/ui/toast";
import { api, errorMessage } from "@/lib/api";
import { LANGUAGES } from "@/lib/format";
import { useCapabilities, useResource } from "@/lib/hooks";
import { applyTheme } from "@/lib/theme";
import type { Settings } from "@/lib/types";

export default function SettingsPage() {
  const caps = useCapabilities();
  const { data, error, loading, reload } = useResource<Settings>("/api/users/me/settings");

  return (
    <>
      <PageHeader title="Settings" description="Preferences for the editor, analyses and privacy." />
      {loading ? (
        <LoadingState />
      ) : error || !data ? (
        <ErrorState message={error ?? "Could not load settings"} onRetry={reload} />
      ) : (
        <div className="grid gap-6 lg:grid-cols-3">
          <SettingsForm initial={data} />
          <CapabilitiesCard caps={caps} />
        </div>
      )}
    </>
  );
}

function SettingsForm({ initial }: { initial: Settings }) {
  const toast = useToast();
  const [form, setForm] = useState<Settings>(initial);
  const [saving, setSaving] = useState(false);

  async function save(e: FormEvent) {
    e.preventDefault();
    setSaving(true);
    try {
      const saved = await api.put<Settings>("/api/users/me/settings", form);
      setForm(saved);
      applyTheme(saved.theme);
      toast.success("Settings saved");
    } catch (err) {
      toast.error(errorMessage(err));
    } finally {
      setSaving(false);
    }
  }

  return (
          <form onSubmit={save} className="lg:col-span-2">
            <Card>
              <CardHeader title="Preferences" />
              <CardBody className="space-y-5">
                <Field label="Theme">
                  {(p) => (
                    <Select {...p} value={form.theme} onChange={(e) => setForm({ ...form, theme: e.target.value as Settings["theme"] })}>
                      <option value="DARK">Dark</option>
                      <option value="LIGHT">Light</option>
                      <option value="SYSTEM">Match system</option>
                    </Select>
                  )}
                </Field>
                <Field label="Default language">
                  {(p) => (
                    <Select {...p} value={form.defaultLanguage} onChange={(e) => setForm({ ...form, defaultLanguage: e.target.value as Settings["defaultLanguage"] })}>
                      {LANGUAGES.map((l) => (
                        <option key={l.value} value={l.value}>
                          {l.label}
                        </option>
                      ))}
                    </Select>
                  )}
                </Field>
                <Field label="JavaScript / TypeScript test framework">
                  {(p) => (
                    <Select {...p} value={form.testFrameworkJs} onChange={(e) => setForm({ ...form, testFrameworkJs: e.target.value as Settings["testFrameworkJs"] })}>
                      <option value="VITEST">Vitest</option>
                      <option value="JEST">Jest</option>
                    </Select>
                  )}
                </Field>
                <label className="flex items-start gap-3 rounded-md border border-border p-3">
                  <input
                    type="checkbox"
                    className="mt-0.5 accent-[var(--accent)]"
                    checked={form.storeSourceCode}
                    onChange={(e) => setForm({ ...form, storeSourceCode: e.target.checked })}
                  />
                  <span>
                    <span className="block text-sm font-medium text-text">Store submitted source code</span>
                    <span className="block text-xs text-muted">
                      Needed for follow-up questions and viewing code in history. Likely secrets are always redacted. When off, only results are kept.
                      Repository file contents are never stored.
                    </span>
                  </span>
                </label>
                <div className="flex justify-end">
                  <Button type="submit" loading={saving}>
                    Save settings
                  </Button>
                </div>
              </CardBody>
            </Card>
          </form>
  );
}

function CapabilitiesCard({ caps }: { caps: ReturnType<typeof useCapabilities> }) {
  return (
          <Card>
            <CardHeader title="Server capabilities" />
            <CardBody className="space-y-2 text-sm">
              {caps ? (
                <>
                  <p className="flex justify-between">
                    <span className="text-muted">AI provider</span>
                    <span className={caps.aiAvailable ? "text-success" : "text-medium"}>{caps.aiAvailable ? `${caps.aiProvider} · ${caps.aiModel}` : "Not configured"}</span>
                  </p>
                  <p className="flex justify-between">
                    <span className="text-muted">GitHub OAuth</span>
                    <span className={caps.githubOAuthConfigured ? "text-success" : "text-medium"}>{caps.githubOAuthConfigured ? "Configured" : "Not configured"}</span>
                  </p>
                  <div>
                    <p className="text-muted">Static analysers</p>
                    <p className="mt-1 font-mono text-xs text-text">{caps.staticTools.join(", ")}</p>
                  </div>
                  <p className="flex justify-between">
                    <span className="text-muted">Max code size</span>
                    <span className="text-text">{caps.maxSourceChars.toLocaleString()} chars</span>
                  </p>
                </>
              ) : (
                <LoadingState />
              )}
            </CardBody>
          </Card>
  );
}
