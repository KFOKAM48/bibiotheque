"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";

import { reservationsApi } from "@/features/reservations/api";
import type { ReservationFormValues } from "@/features/reservations/types";
import { isApiError } from "@/core/http";
import { BOOKS_QUERY_KEY } from "@/features/books/hooks";

export const RESERVATIONS_QUERY_KEY = ["reservations"];

function errorMessage(error: unknown): string {
  return isApiError(error) ? error.message : "Une erreur inattendue est survenue.";
}

export function useReservations(filters?: { statut?: string; adherentId?: number }) {
  const statut = filters?.statut && filters.statut !== "ALL" ? filters.statut : undefined;
  return useQuery({
    queryKey: [RESERVATIONS_QUERY_KEY[0], statut ?? "ALL", filters?.adherentId],
    queryFn: () =>
      reservationsApi.list({
        statut: statut as "EN_ATTENTE" | "DISPONIBLE" | "ANNULEE" | "EXPIREE" | "HONOREE" | undefined,
        adherentId: filters?.adherentId,
      }),
  });
}

export function useCreateReservation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (values: ReservationFormValues) =>
      reservationsApi.create({
        livreId: values.livreId,
        adherentId: values.adherentId ?? 0,
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: RESERVATIONS_QUERY_KEY });
      queryClient.invalidateQueries({ queryKey: BOOKS_QUERY_KEY });
      toast.success("Réservation créée.");
    },
    onError: (error) => toast.error(errorMessage(error)),
  });
}

export function useCancelReservation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (id: number) => reservationsApi.annuler(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: RESERVATIONS_QUERY_KEY });
      toast.success("Réservation annulée.");
    },
    onError: (error) => toast.error(errorMessage(error)),
  });
}

export function useDeleteReservation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (id: number) => reservationsApi.remove(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: RESERVATIONS_QUERY_KEY });
      toast.success("Réservation supprimée.");
    },
    onError: (error) => toast.error(errorMessage(error)),
  });
}