/**
 * Utilitaires de tableau partagés : tri, pagination et état associé.
 *
 * Le tri et la pagination sont appliqués côté client sur les données déjà
 * chargées (recherche comprise). L'état (colonne triée, direction, page)
 * vit dans les stores zustand de chaque feature via `createTableSlice`,
 * conformément à la convention « pas de useState dans les composants UI ».
 */

export type SortDirection = "asc" | "desc";

export interface TableSortState<Key extends string = string> {
  sortKey: Key | null;
  sortDirection: SortDirection;
}

/** Part d'état + actions de tri/pagination à étendre dans un store zustand. */
export interface TableSliceState<Key extends string = string>
  extends TableSortState<Key> {
  page: number;
  pageSize: number;
  /** Bascule le tri : asc → desc → asc ; revient à la page 1. */
  setSort: (key: Key) => void;
  setPage: (page: number) => void;
  setPageSize: (pageSize: number) => void;
}

export interface TableSliceOptions<Key extends string = string> {
  /** Taille de page par défaut (10). */
  pageSize?: number;
  /** Colonne triée par défaut (aucune). */
  defaultSortKey?: Key;
  /** Direction par défaut ("asc"). */
  defaultDirection?: SortDirection;
}

/** Signature du `set` d'un store zustand (forme non-`replace`) — accepte aussi
 *  le `set` réel du store grâce à la contravariance (l'état du store étend
 *  `TableSliceState<Key>`). */
type TableSetFn<Slice> = (
  partial:
    | Slice
    | Partial<Slice>
    | ((state: Slice) => Slice | Partial<Slice>),
  replace?: false,
) => void;

/**
 * Fabrique la part zustand `TableSliceState` — à étaler dans un store :
 *   interface BooksState extends TableSliceState<BookSortKey> { … }
 *   create<BooksState>((set) => ({ ...createTableSlice<BookSortKey>()(set), … }))
 */
export function createTableSlice<Key extends string = string>(
  options: TableSliceOptions<Key> = {},
) {
  return (set: TableSetFn<TableSliceState<Key>>) => ({
    sortKey: options.defaultSortKey ?? null,
    sortDirection: options.defaultDirection ?? "asc",
    page: 1,
    pageSize: options.pageSize ?? 10,
    setSort: (key: Key) =>
      set((state) => ({
        sortKey: key,
        sortDirection:
          state.sortKey === key && state.sortDirection === "asc" ? "desc" : "asc",
        page: 1,
      })),
    setPage: (page: number) => set({ page }),
    setPageSize: (pageSize: number) => set({ pageSize, page: 1 }),
  });
}

/** Compare deux valeurs (null/undefined toujours à la fin). */
export function compareValues(a: unknown, b: unknown): number {
  if (a === b) return 0;
  if (a == null) return 1;
  if (b == null) return -1;
  if (typeof a === "number" && typeof b === "number") return a - b;
  return String(a).localeCompare(String(b), "fr", {
    sensitivity: "base",
    numeric: true,
  });
}

/** Trie une copie du tableau selon l'état de tri (inchangé si aucune colonne). */
export function sortRows<T>(
  rows: T[],
  sort: TableSortState<string> | null | undefined,
  getValue: (row: T) => unknown,
): T[] {
  if (!sort?.sortKey) return rows;
  const factor = sort.sortDirection === "desc" ? -1 : 1;
  return [...rows].sort(
    (a, b) => compareValues(getValue(a), getValue(b)) * factor,
  );
}

/** Nombre total de pages (au moins 1). */
export function totalPages(total: number, pageSize: number): number {
  return Math.max(1, Math.ceil(total / pageSize));
}

/** Découpe la page demandée (numérotation 1-indexée). */
export function paginate<T>(rows: T[], page: number, pageSize: number): T[] {
  const start = (page - 1) * pageSize;
  return rows.slice(start, start + pageSize);
}