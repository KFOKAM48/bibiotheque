"use client";

import { create } from "zustand";
import type { BorrowViewRow } from "@/features/borrow/types";

interface BorrowState {
  /** Onglet actif : "borrow" (emprunter) ou "return" (rendre). */
  tab: "borrow" | "return";
  setTab: (tab: "borrow" | "return") => void;

  /** Emprunt à rendre (confirmation) — enrichi des noms pour l'affichage. */
  returnTarget: BorrowViewRow | null;
  requestReturn: (borrow: BorrowViewRow) => void;
  cancelReturn: () => void;
}

export const useBorrowStore = create<BorrowState>((set) => ({
  tab: "borrow",
  setTab: (tab) => set({ tab }),

  returnTarget: null,
  requestReturn: (borrow) => set({ returnTarget: borrow }),
  cancelReturn: () => set({ returnTarget: null }),
}));