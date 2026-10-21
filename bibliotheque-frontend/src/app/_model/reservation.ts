// Reflete le ReservationResponseDTO renvoye par le backend.
// Le champ id est toujours present ; les autres aussi, sauf en cas d'erreur
// (auquel cas c'est directement un HttpErrorResponse qui est recu, pas ce modele).
export class Reservation {
    id: number;
    livreId: number;
    livreNom: string;
    adherentId: number;
    adherentNom: string;
    dateReservation: Date;
    dateExpiration: Date;
    statut: string;
}
 
// Reflete le ReservationCreateDTO attendu par le backend en entree.
// Le client n'envoie QUE ces deux identifiants : tout le reste (dates, statut)
// est determine cote serveur.
export class ReservationCreate {
    livreId: number | null = null;
    adherentId: number | null = null;
}
