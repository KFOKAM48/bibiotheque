/**
 * Helpers de formatage des dates du backend.
 * - Emprunts : chaînes "dd-MM-yyyy" (JsonDataSerializer)
 * - Réservations : millisecondes epoch
 */

/** Convertit "dd-MM-yyyy" en Date (heure locale, sans décalage). */
export function parseDdMmYyyy(value: string | null | undefined): Date | null {
  if (!value) return null;
  const match = /^(\d{2})-(\d{2})-(\d{4})$/.exec(value);
  if (!match) return null;
  const [, day, month, year] = match;
  const date = new Date(Number(year), Number(month) - 1, Number(day));
  return Number.isNaN(date.getTime()) ? null : date;
}

/** Affiche une date "dd-MM-yyyy" en format français lisible. */
export function formatBorrowDate(
  value: string | null | undefined,
  fallback = "-",
): string {
  const date = parseDdMmYyyy(value);
  return date ? date.toLocaleDateString("fr-FR") : fallback;
}

/** Formate un timestamp epoch (ms) en date française. */
export function formatEpochMs(value: number | null | undefined, fallback = "-"): string {
  if (value == null || Number.isNaN(value)) return fallback;
  return new Date(value).toLocaleDateString("fr-FR");
}

/** Formate un timestamp epoch (ms) avec heure. */
export function formatEpochMsDateTime(
  value: number | null | undefined,
  fallback = "-",
): string {
  if (value == null || Number.isNaN(value)) return fallback;
  return new Date(value).toLocaleDateString("fr-FR", {
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
}