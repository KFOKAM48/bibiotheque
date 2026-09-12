"use client";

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
import { useBooksStore } from "@/features/books/store";
import { useDeleteBook } from "@/features/books/hooks";

export function BookDeleteDialog() {
  const { deleteTarget, cancelDelete } = useBooksStore();
  const deleteBook = useDeleteBook();

  async function handleConfirm() {
    if (!deleteTarget) return;
    await deleteBook.mutateAsync(deleteTarget.bookId);
    cancelDelete();
  }

  return (
    <AlertDialog
      open={deleteTarget !== null}
      onOpenChange={(open) => !open && cancelDelete()}
    >
      <AlertDialogContent>
        <AlertDialogHeader>
          <AlertDialogTitle>Supprimer ce livre ?</AlertDialogTitle>
          <AlertDialogDescription>
            « {deleteTarget?.bookName} » sera définitivement supprimé du
            catalogue. Cette action est irréversible.
          </AlertDialogDescription>
        </AlertDialogHeader>
        <AlertDialogFooter>
          <AlertDialogCancel onClick={cancelDelete}>Annuler</AlertDialogCancel>
          <AlertDialogAction
            onClick={handleConfirm}
            disabled={deleteBook.isPending}
          >
            {deleteBook.isPending ? "Suppression…" : "Supprimer"}
          </AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  );
}