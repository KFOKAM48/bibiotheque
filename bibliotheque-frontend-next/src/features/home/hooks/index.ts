"use client";

import { useRouter } from "next/navigation";
import { useAuth } from "@/features/auth";

/** Redirige automatiquement vers l'espace selon le rôle après connexion. */
export function useRoleHome() {
  const { isAuthenticated, isHydrating, isAdmin, session } = useAuth();
  const router = useRouter();

  function goHome() {
    if (!isHydrating && isAuthenticated) {
      router.replace(isAdmin ? "/books" : "/borrow");
    } else {
      router.replace("/login");
    }
  }

  return { isAuthenticated, isHydrating, isAdmin, session, goHome };
}