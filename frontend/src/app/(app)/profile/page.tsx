"use client";

import { useRouter } from "next/navigation";
import { useState, type FormEvent } from "react";
import { Button } from "@/components/ui/button";
import { Card, CardBody, CardHeader } from "@/components/ui/card";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { Field, Input } from "@/components/ui/form";
import { PageHeader } from "@/components/ui/page-header";
import { LoadingState } from "@/components/ui/spinner";
import { useToast } from "@/components/ui/toast";
import { ApiError, api, errorMessage } from "@/lib/api";
import { useAuth } from "@/lib/auth";
import { formatDate } from "@/lib/format";
import type { User } from "@/lib/types";
import { validatePassword } from "@/lib/validation";

export default function ProfilePage() {
  const { user, setUser } = useAuth();
  if (!user) return <LoadingState />;
  return <ProfileContent user={user} setUser={setUser} />;
}

function ProfileContent({ user, setUser }: { user: User; setUser: (u: User) => void }) {
  const router = useRouter();
  const toast = useToast();
  const [name, setName] = useState(user.displayName);
  const [savingName, setSavingName] = useState(false);
  const [passwords, setPasswords] = useState({ current: "", next: "", confirm: "" });
  const [passwordErrors, setPasswordErrors] = useState<{ next?: string; confirm?: string; current?: string }>({});
  const [savingPassword, setSavingPassword] = useState(false);
  const [deletePassword, setDeletePassword] = useState("");
  const [confirmDelete, setConfirmDelete] = useState(false);
  const [deleting, setDeleting] = useState(false);

  async function saveName(e: FormEvent) {
    e.preventDefault();
    if (name.trim().length < 2) {
      toast.error("Name must be at least 2 characters");
      return;
    }
    setSavingName(true);
    try {
      setUser(await api.put<User>("/api/users/me", { displayName: name.trim() }));
      toast.success("Profile updated");
    } catch (err) {
      toast.error(errorMessage(err));
    } finally {
      setSavingName(false);
    }
  }

  async function changePassword(e: FormEvent) {
    e.preventDefault();
    const errors = {
      current: passwords.current ? undefined : "Enter your current password",
      next: validatePassword(passwords.next),
      confirm: passwords.confirm === passwords.next ? undefined : "Passwords do not match",
    };
    setPasswordErrors(errors);
    if (Object.values(errors).some(Boolean)) return;
    setSavingPassword(true);
    try {
      await api.put("/api/users/me/password", { currentPassword: passwords.current, newPassword: passwords.next });
      setPasswords({ current: "", next: "", confirm: "" });
      toast.success("Password changed");
    } catch (err) {
      if (err instanceof ApiError && err.status === 401) setPasswordErrors({ current: "Current password is incorrect" });
      else toast.error(errorMessage(err));
    } finally {
      setSavingPassword(false);
    }
  }

  async function deleteAccount() {
    setDeleting(true);
    try {
      await api.delete("/api/users/me", { password: deletePassword });
      router.replace("/");
    } catch (err) {
      toast.error(err instanceof ApiError && err.status === 401 ? "Password is incorrect" : errorMessage(err));
      setDeleting(false);
      setConfirmDelete(false);
    }
  }

  return (
    <>
      <PageHeader title="Profile" description={`Member since ${formatDate(user.createdAt)}`} />
      <div className="grid max-w-3xl gap-6">
        <Card>
          <CardHeader title="Profile" />
          <CardBody>
            <form onSubmit={saveName} className="space-y-4">
              <Field label="Email">{(p) => <Input {...p} value={user.email} disabled />}</Field>
              <Field label="Display name">{(p) => <Input {...p} value={name} maxLength={100} onChange={(e) => setName(e.target.value)} />}</Field>
              <div className="flex justify-end">
                <Button type="submit" loading={savingName}>
                  Save
                </Button>
              </div>
            </form>
          </CardBody>
        </Card>

        <Card>
          <CardHeader title="Change password" />
          <CardBody>
            <form onSubmit={changePassword} noValidate className="space-y-4">
              <Field label="Current password" error={passwordErrors.current}>
                {(p) => <Input {...p} type="password" autoComplete="current-password" value={passwords.current} onChange={(e) => setPasswords({ ...passwords, current: e.target.value })} />}
              </Field>
              <Field label="New password" error={passwordErrors.next} hint="At least 10 characters with letters and numbers">
                {(p) => <Input {...p} type="password" autoComplete="new-password" value={passwords.next} onChange={(e) => setPasswords({ ...passwords, next: e.target.value })} />}
              </Field>
              <Field label="Confirm new password" error={passwordErrors.confirm}>
                {(p) => <Input {...p} type="password" autoComplete="new-password" value={passwords.confirm} onChange={(e) => setPasswords({ ...passwords, confirm: e.target.value })} />}
              </Field>
              <div className="flex justify-end">
                <Button type="submit" loading={savingPassword}>
                  Change password
                </Button>
              </div>
            </form>
          </CardBody>
        </Card>

        <Card className="border-danger/40">
          <CardHeader title="Delete account" description="Permanently deletes your account, analyses, connected accounts and repositories." />
          <CardBody>
            <form
              onSubmit={(e) => {
                e.preventDefault();
                if (deletePassword) setConfirmDelete(true);
              }}
              className="flex items-end gap-2"
            >
              <div className="flex-1">
                <Field label="Confirm with your password">
                  {(p) => <Input {...p} type="password" autoComplete="current-password" value={deletePassword} onChange={(e) => setDeletePassword(e.target.value)} />}
                </Field>
              </div>
              <Button type="submit" variant="danger" disabled={!deletePassword}>
                Delete account
              </Button>
            </form>
          </CardBody>
        </Card>
      </div>
      <ConfirmDialog
        open={confirmDelete}
        title="Delete your account?"
        description="This cannot be undone. All of your data will be permanently deleted."
        confirmLabel="Delete account"
        loading={deleting}
        onConfirm={deleteAccount}
        onCancel={() => setConfirmDelete(false)}
      />
    </>
  );
}
