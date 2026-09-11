"use client";

import { useMemo } from "react";
import { CalendarClockIcon, PlusIcon, BanIcon, Trash2Icon } from "lucide-react";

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
import { TableSortHeader } from "@/components/app/table-sort-header";
import { TablePagination } from "@/components/app/table-pagination";
import { paginate, sortRows, totalPages } from "@/core/lib/table";
import { formatEpochMsDateTime } from "@/core/lib/format";

import { useAuth } from "@/features/auth";
import {
  RESERVATION_STATUTS,
  STATUT_LABELS,
} from "@/features/reservations/types";
import { useReservationsStore } from "@/features/reservations/store";
import {
  useReservations,
  useCancelReservation,
  useDeleteReservation,
} from "@/features/reservations/hooks";
import { ReservationFormDialog } from "@/features/reservations/components/reservation-form-dialog";

/** Couleurs de badge par statut. */
const STATUT_VARIANT: Record<
  string,
  "default" | "secondary" | "destructive" | "outline"
> = {
  EN_ATTENTE: "default",
  DISPONIBLE: "secondary",
  ANNULEE: "outline",
  EXPIREE: "outline",
  HONOREE: "secondary",
};

export function ReservationsPage() {
  const { session, isAdmin } = useAuth();
  const {
    statutFilter,
    setStatutFilter,
    sortKey,
    sortDirection,
    page,
    pageSize,
    setSort,
    setPage,
    setPageSize,
    openCreate,
    cancelTarget,
    requestCancel,
    cancelCancel,
    deleteTarget,
    requestDelete,
    cancelDelete,
  } = useReservationsStore();

  const cancelReservation = useCancelReservation();
  const deleteReservation = useDeleteReservation();

  // Admin : toutes ; adhérent : ses propres réservations.
  const adherentId = isAdmin ? undefined : session?.userId;
  const { data: reservations, isLoading, isError, error } = useReservations({
    statut: statutFilter,
    adherentId,
  });

  // Tri (sur les résultats déjà filtrés par statut) puis pagination.
  const sort = useMemo(() => ({ sortKey, sortDirection }), [sortKey, sortDirection]);
  const sorted = useMemo(
    () =>
      sortRows(reservations ?? [], sort, (reservation) => {
        switch (sortKey) {
          case "adherentNom":
            return reservation.adherentNom;
          case "dateReservation":
            return reservation.dateReservation;
          case "dateExpiration":
            return reservation.dateExpiration;
          case "statut":
            return reservation.statut;
          default:
            return reservation.livreNom;
        }
      }),
    [reservations, sort, sortKey],
  );
  const currentPage = Math.min(page, totalPages(sorted.length, pageSize));
  const pageRows = useMemo(
    () => paginate(sorted, currentPage, pageSize),
    [sorted, currentPage, pageSize],
  );

  async function handleCancel() {
    if (!cancelTarget) return;
    await cancelReservation.mutateAsync(cancelTarget.id);
    cancelCancel();
  }

  async function handleDelete() {
    if (!deleteTarget) return;
    await deleteReservation.mutateAsync(deleteTarget.id);
    cancelDelete();
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Réservations</h1>
          <p className="text-sm text-muted-foreground">
            {isAdmin
              ? "Toutes les réservations de la bibliothèque."
              : "Vos réservations de livres indisponibles."}
          </p>
        </div>
        <Button onClick={openCreate}>
          <PlusIcon data-slot="icon" />
          Réserver un livre
        </Button>
      </div>

      <div className="flex items-center gap-2">
        <span className="text-sm font-medium">Statut</span>
        <Select
          value={statutFilter}
          onValueChange={(value) => setStatutFilter(value ?? "ALL")}
        >
          <SelectTrigger className="w-48">
            <SelectValue placeholder="Tous" />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value="ALL">Tous</SelectItem>
            {RESERVATION_STATUTS.map((statut) => (
              <SelectItem key={statut} value={statut}>
                {STATUT_LABELS[statut]}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
      </div>

      <Card>
        <CardHeader className="pb-3">
          <CardTitle className="flex items-center gap-2 text-base">
            <CalendarClockIcon className="size-4" /> Liste des réservations
          </CardTitle>
          <CardDescription>Filtrées par statut.</CardDescription>
        </CardHeader>
        <CardContent>
          {isLoading ? (
            <div className="space-y-2">
              {Array.from({ length: 4 }).map((_, i) => (
                <Skeleton key={i} className="h-10 w-full" />
              ))}
            </div>
          ) : isError ? (
            <p className="rounded-md border border-red-200 bg-red-50 p-3 text-sm text-red-700">
              {error instanceof Error ? error.message : "Impossible de charger les réservations."}
            </p>
          ) : pageRows.length > 0 ? (
            <>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableSortHeader
                      label="Livre"
                      sortKey="livreNom"
                      sort={sort}
                      onSort={setSort}
                    />
                    {isAdmin && (
                      <TableSortHeader
                        label="Adhérent"
                        sortKey="adherentNom"
                        sort={sort}
                        onSort={setSort}
                      />
                    )}
                    <TableSortHeader
                      label="Réservée le"
                      sortKey="dateReservation"
                      sort={sort}
                      onSort={setSort}
                    />
                    <TableSortHeader
                      label="Expire le"
                      sortKey="dateExpiration"
                      sort={sort}
                      onSort={setSort}
                    />
                    <TableSortHeader
                      label="Statut"
                      sortKey="statut"
                      sort={sort}
                      onSort={setSort}
                    />
                    <TableHead className="text-right">Actions</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {pageRows.map((reservation) => (
                    <TableRow key={reservation.id}>
                      <TableCell className="font-medium">{reservation.livreNom}</TableCell>
                      {isAdmin && <TableCell>{reservation.adherentNom}</TableCell>}
                      <TableCell>{formatEpochMsDateTime(reservation.dateReservation)}</TableCell>
                      <TableCell>{formatEpochMsDateTime(reservation.dateExpiration)}</TableCell>
                      <TableCell>
                        <Badge variant={STATUT_VARIANT[reservation.statut] ?? "secondary"}>
                          {STATUT_LABELS[reservation.statut] ?? reservation.statut}
                        </Badge>
                      </TableCell>
                      <TableCell className="text-right">
                        <div className="flex justify-end gap-1">
                          {(reservation.statut === "EN_ATTENTE" ||
                            reservation.statut === "DISPONIBLE") && (
                            <Button variant="outline" size="sm" onClick={() => requestCancel(reservation)}>
                              <BanIcon data-slot="icon" /> Annuler
                            </Button>
                          )}
                          {isAdmin && (
                            <Button
                              variant="ghost"
                              size="icon-sm"
                              className="text-destructive hover:text-destructive"
                              onClick={() => requestDelete(reservation)}
                            >
                              <Trash2Icon />
                              <span className="sr-only">Supprimer</span>
                            </Button>
                          )}
                        </div>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
              <TablePagination
                page={currentPage}
                pageSize={pageSize}
                total={sorted.length}
                onPageChange={setPage}
                onPageSizeChange={setPageSize}
              />
            </>
          ) : (
            <p className="py-6 text-center text-sm text-muted-foreground">
              Aucune réservation ne correspond à ces critères.
            </p>
          )}
        </CardContent>
      </Card>

      <ReservationFormDialog />

      {/* Confirmation annulation */}
      <AlertDialog open={cancelTarget !== null} onOpenChange={(open) => !open && cancelCancel()}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Annuler cette réservation ?</AlertDialogTitle>
            <AlertDialogDescription>
              La réservation de « {cancelTarget?.livreNom} » sera annulée.
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel onClick={cancelCancel}>Fermer</AlertDialogCancel>
            <AlertDialogAction onClick={handleCancel} disabled={cancelReservation.isPending}>
              {cancelReservation.isPending ? "Annulation…" : "Confirmer l'annulation"}
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>

      {/* Confirmation suppression */}
      <AlertDialog open={deleteTarget !== null} onOpenChange={(open) => !open && cancelDelete()}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Supprimer cette réservation ?</AlertDialogTitle>
            <AlertDialogDescription>
              La réservation de « {deleteTarget?.livreNom} » sera définitivement supprimée.
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel onClick={cancelDelete}>Annuler</AlertDialogCancel>
            <AlertDialogAction onClick={handleDelete} disabled={deleteReservation.isPending}>
              {deleteReservation.isPending ? "Suppression…" : "Supprimer"}
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  );
}