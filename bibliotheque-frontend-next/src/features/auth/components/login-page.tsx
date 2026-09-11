"use client";

import { Suspense, useEffect, useState, type FormEvent } from "react";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";

import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { LibraryBigIcon } from "lucide-react";
import { useAuth } from "@/features/auth/hooks";

function LoginForm() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const { login, isLoggingIn, loginError, clearLoginError } = useAuth();

  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [fieldError, setFieldError] = useState<string | null>(null);

  const sessionExpired = searchParams.get("expired") === "1";

  // La redirection post-login dépend du rôle (tableau de bord admin vs espace adhérent).
  useEffect(() => {
    const role = searchParams.get("role");
    if (role === "admin") router.replace("/books");
  }, [router, searchParams]);

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setFieldError(null);
    clearLoginError();
    if (!username.trim() || !password) {
      setFieldError("Veuillez renseigner votre identifiant et votre mot de passe.");
      return;
    }
    try {
      const session = await login({ username: username.trim(), password });
      router.replace(session.roles.includes("Admin") ? "/books" : "/borrow");
    } catch {
      // L'erreur est déjà exposée par le store (loginError) avec un message clair.
    }
  }

  return (
    <main className="relative flex min-h-svh items-center justify-center overflow-hidden bg-gradient-to-br from-violet-50 via-white to-purple-100 px-4 dark:from-violet-950 dark:via-slate-950 dark:to-purple-950">
      {/* Halos décoratifs */}
      <div
        aria-hidden
        className="pointer-events-none absolute -top-40 -left-40 size-96 rounded-full bg-violet-300/40 blur-3xl dark:bg-violet-600/20"
      />
      <div
        aria-hidden
        className="pointer-events-none absolute -right-40 -bottom-48 size-[28rem] rounded-full bg-purple-300/40 blur-3xl dark:bg-purple-600/20"
      />
      <div
        aria-hidden
        className="pointer-events-none absolute top-1/3 left-1/2 size-72 -translate-x-1/2 rounded-full bg-fuchsia-200/30 blur-3xl dark:bg-fuchsia-500/10"
      />

      <div className="relative w-full max-w-md">
        {sessionExpired && (
          <p className="mb-4 rounded-lg border border-amber-300 bg-amber-50 px-4 py-3 text-sm text-amber-800 dark:border-amber-700 dark:bg-amber-950/40 dark:text-amber-200">
            Votre session a expiré. Veuillez vous reconnecter.
          </p>
        )}

        <Card className="border-border/60 shadow-2xl shadow-violet-950/10 backdrop-blur-sm dark:shadow-black/40">
          <CardHeader className="space-y-1 text-center">
            <div className="mx-auto mb-2 flex size-12 items-center justify-center rounded-2xl bg-gradient-to-br from-violet-600 to-purple-600 text-white shadow-lg shadow-violet-600/30 ring-1 ring-white/20">
              <LibraryBigIcon className="size-6" />
            </div>
            <CardTitle className="text-2xl">
              <span className="bg-gradient-to-r from-violet-700 to-purple-700 bg-clip-text text-transparent dark:from-violet-300 dark:to-purple-300">
                Bibliothèque
              </span>
            </CardTitle>
            <CardDescription>
              Connectez-vous pour gérer livres, emprunts et réservations.
            </CardDescription>
          </CardHeader>
          <CardContent>
            <form onSubmit={handleSubmit} className="space-y-4">
              <div className="space-y-1.5">
                <Label htmlFor="username">Identifiant</Label>
                <Input
                  id="username"
                  type="text"
                  autoComplete="username"
                  value={username}
                  onChange={(e) => setUsername(e.target.value)}
                  placeholder="admin"
                  disabled={isLoggingIn}
                />
              </div>

              <div className="space-y-1.5">
                <Label htmlFor="password">Mot de passe</Label>
                <Input
                  id="password"
                  type="password"
                  autoComplete="current-password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="••••••••"
                  disabled={isLoggingIn}
                />
              </div>

              {(fieldError || loginError) && (
                <p
                  role="alert"
                  className="rounded-md border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700 dark:border-red-900 dark:bg-red-950/50 dark:text-red-300"
                >
                  {fieldError ?? loginError}
                </p>
              )}

              <Button
                type="submit"
                className="w-full bg-gradient-to-r from-violet-600 to-purple-600 shadow-md shadow-violet-600/25 hover:from-violet-500 hover:to-purple-500"
                disabled={isLoggingIn}
              >
                {isLoggingIn ? "Connexion…" : "Se connecter"}
              </Button>
            </form>

            <p className="mt-4 text-center text-xs text-muted-foreground">
              <Link href="/" className="underline hover:text-foreground">
                Retour à l&apos;accueil
              </Link>
            </p>
          </CardContent>
        </Card>
      </div>
    </main>
  );
}

export function LoginPage() {
  return (
    <Suspense>
      <LoginForm />
    </Suspense>
  );
}
