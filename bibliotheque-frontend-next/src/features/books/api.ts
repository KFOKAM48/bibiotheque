import { http } from "@/core/http";
import type { Book, BookPayload } from "@/core/types/api";

/**
 * Gestion des livres.
 * GET /admin/books est public ; les autres opérations exigent le rôle Admin
 * (le header Bearer est ajouté automatiquement si une session existe).
 */
export const booksApi = {
  list: () => http.get<Book[]>("/admin/books"),
  getById: (bookId: number) => http.get<Book>(`/admin/books/${bookId}`),
  create: (payload: BookPayload) => http.post<Book>("/admin/books", payload),
  update: (bookId: number, payload: BookPayload) =>
    http.put<Book>(`/admin/books/${bookId}`, payload),
  remove: (bookId: number) =>
    http.delete<{ deleted: boolean }>(`/admin/books/${bookId}`),
};
