"use client";

import { useEffect } from "react";
import { z } from "zod";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";

import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { bookFormSchema } from "@/features/books/types";
import { useBooksStore } from "@/features/books/store";
import { useCreateBook, useUpdateBook } from "@/features/books/hooks";

export function BookFormDialog() {
  const { formOpen, editingBook, closeForm } = useBooksStore();
  const createBook = useCreateBook();
  const updateBook = useUpdateBook();

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<z.input<typeof bookFormSchema>, unknown, z.output<typeof bookFormSchema>>({
    resolver: zodResolver(bookFormSchema),
    defaultValues: {
      bookName: "",
      bookAuthor: "",
      bookGenre: "",
      noOfCopies: 0,
    },
  });

  // Prépare le formulaire à chaque ouverture (création ou édition).
  useEffect(() => {
    if (formOpen) {
      reset(
        editingBook
          ? {
              bookName: editingBook.bookName,
              bookAuthor: editingBook.bookAuthor,
              bookGenre: editingBook.bookGenre,
              noOfCopies: editingBook.noOfCopies,
            }
          : { bookName: "", bookAuthor: "", bookGenre: "", noOfCopies: 0 },
      );
    }
  }, [formOpen, editingBook, reset]);

  const isPending = createBook.isPending || updateBook.isPending;

  async function onSubmit(values: z.output<typeof bookFormSchema>) {
    if (editingBook) {
      await updateBook.mutateAsync({ bookId: editingBook.bookId, values });
    } else {
      await createBook.mutateAsync(values);
    }
    closeForm();
  }

  return (
    <Dialog open={formOpen} onOpenChange={(open) => !open && closeForm()}>
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle>{editingBook ? "Modifier le livre" : "Ajouter un livre"}</DialogTitle>
          <DialogDescription>
            {editingBook
              ? "Mettez à jour les informations du livre."
              : "Renseignez les informations du nouveau livre."}
          </DialogDescription>
        </DialogHeader>

        <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
          <div className="space-y-1.5">
            <Label htmlFor="bookName">Titre</Label>
            <Input id="bookName" {...register("bookName")} />
            {errors.bookName && (
              <p className="text-sm text-red-600">{errors.bookName.message}</p>
            )}
          </div>

          <div className="space-y-1.5">
            <Label htmlFor="bookAuthor">Auteur</Label>
            <Input id="bookAuthor" {...register("bookAuthor")} />
            {errors.bookAuthor && (
              <p className="text-sm text-red-600">{errors.bookAuthor.message}</p>
            )}
          </div>

          <div className="space-y-1.5">
            <Label htmlFor="bookGenre">Genre</Label>
            <Input id="bookGenre" {...register("bookGenre")} />
            {errors.bookGenre && (
              <p className="text-sm text-red-600">{errors.bookGenre.message}</p>
            )}
          </div>

          <div className="space-y-1.5">
            <Label htmlFor="noOfCopies">Nombre d&apos;exemplaires</Label>
            <Input
              id="noOfCopies"
              type="number"
              min={0}
              step={1}
              {...register("noOfCopies")}
            />
            {errors.noOfCopies && (
              <p className="text-sm text-red-600">{errors.noOfCopies.message}</p>
            )}
          </div>

          <DialogFooter>
            <Button
              type="button"
              variant="outline"
              onClick={closeForm}
              disabled={isPending}
            >
              Annuler
            </Button>
            <Button type="submit" disabled={isPending}>
              {isPending ? "Enregistrement…" : editingBook ? "Enregistrer" : "Créer"}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}