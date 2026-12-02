"use client";

import { ExternalLink, GitBranch, Lock, Plus, Star, Trash2 } from "lucide-react";
import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { Suspense, useEffect, useState, type FormEvent } from "react";
import { Button } from "@/components/ui/button";
import { Card, CardBody, CardHeader } from "@/components/ui/card";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { Field, Input } from "@/components/ui/form";
import { PageHeader } from "@/components/ui/page-header";
import { LoadingState } from "@/components/ui/spinner";
import { EmptyState, ErrorState, InlineNotice } from "@/components/ui/states";
import { useToast } from "@/components/ui/toast";
import { api, errorMessage } from "@/lib/api";
import { relativeTime } from "@/lib/format";
import { useResource } from "@/lib/hooks";
import type { GitHubStatus, RemoteRepository, SavedRepository } from "@/lib/types";

const OAUTH_ERRORS: Record<string, string> = {
  access_denied: "GitHub authorisation was cancelled.",
  invalid_state: "The GitHub authorisation link expired or was invalid. Please try again.",
  exchange_failed: "Could not complete the GitHub connection. Please try again.",
};

function OAuthResultNotice() {
  const params = useSearchParams();
  const toast = useToast();
  useEffect(() => {
    if (params.get("connected")) toast.success("GitHub account connected");
    const error = params.get("error");
    if (error) toast.error(OAUTH_ERRORS[error] ?? "GitHub connection failed");
  }, [params, toast]);
  return null;
}

export default function GitHubPage() {
  const toast = useToast();
  const status = useResource<GitHubStatus>("/api/github/status");
  const saved = useResource<SavedRepository[]>("/api/github/repos");
  const remote = useResource<RemoteRepository[]>(status.data?.connected ? "/api/github/remote-repos" : null);
  const [fullName, setFullName] = useState("");
  const [adding, setAdding] = useState<string | null>(null);
  const [connecting, setConnecting] = useState(false);
  const [confirmDisconnect, setConfirmDisconnect] = useState(false);
  const [removing, setRemoving] = useState<SavedRepository | null>(null);
  const [busy, setBusy] = useState(false);

  async function connect(privateAccess: boolean) {
    setConnecting(true);
    try {
      const { url } = await api.post<{ url: string }>(`/api/github/oauth/authorize?privateAccess=${privateAccess}`);
      window.location.assign(url);
    } catch (err) {
      toast.error(errorMessage(err));
      setConnecting(false);
    }
  }

  async function add(name: string) {
    setAdding(name);
    try {
      const repo = await api.post<SavedRepository>("/api/github/repos", { fullName: name });
      toast.success(`Added ${repo.fullName}`);
      setFullName("");
      saved.reload();
      remote.reload();
    } catch (err) {
      toast.error(errorMessage(err));
    } finally {
      setAdding(null);
    }
  }

  function submitPublic(e: FormEvent) {
    e.preventDefault();
    const name = fullName.trim().replace(/^https?:\/\/github\.com\//, "").replace(/\.git$/, "").replace(/\/$/, "");
    if (!/^[A-Za-z0-9_.-]+\/[A-Za-z0-9_.-]+$/.test(name)) {
      toast.error("Enter a repository as owner/name");
      return;
    }
    void add(name);
  }

  async function disconnect() {
    setBusy(true);
    try {
      await api.delete("/api/github/connection");
      toast.success("GitHub disconnected and token revoked");
      setConfirmDisconnect(false);
      status.reload();
    } catch (err) {
      toast.error(errorMessage(err));
    } finally {
      setBusy(false);
    }
  }

  async function removeRepo() {
    if (!removing) return;
    setBusy(true);
    try {
      await api.delete(`/api/github/repos/${removing.id}`);
      toast.success(`Removed ${removing.fullName}`);
      setRemoving(null);
      saved.reload();
      remote.reload();
    } catch (err) {
      toast.error(errorMessage(err));
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <Suspense>
        <OAuthResultNotice />
      </Suspense>
      <PageHeader title="GitHub Repositories" description="Connect GitHub, select repositories and analyse explicitly chosen files." />

      <div className="grid gap-6 lg:grid-cols-3">
        <Card className="lg:col-span-1">
          <CardHeader title="GitHub account" />
          <CardBody className="space-y-3">
            {status.loading ? (
              <LoadingState />
            ) : status.error ? (
              <ErrorState message={status.error} onRetry={status.reload} />
            ) : status.data?.connected ? (
              <>
                <div className="flex items-center gap-3">
                  {status.data.avatarUrl && (
                    // eslint-disable-next-line @next/next/no-img-element
                    <img src={status.data.avatarUrl} alt="" className="size-10 rounded-full border border-border" />
                  )}
                  <div>
                    <p className="text-sm font-medium text-text">@{status.data.login}</p>
                    <p className="text-xs text-muted">{status.data.privateAccess ? "Public & private repositories" : "Public repositories"}</p>
                  </div>
                </div>
                {!status.data.privateAccess && (
                  <Button variant="secondary" size="sm" loading={connecting} onClick={() => connect(true)}>
                    <Lock className="size-3.5" /> Grant private repository access
                  </Button>
                )}
                <Button variant="ghost" size="sm" onClick={() => setConfirmDisconnect(true)}>
                  Disconnect
                </Button>
              </>
            ) : status.data?.oauthConfigured ? (
              <>
                <p className="text-sm text-muted">Connect to list your repositories. Access tokens are stored encrypted on the server and never sent to the browser.</p>
                <Button loading={connecting} onClick={() => connect(false)}>
                  <GitBranch className="size-4" /> Connect GitHub
                </Button>
                <Button variant="secondary" size="sm" disabled={connecting} onClick={() => connect(true)}>
                  <Lock className="size-3.5" /> Connect with private access
                </Button>
              </>
            ) : (
              <InlineNotice tone="warning">GitHub OAuth is not configured on the server (GITHUB_CLIENT_ID / GITHUB_CLIENT_SECRET). Public repositories can still be added below.</InlineNotice>
            )}
          </CardBody>
        </Card>

        <Card className="lg:col-span-2">
          <CardHeader title="Add a public repository" description="No account connection required for public repositories." />
          <CardBody>
            <form onSubmit={submitPublic} className="flex items-end gap-2">
              <div className="flex-1">
                <Field label="Repository">
                  {(p) => <Input {...p} placeholder="owner/name or https://github.com/owner/name" value={fullName} onChange={(e) => setFullName(e.target.value)} />}
                </Field>
              </div>
              <Button type="submit" loading={adding === fullName.trim()}>
                <Plus className="size-4" /> Add
              </Button>
            </form>
          </CardBody>
        </Card>
      </div>

      <Card className="mt-6">
        <CardHeader title="Selected repositories" description="Open a repository to browse its structure and analyse files." />
        {saved.loading ? (
          <LoadingState />
        ) : saved.error ? (
          <ErrorState message={saved.error} onRetry={saved.reload} />
        ) : saved.data?.length ? (
          <ul className="divide-y divide-border">
            {saved.data.map((r) => (
              <li key={r.id} className="flex flex-wrap items-center justify-between gap-3 px-5 py-3">
                <div className="min-w-0">
                  <Link href={`/github/${r.id}`} className="flex items-center gap-2 font-mono text-sm text-text hover:text-accent">
                    {r.isPrivate && <Lock className="size-3.5 text-faint" aria-label="Private" />}
                    {r.fullName}
                  </Link>
                  {r.description && <p className="mt-0.5 truncate text-xs text-muted">{r.description}</p>}
                  <p className="mt-1 flex items-center gap-3 text-[11px] text-faint">
                    {r.language && <span>{r.language}</span>}
                    <span className="flex items-center gap-1">
                      <Star className="size-3" /> {r.stars}
                    </span>
                    <span>{r.analysisCount} analyses</span>
                    {r.lastAnalyzedAt && <span>Last analysed {relativeTime(r.lastAnalyzedAt)}</span>}
                  </p>
                </div>
                <div className="flex items-center gap-1">
                  <Link href={`/github/${r.id}`} className="rounded-md bg-accent px-3 py-1.5 text-xs font-medium text-accent-text hover:bg-accent-hover">
                    Browse & analyse
                  </Link>
                  <a href={r.htmlUrl} target="_blank" rel="noopener noreferrer" aria-label={`Open ${r.fullName} on GitHub`} className="rounded p-1.5 text-faint hover:text-text">
                    <ExternalLink className="size-4" />
                  </a>
                  <button onClick={() => setRemoving(r)} aria-label={`Remove ${r.fullName}`} className="rounded p-1.5 text-faint hover:text-danger">
                    <Trash2 className="size-4" />
                  </button>
                </div>
              </li>
            ))}
          </ul>
        ) : (
          <EmptyState title="No repositories selected" description="Add a public repository above or connect GitHub to pick from your own." />
        )}
      </Card>

      {status.data?.connected && (
        <Card className="mt-6">
          <CardHeader title="Your GitHub repositories" description="Recently updated repositories you can access." />
          {remote.loading ? (
            <LoadingState />
          ) : remote.error ? (
            <ErrorState message={remote.error} onRetry={remote.reload} />
          ) : remote.data?.length ? (
            <ul className="divide-y divide-border">
              {remote.data.map((r) => (
                <li key={r.githubId} className="flex items-center justify-between gap-3 px-5 py-2.5">
                  <div className="min-w-0">
                    <p className="flex items-center gap-2 font-mono text-sm text-text">
                      {r.isPrivate && <Lock className="size-3.5 text-faint" aria-label="Private" />}
                      {r.fullName}
                    </p>
                    <p className="truncate text-xs text-muted">{r.description ?? r.language ?? ""}</p>
                  </div>
                  <Button size="sm" variant="secondary" disabled={r.saved} loading={adding === r.fullName} onClick={() => add(r.fullName)}>
                    {r.saved ? "Selected" : "Select"}
                  </Button>
                </li>
              ))}
            </ul>
          ) : (
            <EmptyState title="No repositories found" />
          )}
        </Card>
      )}

      <ConfirmDialog
        open={confirmDisconnect}
        title="Disconnect GitHub?"
        description="The stored access token will be deleted and revoked at GitHub. Selected repositories and past analyses are kept."
        confirmLabel="Disconnect"
        loading={busy}
        onConfirm={disconnect}
        onCancel={() => setConfirmDisconnect(false)}
      />
      <ConfirmDialog
        open={removing !== null}
        title="Remove repository?"
        description={`${removing?.fullName ?? ""} will be removed from your list. Past analyses are kept in your history.`}
        confirmLabel="Remove"
        loading={busy}
        onConfirm={removeRepo}
        onCancel={() => setRemoving(null)}
      />
    </>
  );
}
