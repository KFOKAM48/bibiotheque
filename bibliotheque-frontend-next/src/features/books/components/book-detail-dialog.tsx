"use client";

import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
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
import { formatBorrowDate } from "@/core/lib/format";
import { useBooksStore } from "@/features/books/store";
import { useBookBorrowHistory } from "@/features/books/hooks";

export function BookDetailDialog() {
  const { detailTarget, closeDetail } = useBooksStore();
  const { data: history, isLoading } = useBookBorrowHistory(
    detailTarget?.bookId ?? null,
  );

  return (
    <Dialog open={detailTarget !== null} onOpenChange={(open) => !open && closeDetail()}>
      <DialogContent className="max-h-[85vh] overflow-y-auto sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>{detailTarget?.bookName}</DialogTitle>
          <DialogDescription>
            {detailTarget?.bookAuthor} · {detailTarget?.bookGenre}
          </DialogDescription>
        </DialogHeader>

        <div className="space-y-4">
          <div className="flex items-center gap-2">
            <Badge variant={detailTarget && detailTarget.noOfCopies > 0 ? "default" : "destructive"}>
              {detailTarget && detailTarget.noOfCopies > 0
                ? `${detailTarget.noOfCopies} exemplaire(s) disponible(s)`
                : "Indisponible"}
            </Badge>
          </div>

          <div>
            <h3 className="mb-2 text-sm font-medium">Historique des emprunts</h3>
            {isLoading ? (
              <div className="space-y-2">
                <Skeleton className="h-8 w-full" />
                <Skeleton className="h-8 w-full" />
              </div>
            ) : history && history.length > 0 ? (
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Emprunté le</TableHead>
                    <TableHead>Retour</TableHead>
                    <TableHead>Statut</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {history.map((borrow) => (
                    <TableRow key={borrow.borrowId}>
                      <TableCell>{formatBorrowDate(borrow.issueDate)}</TableCell>
                      <TableCell>{formatBorrowDate(borrow.returnDate)}</TableCell>
                      <TableCell>
                        <Badge variant={borrow.returnDate ? "secondary" : "default"}>
                          {borrow.returnDate ? "Rendu" : "En cours"}
                        </Badge>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            ) : (
              <p className="text-sm text-muted-foreground">
                Aucun emprunt enregistré pour ce livre.
              </p>
            )}
          </div>
        </div>
      </DialogContent>
    </Dialog>
  );
}