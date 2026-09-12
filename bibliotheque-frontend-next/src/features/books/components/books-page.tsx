"use client";

import { useMemo } from "react";
import { SearchIcon, BookOpenIcon, PlusIcon, EyeIcon, PencilIcon, Trash2Icon } from "lucide-react";

import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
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
import { TableSortHeader } from "@/components/app/table-sort-header";
import { TablePagination } from "@/components/app/table-pagination";
import { paginate, sortRows, totalPages } from "@/core/lib/table";

import { useAuth } from "@/features/auth";
import { useBooksStore } from "@/features/books/store";
import { useBooks } from "@/features/books/hooks";
import { BookFormDialog } from "@/features/books/components/book-form-dialog";
import { BookDeleteDialog } from "@/features/books/components/book-delete-dialog";
import { BookDetailDialog } from "@/features/books/components/book-detail-dialog";

export function BooksPage() {
  const { isAdmin } = useAuth();
  const {
    search,
    setSearch,
    sortKey,
    sortDirection,
    page,
    pageSize,
    setSort,
    setPage,
    setPageSize,
    openCreate,
    openEdit,
    requestDelete,
    openDetail,
  } = useBooksStore();
  const { data: books, isLoading, isError, error } = useBooks(search);

  // Tri (sur les résultats déjà filtrés par la recherche) puis pagination.
  const sort = useMemo(() => ({ sortKey, sortDirection }), [sortKey, sortDirection]);
  const sorted = useMemo(
    () =>
      sortRows(books ?? [], sort, (book) => {
        switch (sortKey) {
          case "noOfCopies":
            return book.noOfCopies;
          case "bookAuthor":
            return book.bookAuthor;
          case "bookGenre":
            return book.bookGenre;
          default:
            return book.bookName;
        }
      }),
    [books, sort, sortKey],
  );
  const currentPage = Math.min(page, totalPages(sorted.length, pageSize));
  const pageRows = useMemo(
    () => paginate(sorted, currentPage, pageSize),
    [sorted, currentPage, pageSize],
  );

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Livres</h1>
          <p className="text-sm text-muted-foreground">
            Catalogue de la bibliothèque · {sorted.length} livre(s)
          </p>
        </div>
        {isAdmin && (
          <Button onClick={openCreate}>
            <PlusIcon data-slot="icon" />
            Ajouter un livre
          </Button>
        )}
      </div>

      <div className="relative max-w-sm">
        <SearchIcon className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground" />
        <Input
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          placeholder="Rechercher par titre, auteur ou genre…"
          className="pl-9"
        />
      </div>

      <Card>
        <CardHeader className="pb-3">
          <CardTitle className="flex items-center gap-2 text-base">
            <BookOpenIcon className="size-4" /> Catalogue
          </CardTitle>
          <CardDescription>Tous les livres de la bibliothèque.</CardDescription>
        </CardHeader>
        <CardContent>
          {isLoading ? (
            <div className="space-y-2">
              {Array.from({ length: 5 }).map((_, i) => (
                <Skeleton key={i} className="h-10 w-full" />
              ))}
            </div>
          ) : isError ? (
            <p className="rounded-md border border-red-200 bg-red-50 p-3 text-sm text-red-700">
              {error instanceof Error ? error.message : "Impossible de charger les livres."}
            </p>
          ) : pageRows.length > 0 ? (
            <>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableSortHeader
                      label="Titre"
                      sortKey="bookName"
                      sort={sort}
                      onSort={setSort}
                    />
                    <TableSortHeader
                      label="Auteur"
                      sortKey="bookAuthor"
                      sort={sort}
                      onSort={setSort}
                    />
                    <TableSortHeader
                      label="Genre"
                      sortKey="bookGenre"
                      sort={sort}
                      onSort={setSort}
                    />
                    <TableSortHeader
                      label="Disponibilité"
                      sortKey="noOfCopies"
                      sort={sort}
                      onSort={setSort}
                    />
                    <TableHead className="text-right">Actions</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {pageRows.map((book) => (
                    <TableRow key={book.bookId}>
                      <TableCell className="font-medium">{book.bookName}</TableCell>
                      <TableCell>{book.bookAuthor}</TableCell>
                      <TableCell>
                        <Badge variant="secondary">{book.bookGenre}</Badge>
                      </TableCell>
                      <TableCell>
                        <Badge variant={book.noOfCopies > 0 ? "default" : "destructive"}>
                          {book.noOfCopies > 0
                            ? `${book.noOfCopies} dispo.`
                            : "Indisponible"}
                        </Badge>
                      </TableCell>
                      <TableCell className="text-right">
                        <div className="flex justify-end gap-1">
                          <Button variant="ghost" size="icon-sm" onClick={() => openDetail(book)}>
                            <EyeIcon />
                            <span className="sr-only">Détail</span>
                          </Button>
                          {isAdmin && (
                            <>
                              <Button variant="ghost" size="icon-sm" onClick={() => openEdit(book)}>
                                <PencilIcon />
                                <span className="sr-only">Modifier</span>
                              </Button>
                              <Button
                                variant="ghost"
                                size="icon-sm"
                                className="text-destructive hover:text-destructive"
                                onClick={() => requestDelete(book)}
                              >
                                <Trash2Icon />
                                <span className="sr-only">Supprimer</span>
                              </Button>
                            </>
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
              Aucun livre ne correspond à votre recherche.
            </p>
          )}
        </CardContent>
      </Card>

      <BookFormDialog />
      <BookDeleteDialog />
      <BookDetailDialog />
    </div>
  );
}