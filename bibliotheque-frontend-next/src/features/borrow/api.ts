import { http } from "@/core/http";
import type {
  Borrow,
  CreateBorrowPayload,
  ReturnBorrowPayload,
} from "@/core/types/api";

/**
 * Emprunts et retours de livres.
 * Les dates renvoyées par le backend sont des chaînes "dd-MM-yyyy".
 */
export const borrowApi = {
  /** Tous les emprunts. */
  list: () => http.get<Borrow[]>("/borrow"),
  /** Emprunter un livre — le backend renvoie un message texte de confirmation. */
  create: (payload: CreateBorrowPayload) =>
    http.post<string>("/borrow", payload),
  /** Retourner un livre. */
  returnBook: (payload: ReturnBorrowPayload) =>
    http.put<Borrow>("/borrow", payload),
  /** Historique d'emprunts d'un utilisateur. */
  byUser: (userId: number) => http.get<Borrow[]>(`/borrow/user/${userId}`),
  /** Historique d'emprunts d'un livre. */
  byBook: (bookId: number) => http.get<Borrow[]>(`/borrow/book/${bookId}`),
};
