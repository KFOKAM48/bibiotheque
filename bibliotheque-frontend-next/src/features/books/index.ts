export { booksApi } from "./api";
export { useBooksStore } from "./store";
export { useBooks, useCreateBook, useUpdateBook, useDeleteBook, useBookBorrowHistory } from "./hooks";
export { BooksPage } from "./components/books-page";
export { BookFormDialog } from "./components/book-form-dialog";
export { BookDeleteDialog } from "./components/book-delete-dialog";
export { BookDetailDialog } from "./components/book-detail-dialog";
export { bookFormSchema } from "./types";
export type { Book, BookPayload, BookFormValues } from "./types";