"use client";

import Link from "next/link";
import { LibraryBigIcon, BookOpenIcon, CalendarClockIcon, ArrowLeftRightIcon } from "lucide-react";
import { useTheme } from "next-themes";

import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { useAuth } from "@/features/auth";
import { useRoleHome } from "@/features/home/hooks";

export function HomePage() {
  const { isAuthenticated, isHydrating } = useAuth();
  const { goHome } = useRoleHome();
  const { resolvedTheme, setTheme } = useTheme();

  return (
    <main className="relative flex min-h-svh flex-col overflow-hidden bg-gradient-to-b from-white via-violet-50/60 to-purple-100/50 dark:from-slate-950 dark:via-violet-950/40 dark:to-purple-950/50">
      {/* Halos décoratifs */}
      <div
        aria-hidden
        className="pointer-events-none absolute -top-48 left-1/2 size-[36rem] -translate-x-1/2 rounded-full bg-violet-300/30 blur-3xl dark:bg-violet-600/15"
      />
      <div
        aria-hidden
        className="pointer-events-none absolute -bottom-56 -right-40 size-[30rem] rounded-full bg-purple-300/30 blur-3xl dark:bg-purple-600/15"
      />

      {/* Barre supérieure */}
      <header className="relative mx-auto flex w-full max-w-6xl items-center justify-between px-6 py-5">
        <div className="flex items-center gap-2.5 text-lg font-semibold">
          <span className="flex size-9 items-center justify-center rounded-xl bg-gradient-to-br from-violet-600 to-purple-600 text-white shadow-md shadow-violet-600/30">
            <LibraryBigIcon className="size-5" />
          </span>
          <span className="bg-gradient-to-r from-violet-700 to-purple-700 bg-clip-text text-transparent dark:from-violet-300 dark:to-purple-300">
            Bibliothèque
          </span>
        </div>
        <div className="flex items-center gap-2">
          <Button
            variant="ghost"
            size="sm"
            onClick={() => setTheme(resolvedTheme === "dark" ? "light" : "dark")}
          >
            {resolvedTheme === "dark" ? "☀️ Clair" : "🌙 Sombre"}
          </Button>
          {!isHydrating && isAuthenticated ? (
            <Button size="sm" onClick={goHome}>
              Ouvrir l&apos;espace
            </Button>
          ) : (
            <Link href="/login">
              <Button size="sm">Se connecter</Button>
            </Link>
          )}
        </div>
      </header>

      {/* Hero */}
      <section className="relative mx-auto flex w-full max-w-6xl flex-1 flex-col items-center justify-center px-6 py-16 text-center">
        <h1 className="max-w-3xl text-4xl font-bold tracking-tight sm:text-5xl">
          <span className="bg-gradient-to-r from-violet-700 via-purple-600 to-fuchsia-600 bg-clip-text text-transparent dark:from-violet-300 dark:via-purple-300 dark:to-fuchsia-300">
            Gérez votre bibliothèque en toute simplicité
          </span>
        </h1>
        <p className="mt-4 max-w-2xl text-lg text-muted-foreground">
          Livres, emprunts, retours et réservations : tout votre fonds documentaire
          au même endroit, avec un suivi en temps réel.
        </p>
        <div className="mt-8 flex flex-wrap items-center justify-center gap-3">
          {!isHydrating && isAuthenticated ? (
            <Button size="lg" onClick={goHome}>
              Accéder à mon espace
            </Button>
          ) : (
            <>
              <Link href="/login">
                <Button size="lg">Se connecter</Button>
              </Link>
              <Link href="/books">
                <Button size="lg" variant="outline">
                  Parcourir le catalogue
                </Button>
              </Link>
            </>
          )}
        </div>
      </section>

      {/* Fonctionnalités */}
      <section className="relative mx-auto grid w-full max-w-6xl gap-6 px-6 pb-16 sm:grid-cols-3">
        <Card className="transition-shadow hover:shadow-lg hover:shadow-violet-500/10">
          <CardHeader>
            <CardTitle className="flex items-center gap-2">
              <span className="flex size-9 items-center justify-center rounded-xl bg-violet-100 text-violet-600 dark:bg-violet-500/15 dark:text-violet-300">
                <BookOpenIcon className="size-5" />
              </span>
              Catalogue
            </CardTitle>
            <CardDescription>
              Recherchez et consultez les livres disponibles, avec les stocks en direct.
            </CardDescription>
          </CardHeader>
        </Card>
        <Card className="transition-shadow hover:shadow-lg hover:shadow-violet-500/10">
          <CardHeader>
            <CardTitle className="flex items-center gap-2">
              <span className="flex size-9 items-center justify-center rounded-xl bg-violet-100 text-violet-600 dark:bg-violet-500/15 dark:text-violet-300">
                <ArrowLeftRightIcon className="size-5" />
              </span>
              Emprunts & retours
            </CardTitle>
            <CardDescription>
              Empruntez un livre et rendez-le simplement, avec un historique complet.
            </CardDescription>
          </CardHeader>
        </Card>
        <Card className="transition-shadow hover:shadow-lg hover:shadow-violet-500/10">
          <CardHeader>
            <CardTitle className="flex items-center gap-2">
              <span className="flex size-9 items-center justify-center rounded-xl bg-violet-100 text-violet-600 dark:bg-violet-500/15 dark:text-violet-300">
                <CalendarClockIcon className="size-5" />
              </span>
              Réservations
            </CardTitle>
            <CardDescription>
              Réservez un livre indisponible et soyez notifié dès son retour.
            </CardDescription>
          </CardHeader>
        </Card>
      </section>

      <footer className="border-t py-6 text-center text-sm text-muted-foreground">
        <CardContent className="text-xs">
          Bibliothèque numérique · démonstration Next.js 15
        </CardContent>
      </footer>
    </main>
  );
}