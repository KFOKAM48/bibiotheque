"use client";

import { useEffect, useState } from "react";
import { z } from "zod";

import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Button } from "@/components/ui/button";
import { Badge } from "@/components/ui/badge";
import { Skeleton } from "@/components/ui/skeleton";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import { useAuth } from "@/features/auth";
import { useBooks } from "@/features/books/hooks";
import { useUsers } from "@/features/users/hooks";
import { useReservationsStore } from "@/features/reservations/store";
import { useCreateReservation } from "@/features/reservations/hooks";

export function ReservationFormDialog() {
  const { formOpen, closeForm } = useReservationsStore();
  const { session, isAdmin } = useAuth();
  const createReservation = useCreateReservation();

  const books = useBooks();
  const users = useUsers();

  const [livreId, setLivreId] = useState<string>("");
  const [adherentId, setAdherentId] = useState<string>("");

  // Reset des sélections à chaque ouverture.
  useEffect(() => {
    if (formOpen) {
      setLivreId("");
      setAdherentId("");
    }
  }, [formOpen]);

  const isLoading = books.isLoading || (isAdmin && users.isLoading);

  // Les réservations concernent les livres indisponibles (règle RG-01).
  const reservableBooks = (books.data ?? []).filter((book) => book.noOfCopies < 1);
  const adherentOptions = (users.data ?? []).filter(
    (user) => user.role[0]?.roleName === "User",
  );

  async function handleSubmit() {
    const parsed = z.coerce.number().safeParse(livreId);
    if (!parsed.success) return;
    const userId = isAdmin ? Number(adherentId) : session?.userId;
    if (!userId) return;
    await createReservation.mutateAsync({ livreId: parsed.data, adherentId: userId });
    closeForm();
  }

  return (
    <Dialog open={formOpen} onOpenChange={(open) => !open && closeForm()}>
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle>Réserver un livre</DialogTitle>
          <DialogDescription>
            Les réservations concernent les livres actuellement indisponibles.
          </DialogDescription>
        </DialogHeader>

        {isLoading ? (
          <div className="space-y-2">
            <Skeleton className="h-9 w-full" />
            {isAdmin && <Skeleton className="h-9 w-full" />}
          </div>
        ) : (
          <div className="space-y-4">
            <div className="space-y-1.5">
              <span className="text-sm font-medium">Livre indisponible</span>
              <Select
                value={livreId}
                onValueChange={(value) => setLivreId(value ?? "")}
              >
                <SelectTrigger className="w-full">
                  <SelectValue placeholder="Choisir un livre" />
                </SelectTrigger>
                <SelectContent>
                  {reservableBooks.length === 0 ? (
                    <div className="p-2 text-sm text-muted-foreground">
                      Tous les livres sont disponibles.
                    </div>
                  ) : (
                    reservableBooks.map((book) => (
                      <SelectItem key={book.bookId} value={String(book.bookId)}>
                        {book.bookName}
                        <Badge variant="destructive" className="ml-2">
                          Indisponible
                        </Badge>
                      </SelectItem>
                    ))
                  )}
                </SelectContent>
              </Select>
            </div>

            {isAdmin && (
              <div className="space-y-1.5">
                <span className="text-sm font-medium">Adhérent</span>
                <Select
                  value={adherentId}
                  onValueChange={(value) => setAdherentId(value ?? "")}
                >
                  <SelectTrigger className="w-full">
                    <SelectValue placeholder="Choisir un adhérent" />
                  </SelectTrigger>
                  <SelectContent>
                    {adherentOptions.map((user) => (
                      <SelectItem key={user.userId} value={String(user.userId)}>
                        {user.name}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              </div>
            )}
          </div>
        )}

        <DialogFooter>
          <Button type="button" variant="outline" onClick={closeForm}>
            Annuler
          </Button>
          <Button
            onClick={handleSubmit}
            disabled={!livreId || (isAdmin && !adherentId) || createReservation.isPending}
          >
            {createReservation.isPending ? "Création…" : "Réserver"}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}