"use client";

import { create } from "zustand";
import type { Book } from "@/features/books/types";
import {
  createTableSlice,
  type TableSliceState,
} from "@/core/lib/table";

export type BookSortKey = "bookName" | "bookAuthor" | "bookGenre" | "noOfCopies";

interface BooksState extends TableSliceState<BookSortKey> {
  /** Texte de recherche (filtre côté client). */
  search: string;
  setSearch: (value: string) => void;

  /** Dialog création / édition. */
  formOpen: boolean;
  editingBook: Book | null;
  openCreate: () => void;
  openEdit: (book: Book) => void;
  closeForm: () => void;

  /** Dialog suppression. */
  deleteTarget: Book | null;
  requestDelete: (book: Book) => void;
  cancelDelete: () => void;

  /** Dialog détail (avec historique des emprunts). */
  detailTarget: Book | null;
  openDetail: (book: Book) => void;
  closeDetail: () => void;
}

export const useBooksStore = create<BooksState>((set) => ({
  ...createTableSlice<BookSortKey>({ pageSize: 8 })(set),

  search: "",
  setSearch: (search) => set({ search, page: 1 }),

  formOpen: false,
  editingBook: null,
  openCreate: () => set({ formOpen: true, editingBook: null }),
  openEdit: (book) => set({ formOpen: true, editingBook: book }),
  closeForm: () => set({ formOpen: false, editingBook: null }),

  deleteTarget: null,
  requestDelete: (book) => set({ deleteTarget: book }),
  cancelDelete: () => set({ deleteTarget: null }),

  detailTarget: null,
  openDetail: (book) => set({ detailTarget: book }),
  closeDetail: () => set({ detailTarget: null }),
}));