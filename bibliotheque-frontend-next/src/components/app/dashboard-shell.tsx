"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import {
  BookOpenIcon,
  UsersIcon,
  CalendarClockIcon,
  ArrowLeftRightIcon,
  LayoutDashboardIcon,
  LogOutIcon,
  LibraryBigIcon,
} from "lucide-react";

import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { cn } from "@/lib/utils";
import { ThemeToggle } from "@/components/app/theme-toggle";
import { useAuth } from "@/features/auth";

const NAV_ITEMS = [
  { href: "/books", label: "Livres", icon: BookOpenIcon, roles: ["Admin", "User"] },
  { href: "/borrow", label: "Emprunts", icon: ArrowLeftRightIcon, roles: ["Admin", "User"] },
  { href: "/reservations", label: "Réservations", icon: CalendarClockIcon, roles: ["Admin", "User"] },
  { href: "/users", label: "Utilisateurs", icon: UsersIcon, roles: ["Admin"] },
] as const;

export function DashboardShell({ children }: { children: React.ReactNode }) {
  const { session, isHydrating, isAuthenticated, isAdmin, logout } = useAuth();
  const pathname = usePathname();
  const router = useRouter();

  // Pendant l'hydratation, on affiche un squelette (pas de flash de redirection).
  if (isHydrating) {
    return (
      <div className="flex min-h-svh">
        <div className="hidden w-64 border-r bg-muted/40 p-4 lg:block">
          <Skeleton className="mb-6 h-9 w-full" />
          <div className="space-y-2">
            <Skeleton className="h-8 w-full" />
            <Skeleton className="h-8 w-full" />
            <Skeleton className="h-8 w-full" />
          </div>
        </div>
        <main className="flex-1 p-6">
          <Skeleton className="mb-4 h-9 w-48" />
          <div className="space-y-3">
            <Skeleton className="h-32 w-full" />
            <Skeleton className="h-32 w-full" />
          </div>
        </main>
      </div>
    );
  }

  if (!isAuthenticated) {
    router.replace("/login");
    return null;
  }

  const userRoles = session?.roles ?? [];
  const navItems = NAV_ITEMS.filter((item) =>
    item.roles.some((role) => userRoles.includes(role)),
  );

  function handleLogout() {
    logout();
    router.replace("/login");
  }

  return (
    <div className="flex min-h-svh">
      {/* Sidebar (desktop) */}
      <aside className="hidden w-64 shrink-0 flex-col border-r bg-gradient-to-b from-muted/60 to-muted/30 lg:flex">
        <div className="flex h-16 items-center gap-2.5 border-b px-5 font-semibold">
          <span className="flex size-8 items-center justify-center rounded-lg bg-gradient-to-br from-violet-600 to-purple-600 text-white shadow-md shadow-violet-600/30">
            <LibraryBigIcon className="size-4" />
          </span>
          <span className="bg-gradient-to-r from-violet-700 to-purple-700 bg-clip-text text-transparent dark:from-violet-300 dark:to-purple-300">
            Bibliothèque
          </span>
        </div>
        <nav className="flex-1 space-y-1 p-3">
          <Link
            href="/dashboard"
            className={cn(
              "group flex items-center gap-2 rounded-md px-3 py-2 text-sm font-medium transition-colors",
              pathname === "/dashboard"
                ? "bg-primary/10 font-semibold text-primary dark:bg-violet-500/15 dark:text-violet-300"
                : "text-muted-foreground hover:bg-accent/60 hover:text-foreground",
            )}
          >
            <LayoutDashboardIcon className="size-4" /> Tableau de bord
          </Link>
          {navItems.map((item) => {
            const Icon = item.icon;
            const active = pathname.startsWith(item.href);
            return (
              <Link
                key={item.href}
                href={item.href}
                className={cn(
                  "group flex items-center gap-2 rounded-md px-3 py-2 text-sm font-medium transition-colors",
                  active
                    ? "bg-primary/10 font-semibold text-primary dark:bg-violet-500/15 dark:text-violet-300"
                    : "text-muted-foreground hover:bg-accent/60 hover:text-foreground",
                )}
              >
                <Icon className="size-4" /> {item.label}
              </Link>
            );
          })}
        </nav>
      </aside>

      {/* Contenu */}
      <div className="flex min-w-0 flex-1 flex-col">
        <header className="flex h-16 items-center justify-between gap-4 border-b px-6">
          <div className="flex items-center gap-3">
            <div className="flex size-9 items-center justify-center rounded-full bg-gradient-to-br from-violet-600 to-purple-600 text-sm font-semibold text-white shadow-md shadow-violet-600/25 ring-2 ring-white dark:ring-background">
              {session?.name?.charAt(0).toUpperCase() ?? "?"}
            </div>
            <div className="leading-tight">
              <p className="text-sm font-medium">{session?.name}</p>
              <p className="text-xs text-muted-foreground">
                {isAdmin ? "Administrateur" : "Adhérent"}
              </p>
            </div>
          </div>
          <div className="flex items-center gap-1">
            <ThemeToggle />
            <Button variant="ghost" size="icon" onClick={handleLogout} aria-label="Se déconnecter">
              <LogOutIcon />
            </Button>
          </div>
        </header>
        <main className="flex-1 p-6">{children}</main>
      </div>
    </div>
  );
}