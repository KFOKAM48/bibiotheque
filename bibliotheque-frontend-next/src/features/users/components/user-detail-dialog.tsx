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
import { useUsersStore } from "@/features/users/store";
import { useUserBorrows } from "@/features/users/hooks";

export function UserDetailDialog() {
  const { detailTarget, closeDetail } = useUsersStore();
  const { data: borrows, isLoading } = useUserBorrows(detailTarget?.userId ?? null);

  return (
    <Dialog open={detailTarget !== null} onOpenChange={(open) => !open && closeDetail()}>
      <DialogContent className="max-h-[85vh] overflow-y-auto sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>{detailTarget?.name}</DialogTitle>
          <DialogDescription>@{detailTarget?.username}</DialogDescription>
        </DialogHeader>

        <div className="space-y-2">
          <div className="flex items-center gap-2">
            <Badge variant={detailTarget?.role[0]?.roleName === "Admin" ? "default" : "secondary"}>
              {detailTarget?.role[0]?.roleName === "Admin" ? "Administrateur" : "Adhérent"}
            </Badge>
          </div>

          <div>
            <h3 className="mb-2 text-sm font-medium">Historique des emprunts</h3>
            {isLoading ? (
              <div className="space-y-2">
                <Skeleton className="h-8 w-full" />
                <Skeleton className="h-8 w-full" />
              </div>
            ) : borrows && borrows.length > 0 ? (
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Livre (id)</TableHead>
                    <TableHead>Emprunté le</TableHead>
                    <TableHead>Retour</TableHead>
                    <TableHead>Statut</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {borrows.map((borrow) => (
                    <TableRow key={borrow.borrowId}>
                      <TableCell>#{borrow.bookId}</TableCell>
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
                Aucun emprunt enregistré pour cet utilisateur.
              </p>
            )}
          </div>
        </div>
      </DialogContent>
    </Dialog>
  );
}