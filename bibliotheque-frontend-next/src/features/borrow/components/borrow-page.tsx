"use client";

import { useState } from "react";
import { ArrowLeftRightIcon, BookMarkedIcon, RotateCcwIcon } from "lucide-react";

import { Button } from "@/components/ui/button";
import { Badge } from "@/components/ui/badge";
import { Skeleton } from "@/components/ui/skeleton";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from "@/components/ui/alert-dialog";
import { formatBorrowDate } from "@/core/lib/format";

import { useAuth } from "@/features/auth";
import { useBooks } from "@/features/books/hooks";
import { useUsers } from "@/features/users/hooks";
import { useBorrowStore } from "@/features/borrow/store";
import {
  useBorrowsView,
  useCreateBorrow,
  useReturnBook,
} from "@/features/borrow/hooks";

export function BorrowPage() {
  const { session, isAdmin } = useAuth();
  const { tab, setTab, returnTarget, requestReturn, cancelReturn } = useBorrowStore();

  const [selectedBook, setSelectedBook] = useState<string>("");
  const [selectedUser, setSelectedUser] = useState<string>("");

  const createBorrow = useCreateBorrow();
  const returnBook = useReturnBook();

  const books = useBooks();
  const users = useUsers();

  // Admin : tous les emprunts (noms d'utilisateurs résolus) ;
  // adhérent : les siens uniquement (noms des livres résolus).
  const borrowViewUserId = isAdmin ? null : session?.userId ?? null;
  const borrows = useBorrowsView(borrowViewUserId);

  // Livres réellement disponibles à l'emprunt.
  const availableBooks = (books.data ?? []).filter((book) => book.noOfCopies > 0);
  // Utilisateurs pour le sélecteur (admin uniquement).
  const userOptions = (users.data ?? []).filter(
    (user) => user.role[0]?.roleName === "User",
  );

  const isLoading = books.isLoading || users.isLoading || borrows.isLoading;
  const isLoadingOptions = isAdmin ? books.isLoading || users.isLoading : books.isLoading;

  async function handleBorrow() {
    if (!selectedBook) return;
    const userId = isAdmin ? Number(selectedUser) : session?.userId;
    if (!userId) return;
    await createBorrow.mutateAsync({ bookId: Number(selectedBook), userId });
    setSelectedBook("");
    setSelectedUser("");
  }

  async function handleReturn() {
    if (!returnTarget) return;
    await returnBook.mutateAsync(returnTarget.borrowId);
    cancelReturn();
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">Emprunts</h1>
        <p className="text-sm text-muted-foreground">
          {isAdmin
            ? "Gérez les emprunts et les retours de la bibliothèque."
            : "Empruntez un livre ou consultez vos emprunts en cours."}
        </p>
      </div>

      <div className="flex gap-2">
        <Button
          variant={tab === "borrow" ? "default" : "outline"}
          onClick={() => setTab("borrow")}
        >
          <BookMarkedIcon data-slot="icon" /> Emprunter
        </Button>
        <Button
          variant={tab === "return" ? "default" : "outline"}
          onClick={() => setTab("return")}
        >
          <RotateCcwIcon data-slot="icon" /> Retours
        </Button>
      </div>

      {tab === "borrow" && (
        <Card>
          <CardHeader className="pb-3">
            <CardTitle className="flex items-center gap-2 text-base">
              <ArrowLeftRightIcon className="size-4" /> Nouvel emprunt
            </CardTitle>
            <CardDescription>
              Sélectionnez un livre disponible{isAdmin ? " et un adhérent" : ""}.
            </CardDescription>
          </CardHeader>
          <CardContent>
            {isLoadingOptions ? (
              <div className="space-y-2">
                <Skeleton className="h-9 w-full" />
                {isAdmin && <Skeleton className="h-9 w-full" />}
              </div>
            ) : (
              <div className="flex flex-col gap-3 sm:flex-row sm:items-end">
                <div className="flex-1 space-y-1.5">
                  <span className="text-sm font-medium">Livre</span>
                  <Select
                    value={selectedBook}
                    onValueChange={(value) => setSelectedBook(value ?? "")}
                  >
                    <SelectTrigger className="w-full">
                      <SelectValue placeholder="Choisir un livre" />
                    </SelectTrigger>
                    <SelectContent>
                      {availableBooks.map((book) => (
                        <SelectItem key={book.bookId} value={String(book.bookId)}>
                          {book.bookName} · {book.bookAuthor}
                        </SelectItem>
                      ))}
                    </SelectContent>
                  </Select>
                </div>

                {isAdmin && (
                  <div className="flex-1 space-y-1.5">
                    <span className="text-sm font-medium">Adhérent</span>
                    <Select
                      value={selectedUser}
                      onValueChange={(value) => setSelectedUser(value ?? "")}
                    >
                      <SelectTrigger className="w-full">
                        <SelectValue placeholder="Choisir un adhérent" />
                      </SelectTrigger>
                      <SelectContent>
                        {userOptions.map((user) => (
                          <SelectItem key={user.userId} value={String(user.userId)}>
                            {user.name}
                          </SelectItem>
                        ))}
                      </SelectContent>
                    </Select>
                  </div>
                )}

                <Button
                  onClick={handleBorrow}
                  disabled={!selectedBook || createBorrow.isPending || (isAdmin && !selectedUser)}
                >
                  {createBorrow.isPending ? "Emprunt…" : "Emprunter"}
                </Button>
              </div>
            )}
          </CardContent>
        </Card>
      )}

      <Card>
        <CardHeader className="pb-3">
          <CardTitle className="text-base">
            {isAdmin ? "Tous les emprunts" : "Mes emprunts"}
          </CardTitle>
          <CardDescription>Historique des emprunts et retours.</CardDescription>
        </CardHeader>
        <CardContent>
          {isLoading ? (
            <div className="space-y-2">
              {Array.from({ length: 4 }).map((_, i) => (
                <Skeleton key={i} className="h-10 w-full" />
              ))}
            </div>
          ) : borrows.data && borrows.data.length > 0 ? (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Livre</TableHead>
                  {isAdmin && <TableHead>Adhérent</TableHead>}
                  <TableHead>Emprunté le</TableHead>
                  <TableHead>À rendre le</TableHead>
                  <TableHead>Rendu le</TableHead>
                  <TableHead className="text-right">Actions</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {borrows.data.map((borrow) => (
                  <TableRow key={borrow.borrowId}>
                    <TableCell>
                      <div className="font-medium">{borrow.bookName}</div>
                      {borrow.bookAuthor && (
                        <div className="text-xs text-muted-foreground">
                          {borrow.bookAuthor}
                        </div>
                      )}
                    </TableCell>
                    {isAdmin && <TableCell>{borrow.userName}</TableCell>}
                    <TableCell>{formatBorrowDate(borrow.issueDate)}</TableCell>
                    <TableCell>{formatBorrowDate(borrow.dueDate)}</TableCell>
                    <TableCell>
                      {borrow.returnDate ? (
                        formatBorrowDate(borrow.returnDate)
                      ) : (
                        <Badge variant="default">En cours</Badge>
                      )}
                    </TableCell>
                    <TableCell className="text-right">
                      {!borrow.returnDate && (
                        <Button
                          variant="outline"
                          size="sm"
                          onClick={() => requestReturn(borrow)}
                        >
                          <RotateCcwIcon data-slot="icon" /> Rendre
                        </Button>
                      )}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          ) : (
            <p className="py-6 text-center text-sm text-muted-foreground">
              Aucun emprunt enregistré.
            </p>
          )}
        </CardContent>
      </Card>

      <AlertDialog
        open={returnTarget !== null}
        onOpenChange={(open) => !open && cancelReturn()}
      >
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Confirmer le retour</AlertDialogTitle>
            <AlertDialogDescription>
              Le livre « {returnTarget?.bookName ?? `#${returnTarget?.bookId}`} »
              sera marqué comme rendu (la date de retour sera enregistrée).
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel onClick={cancelReturn}>Annuler</AlertDialogCancel>
            <AlertDialogAction onClick={handleReturn} disabled={returnBook.isPending}>
              {returnBook.isPending ? "Retour…" : "Confirmer le retour"}
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  );
}