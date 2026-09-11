/**
 * Modèles de l'API — miroir exact du contrat JSON du backend Spring Boot.
 *
 * Particularités connues du backend à respecter :
 * - Les dates des emprunts (Borrow) arrivent sous forme de chaînes "dd-MM-yyyy"
 *   (JsonDataSerializer) : ce ne sont PAS des timestamps.
 * - Les dates de réservation (Reservation) arrivent en millisecondes epoch.
 * - GET /admin/users renvoie aussi le hash bcrypt (password) : à ignorer côté UI.
 */

// ───────────────────────── Auth & utilisateurs ─────────────────────────

export type RoleName = "Admin" | "User";

export interface Role {
  /** Généré côté serveur — optionnel pour la création (l'API lit seulement `roleName`). */
  roleId?: number;
  roleName: RoleName;
}

export interface User {
  userId: number;
  username: string;
  name: string;
  /** Présent dans les réponses backend (hash bcrypt) mais jamais à afficher. */
  password?: string;
  role: Role[];
}

export interface LoginPayload {
  username: string;
  password: string;
}

export interface AuthResponse {
  user: User;
  jwtToken: string;
}

/** Corps attendu pour POST /admin/users (ajout par un admin). */
export type CreateUserPayload = Omit<User, "userId">;

// ───────────────────────── Livres ─────────────────────────

export interface Book {
  bookId: number;
  bookName: string;
  bookAuthor: string;
  bookGenre: string;
  noOfCopies: number;
}

/** Corps de création/mise à jour d'un livre (l'id vient de l'URL). */
export type BookPayload = Omit<Book, "bookId">;

// ───────────────────────── Emprunts ─────────────────────────

export interface Borrow {
  borrowId: number;
  bookId: number;
  userId: number;
  /** Chaîne "dd-MM-yyyy" — fournie par le backend. */
  issueDate: string | null;
  /** Chaîne "dd-MM-yyyy" — null tant que le livre n'est pas rendu. */
  returnDate: string | null;
  /** Chaîne "dd-MM-yyyy". */
  dueDate: string | null;
}

/** Corps pour POST /borrow — les dates sont calculées côté serveur. */
export interface CreateBorrowPayload {
  bookId: number;
  userId: number;
}

/** Corps pour PUT /borrow (retour d'un livre). */
export type ReturnBorrowPayload = Pick<Borrow, "borrowId">;

// ───────────────────────── Réservations ─────────────────────────

export const RESERVATION_STATUTS = [
  "EN_ATTENTE",
  "DISPONIBLE",
  "ANNULEE",
  "EXPIREE",
  "HONOREE",
] as const;

export type ReservationStatut = (typeof RESERVATION_STATUTS)[number];

export interface ReservationRequest {
  livreId: number;
  adherentId: number;
}

export interface Reservation {
  id: number;
  livreId: number;
  livreNom: string;
  adherentId: number;
  adherentNom: string;
  /** Millisecondes epoch. */
  dateReservation: number;
  /** Millisecondes epoch. */
  dateExpiration: number;
  statut: ReservationStatut;
}

export interface ReservationFilters {
  statut?: ReservationStatut;
  adherentId?: number;
}
