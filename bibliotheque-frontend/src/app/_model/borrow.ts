/**
 * Un emprunt, tel que l'API le publie (BorrowResponse) et l'attend.
 *
 * `bookName`, `userName` et `enRetard` sont fournis par le serveur : sans eux,
 * afficher une liste d'emprunts imposait une requete par ligne pour retrouver
 * le titre et le nom. Ils sont optionnels ici parce que le meme type sert aussi
 * de corps de requete a l'aller, ou seuls les identifiants comptent.
 */
export class Borrow {
    borrowId!: number;
    bookId!: number;
    userId!: number;
    bookName?: string;
    userName?: string;
    issueDate?: string;
    returnDate?: string | null;
    dueDate?: string;
    enRetard?: boolean;
}
