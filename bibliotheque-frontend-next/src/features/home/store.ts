"use client";

import { create } from "zustand";

interface HomeState {
  /** Petit état local (ex. message affiché) — extensible plus tard. */
  announcement: string | null;
  setAnnouncement: (value: string | null) => void;
}

export const useHomeStore = create<HomeState>((set) => ({
  announcement: null,
  setAnnouncement: (announcement) => set({ announcement }),
}));