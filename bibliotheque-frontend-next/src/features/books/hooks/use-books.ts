"use client";

import {
  useMutation,
  useQuery,
  useQueryClient,
} from "@tanstack/react-query";
import { toast } from "sonner";

import { booksApi } from "@/features/books/api";
import type { BookFormValues } from "@/features/books/types";
import type { BookPayload } from "@/core/types/api";
import { isApiError } from "@/core/http";

export const BOOKS_QUERY_KEY = ["books"];

function errorMessage(error: unknown): string {
  return isApiError(error) ? error.message : "Une erreur inattendue est survenue.";
}

/** Liste des livres (recherche appliquée côté client). */
export function useBooks(search = "") {
  const query = useQuery({
    queryKey: BOOKS_QUERY_KEY,
    queryFn: booksApi.list,
  });

  const filtered = (query.data ?? []).filter(
    (book) =>
      book.bookName.toLowerCase().includes(search.toLowerCase()) ||
      book.bookAuthor.toLowerCase().includes(search.toLowerCase()) ||
      book.bookGenre.toLowerCase().includes(search.toLowerCase()),
  );

  return { ...query, data: filtered };
}

/** Historique des emprunts d'un livre (utilisé dans le dialog détail). */
export function useBookBorrowHistory(bookId: number | null) {
  return useQuery({
    queryKey: ["borrow", "book", bookId],
    queryFn: () =>
      import("@/features/borrow/api").then(({ borrowApi }) =>
        borrowApi.byBook(bookId!),
      ),
    enabled: bookId !== null,
  });
}

export function useCreateBook() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (values: BookFormValues) =>
      booksApi.create(values as BookPayload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: BOOKS_QUERY_KEY });
      toast.success("Livre créé avec succès.");
    },
    onError: (error) => toast.error(errorMessage(error)),
  });
}

export function useUpdateBook() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ bookId, values }: { bookId: number; values: BookFormValues }) =>
      booksApi.update(bookId, values as BookPayload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: BOOKS_QUERY_KEY });
      toast.success("Livre mis à jour.");
    },
    onError: (error) => toast.error(errorMessage(error)),
  });
}

export function useDeleteBook() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (bookId: number) => booksApi.remove(bookId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: BOOKS_QUERY_KEY });
      toast.success("Livre supprimé.");
    },
    onError: (error) => toast.error(errorMessage(error)),
  });
}