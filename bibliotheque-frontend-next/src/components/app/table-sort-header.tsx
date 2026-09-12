"use client";

import type { ReactNode } from "react";
import { ArrowDownIcon, ArrowUpIcon, ArrowUpDownIcon } from "lucide-react";

import { TableHead } from "@/components/ui/table";
import type { TableSortState } from "@/core/lib/table";

interface TableSortHeaderProps<Key extends string = string> {
  label: ReactNode;
  sortKey: Key;
  /** État de tri courant du tableau ({ sortKey, sortDirection }). */
  sort: Pick<TableSortState<string>, "sortKey" | "sortDirection"> | null | undefined;
  onSort: (key: Key) => void;
  className?: string;
}

/**
 * En-tête de colonne triable : clique pour basculer asc/desc,
 * icône indiquant l'état courant (tri actif ou inactif).
 */
export function TableSortHeader<Key extends string = string>({
  label,
  sortKey,
  sort,
  onSort,
  className,
}: TableSortHeaderProps<Key>) {
  const active = sort?.sortKey === sortKey;

  return (
    <TableHead
      aria-sort={
        active
          ? sort!.sortDirection === "asc"
            ? "ascending"
            : "descending"
          : undefined
      }
      className={className}
    >
      <button
        type="button"
        onClick={() => onSort(sortKey)}
        className="inline-flex cursor-pointer items-center gap-1 transition-colors hover:text-foreground focus-visible:outline-none"
      >
        {label}
        {active ? (
          sort!.sortDirection === "asc" ? (
            <ArrowUpIcon className="size-3.5 text-primary" />
          ) : (
            <ArrowDownIcon className="size-3.5 text-primary" />
          )
        ) : (
          <ArrowUpDownIcon className="size-3.5 text-muted-foreground/60" />
        )}
      </button>
    </TableHead>
  );
}