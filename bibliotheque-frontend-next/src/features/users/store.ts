"use client";

import { create } from "zustand";
import type { User } from "@/features/users/types";
import {
  createTableSlice,
  type TableSliceState,
} from "@/core/lib/table";

export type UserSortKey = "name" | "username" | "role";

interface UsersState extends TableSliceState<UserSortKey> {
  search: string;
  setSearch: (value: string) => void;

  formOpen: boolean;
  editingUser: User | null;
  openCreate: () => void;
  openEdit: (user: User) => void;
  closeForm: () => void;

  detailTarget: User | null;
  openDetail: (user: User) => void;
  closeDetail: () => void;
}

export const useUsersStore = create<UsersState>((set) => ({
  ...createTableSlice<UserSortKey>({ pageSize: 8 })(set),

  search: "",
  setSearch: (search) => set({ search, page: 1 }),

  formOpen: false,
  editingUser: null,
  openCreate: () => set({ formOpen: true, editingUser: null }),
  openEdit: (user) => set({ formOpen: true, editingUser: user }),
  closeForm: () => set({ formOpen: false, editingUser: null }),

  detailTarget: null,
  openDetail: (user) => set({ detailTarget: user }),
  closeDetail: () => set({ detailTarget: null }),
}));