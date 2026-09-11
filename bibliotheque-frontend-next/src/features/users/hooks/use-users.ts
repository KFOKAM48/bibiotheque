"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";

import { usersApi } from "@/features/users/api";
import type { UserFormValues } from "@/features/users/types";
import type { RoleName } from "@/core/types/api";
import { isApiError } from "@/core/http";

export const USERS_QUERY_KEY = ["users"];

function errorMessage(error: unknown): string {
  return isApiError(error) ? error.message : "Une erreur inattendue est survenue.";
}

export function useUsers(search = "") {
  const query = useQuery({
    queryKey: USERS_QUERY_KEY,
    queryFn: usersApi.list,
  });

  const filtered = (query.data ?? []).filter(
    (user) =>
      user.name.toLowerCase().includes(search.toLowerCase()) ||
      user.username.toLowerCase().includes(search.toLowerCase()),
  );

  return { ...query, data: filtered };
}

export function useUserBorrows(userId: number | null) {
  return useQuery({
    queryKey: ["borrow", "user", userId],
    queryFn: () =>
      import("@/features/borrow/api").then(({ borrowApi }) =>
        borrowApi.byUser(userId!),
      ),
    enabled: userId !== null,
  });
}

type CreateUserInput = {
  name: string;
  username: string;
  password: string;
  role: RoleName;
};

type UpdateUserInput = {
  name: string;
  username: string;
  role: RoleName;
};

export function useCreateUser() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (values: CreateUserInput) =>
      usersApi.create({
        name: values.name,
        username: values.username,
        password: values.password,
        role: [{ roleName: values.role }],
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: USERS_QUERY_KEY });
      toast.success("Utilisateur créé.");
    },
    onError: (error) => toast.error(errorMessage(error)),
  });
}

export function useUpdateUser() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ userId, values }: { userId: number; values: UpdateUserInput }) =>
      usersApi.update(userId, {
        name: values.name,
        username: values.username,
        role: [{ roleName: values.role }],
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: USERS_QUERY_KEY });
      toast.success("Utilisateur mis à jour.");
    },
    onError: (error) => toast.error(errorMessage(error)),
  });
}

export type { UserFormValues };