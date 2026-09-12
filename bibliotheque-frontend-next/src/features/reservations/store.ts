"use client";

import { create } from "zustand";
import type { Reservation } from "@/features/reservations/types";
import {
  createTableSlice,
  type TableSliceState,
} from "@/core/lib/table";

export type ReservationSortKey =
  | "livreNom"
  | "adherentNom"
  | "dateReservation"
  | "dateExpiration"
  | "statut";

interface ReservationsState extends TableSliceState<ReservationSortKey> {
  /** Filtre par statut (optionnel). */
  statutFilter: string;
  setStatutFilter: (value: string) => void;

  /** Dialog création. */
  formOpen: boolean;
  openCreate: () => void;
  closeForm: () => void;

  /** Annulation (PATCH) — ciblée. */
  cancelTarget: Reservation | null;
  requestCancel: (reservation: Reservation) => void;
  cancelCancel: () => void;

  /** Suppression définitive — ciblée. */
  deleteTarget: Reservation | null;
  requestDelete: (reservation: Reservation) => void;
  cancelDelete: () => void;
}

export const useReservationsStore = create<ReservationsState>((set) => ({
  ...createTableSlice<ReservationSortKey>({ pageSize: 8 })(set),

  statutFilter: "ALL",
  setStatutFilter: (statutFilter) => set({ statutFilter, page: 1 }),

  formOpen: false,
  openCreate: () => set({ formOpen: true }),
  closeForm: () => set({ formOpen: false }),

  cancelTarget: null,
  requestCancel: (reservation) => set({ cancelTarget: reservation }),
  cancelCancel: () => set({ cancelTarget: null }),

  deleteTarget: null,
  requestDelete: (reservation) => set({ deleteTarget: reservation }),
  cancelDelete: () => set({ deleteTarget: null }),
}));