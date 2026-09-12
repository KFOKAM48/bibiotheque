"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";

import { borrowApi } from "@/features/borrow/api";
import { isApiError } from "@/core/http";
import { BOOKS_QUERY_KEY } from "@/features/books/hooks";

export const BORROW_QUERY_KEY = ["borrow"];

function errorMessage(error: unknown): string {
  return isApiError(error) ? error.message : "Une erreur inattendue est survenue.";
}

/** Tous les emprunts (admin). */
export function useBorrows() {
  return useQuery({
    queryKey: BORROW_QUERY_KEY,
    queryFn: borrowApi.list,
  });
}

/** Emprunts d'un utilisateur (adhérent). */
export function useBorrowsByUser(userId: number | null) {
  return useQuery({
    queryKey: ["borrow", "user", userId],
    queryFn: () => borrowApi.byUser(userId!),
    enabled: userId !== null,
  });
}

export function useCreateBorrow() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: { bookId: number; userId: number }) =>
      borrowApi.create(payload),
    onSuccess: (message) => {
      queryClient.invalidateQueries({ queryKey: BORROW_QUERY_KEY });
      queryClient.invalidateQueries({ queryKey: BOOKS_QUERY_KEY });
      toast.success(message || "Livre emprunté avec succès.");
    },
    onError: (error) => toast.error(errorMessage(error)),
  });
}

export function useReturnBook() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (borrowId: number) => borrowApi.returnBook({ borrowId }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: BORROW_QUERY_KEY });
      queryClient.invalidateQueries({ queryKey: BOOKS_QUERY_KEY });
      toast.success("Livre rendu avec succès.");
    },
    onError: (error) => toast.error(errorMessage(error)),
  });
}