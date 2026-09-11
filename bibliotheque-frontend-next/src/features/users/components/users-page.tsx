"use client";

import { useMemo } from "react";
import { SearchIcon, UsersIcon, PlusIcon, EyeIcon, PencilIcon } from "lucide-react";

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
import { useUsersStore } from "@/features/users/store";
import { useUsers } from "@/features/users/hooks";
import { UserFormDialog } from "@/features/users/components/user-form-dialog";
import { UserDetailDialog } from "@/features/users/components/user-detail-dialog";

export function UsersPage() {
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
    openDetail,
  } = useUsersStore();
  const { data: users, isLoading, isError, error } = useUsers(search);

  const sort = useMemo(() => ({ sortKey, sortDirection }), [sortKey, sortDirection]);
  const sorted = useMemo(
    () =>
      sortRows(users ?? [], sort, (user) => {
        switch (sortKey) {
          case "username":
            return user.username;
          case "role":
            return user.role[0]?.roleName ?? "";
          default:
            return user.name;
        }
      }),
    [users, sort, sortKey],
  );
  const currentPage = Math.min(page, totalPages(sorted.length, pageSize));
  const pageRows = useMemo(
    () => paginate(sorted, currentPage, pageSize),
    [sorted, currentPage, pageSize],
  );

  if (!isAdmin) {
    return (
      <div className="flex min-h-[50vh] items-center justify-center">
        <p className="text-sm text-muted-foreground">
          Accès réservé aux administrateurs.
        </p>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Utilisateurs</h1>
          <p className="text-sm text-muted-foreground">
            {sorted.length} compte(s) enregistré(s)
          </p>
        </div>
        <Button onClick={openCreate}>
          <PlusIcon data-slot="icon" />
          Ajouter un utilisateur
        </Button>
      </div>

      <div className="relative max-w-sm">
        <SearchIcon className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground" />
        <Input
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          placeholder="Rechercher un nom ou identifiant…"
          className="pl-9"
        />
      </div>

      <Card>
        <CardHeader className="pb-3">
          <CardTitle className="flex items-center gap-2 text-base">
            <UsersIcon className="size-4" /> Comptes
          </CardTitle>
          <CardDescription>Gestion des adhérents et administrateurs.</CardDescription>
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
              {error instanceof Error ? error.message : "Impossible de charger les utilisateurs."}
            </p>
          ) : pageRows.length > 0 ? (
            <>
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableSortHeader
                      label="Nom"
                      sortKey="name"
                      sort={sort}
                      onSort={setSort}
                    />
                    <TableSortHeader
                      label="Identifiant"
                      sortKey="username"
                      sort={sort}
                      onSort={setSort}
                    />
                    <TableSortHeader
                      label="Rôle"
                      sortKey="role"
                      sort={sort}
                      onSort={setSort}
                    />
                    <TableHead className="text-right">Actions</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {pageRows.map((user) => (
                    <TableRow key={user.userId}>
                      <TableCell className="font-medium">{user.name}</TableCell>
                      <TableCell>@{user.username}</TableCell>
                      <TableCell>
                        <Badge variant={user.role[0]?.roleName === "Admin" ? "default" : "secondary"}>
                          {user.role[0]?.roleName === "Admin" ? "Administrateur" : "Adhérent"}
                        </Badge>
                      </TableCell>
                      <TableCell className="text-right">
                        <div className="flex justify-end gap-1">
                          <Button variant="ghost" size="icon-sm" onClick={() => openDetail(user)}>
                            <EyeIcon />
                            <span className="sr-only">Détail</span>
                          </Button>
                          <Button variant="ghost" size="icon-sm" onClick={() => openEdit(user)}>
                            <PencilIcon />
                            <span className="sr-only">Modifier</span>
                          </Button>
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
              Aucun utilisateur ne correspond à votre recherche.
            </p>
          )}
        </CardContent>
      </Card>

      <UserFormDialog />
      <UserDetailDialog />
    </div>
  );
}