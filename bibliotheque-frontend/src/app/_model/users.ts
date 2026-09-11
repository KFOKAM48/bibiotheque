export class Users {
    userId: number;
    username: string;
    name: string;
    password: string;
    // Le back renvoie un tableau de rôles ; on ne le laisse jamais indéfini,
    // sinon les liaisons de formulaire lèvent une erreur à chaque détection de changement.
    role: any[] = [];
}
