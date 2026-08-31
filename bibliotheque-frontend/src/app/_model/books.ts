/**
 * Un livre du catalogue.
 *
 * Les valeurs par defaut servent aux formulaires : `new Books()` doit produire
 * un objet dont tous les champs sont liables par `[(ngModel)]`. `noOfCopies`
 * est laisse a null plutot qu'a zero — le champ doit apparaitre vide a la
 * creation, et non pre-rempli d'une valeur que l'utilisateur n'a pas choisie.
 */
export class Books {
    bookId!: number;
    bookName = '';
    bookAuthor = '';
    bookGenre = '';
    noOfCopies: number | null = null;
}
