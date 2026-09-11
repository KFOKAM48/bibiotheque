"use client";

import Link from "next/link";
import {
  BookOpenIcon,
  ArrowLeftRightIcon,
  CalendarClockIcon,
  UsersIcon,
  ArrowRightIcon,
} from "lucide-react";

import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";
import { useAuth } from "@/features/auth";
import { useBooks } from "@/features/books/hooks";
import { useBorrows } from "@/features/borrow/hooks";
import { useUsers } from "@/features/users/hooks";
import { useReservations } from "@/features/reservations/hooks";

export function DashboardPage() {
  const { session, isAdmin, isHydrating } = useAuth();
  const books = useBooks();
  const borrows = useBorrows();
  const users = useUsers();
  const reservations = useReservations();

  const isLoading = isHydrating || books.isLoading || borrows.isLoading;

  if (isLoading) {
    return (
      <div className="space-y-6">
        <Skeleton className="h-9 w-72" />
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {Array.from({ length: 4 }).map((_, i) => (
            <Skeleton key={i} className="h-32 w-full" />
          ))}
        </div>
      </div>
    );
  }

  const stats = [
    {
      label: "Livres au catalogue",
      value: books.data?.length ?? 0,
      icon: BookOpenIcon,
      href: "/books",
      hint: "Parcourir le catalogue",
    },
    {
      label: "Emprunts enregistrés",
      value: borrows.data?.length ?? 0,
      icon: ArrowLeftRightIcon,
      href: "/borrow",
      hint: "Gérer les emprunts",
    },
    {
      label: "Réservations",
      value: reservations.data?.length ?? 0,
      icon: CalendarClockIcon,
      href: "/reservations",
      hint: "Voir les réservations",
    },
    ...(isAdmin
      ? [
          {
            label: "Utilisateurs",
            value: users.data?.length ?? 0,
            icon: UsersIcon,
            href: "/users",
            hint: "Gérer les comptes",
          },
        ]
      : []),
  ];

  return (
    <div className="space-y-8">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">
          Bonjour, {session?.name?.split(" ")[0]} 👋
        </h1>
        <p className="text-sm text-muted-foreground">
          Voici un aperçu de votre bibliothèque.
        </p>
      </div>

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        {stats.map((stat) => {
          const Icon = stat.icon;
          return (
            <Link key={stat.label} href={stat.href} className="group">
              <Card className="h-full transition-all duration-200 hover:-translate-y-0.5 hover:border-primary/30 hover:shadow-lg hover:shadow-violet-500/10">
                <CardHeader className="pb-2">
                  <CardTitle className="flex items-center gap-2 text-sm font-medium text-muted-foreground">
                    <span className="flex size-8 items-center justify-center rounded-lg bg-primary/10 text-primary transition-colors group-hover:bg-primary group-hover:text-primary-foreground dark:bg-violet-500/15 dark:text-violet-300 dark:group-hover:bg-violet-500 dark:group-hover:text-violet-950">
                      <Icon className="size-4" />
                    </span>
                    {stat.label}
                  </CardTitle>
                </CardHeader>
                <CardContent>
                  <p className="text-3xl font-bold tracking-tight">{stat.value}</p>
                  <CardDescription className="mt-1 flex items-center gap-1 text-xs">
                    {stat.hint}{" "}
                    <ArrowRightIcon className="size-3 transition-transform group-hover:translate-x-0.5" />
                  </CardDescription>
                </CardContent>
              </Card>
            </Link>
          );
        })}
      </div>
    </div>
  );
}