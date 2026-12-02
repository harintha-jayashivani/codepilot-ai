import { Suspense } from "react";
import { AppShell } from "@/components/layout/app-shell";
import { LoadingState } from "@/components/ui/spinner";
import { AuthProvider } from "@/lib/auth";

/**
 * The authenticated area is rendered on the client (all data comes from the per-user API), so it
 * streams behind a single Suspense boundary instead of being prerendered.
 */
export default function AppLayout({ children }: { children: React.ReactNode }) {
  return (
    <Suspense fallback={<LoadingState />}>
      <AuthProvider>
        <AppShell>{children}</AppShell>
      </AuthProvider>
    </Suspense>
  );
}
