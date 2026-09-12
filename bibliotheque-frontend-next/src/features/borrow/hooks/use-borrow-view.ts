"use client";

import { useQuery } from "@tanstack/react-query";

import { borrowApi } from "@/features/borrow/api";
import { BORROW_QUERY_KEY } from "@/features/borrow/hooks/use-borrow";
import { useBooks } from "@/features/books/hooks";
import { usersApi } from "@/features/users/api";
import { USERS_QUERY_KEY } from "@/features/users/hooks";
import type { BorrowViewRow } from "@/features/borrow/types";

export type { BorrowViewRow };

/**
 * Emprunts enrichis par join côté client avec les noms des livres et des
 * utilisateurs (les réponses backend ne contiennent que des ids).
 *
 * - `userId === null` : tous les emprunts (admin) — charge aussi les
 *   utilisateurs pour résoudre les noms.
 * - `userId !== null` : emprunts de l'adhérent — seuls les livres sont
 *   chargés (pas d'accès à la liste des utilisateurs).
 */
export function useBorrowsView(userId: number | null) {
  const isAll = userId === null;

  const borrowsQuery = useQuery({
    queryKey: isAll ? BORROW_QUERY_KEY : ["borrow", "user", userId],
    queryFn: () => (isAll ? borrowApi.list() : borrowApi.byUser(userId!)),
  });

  const booksQuery = useBooks();

  const usersQuery = useQuery({
    queryKey: USERS_QUERY_KEY,
    queryFn: usersApi.list,
    enabled: isAll,
  });

  const bookMap = new Map(
    (booksQuery.data ?? []).map((book) => [book.bookId, book]),
  );
  const userMap = new Map(
    (usersQuery.data ?? []).map((user) => [user.userId, user]),
  );

  const data: BorrowViewRow[] = (borrowsQuery.data ?? []).map((borrow) => ({
    ...borrow,
    bookName: bookMap.get(borrow.bookId)?.bookName ?? `Livre #${borrow.bookId}`,
    bookAuthor: bookMap.get(borrow.bookId)?.bookAuthor ?? "",
    userName: userMap.get(borrow.userId)?.name ?? `Utilisateur #${borrow.userId}`,
  }));

  return {
    ...borrowsQuery,
    data,
    isLoading:
      borrowsQuery.isLoading || booksQuery.isLoading || usersQuery.isLoading,
  };
}