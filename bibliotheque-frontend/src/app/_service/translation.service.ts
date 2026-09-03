import { Injectable } from '@angular/core';
import { BehaviorSubject } from 'rxjs';

type Lang = 'fr' | 'en';

const TRANSLATIONS: Record<Lang, Record<string, string>> = {
  fr: {
    // Nav
    'nav.books': 'Livres',
    'nav.add': 'Ajouter',
    'nav.users': 'Utilisateurs',
    'nav.register': 'Inscrire',
    'nav.reservations': 'Réservations',
    'nav.borrow': 'Emprunter',
    'nav.return': 'Retourner',
    'nav.login': 'Connexion',
    'nav.logout': 'Déconnexion',

    // Home
    'home.title': 'Bibliothèque Digitale',
    'home.subtitle': 'Gérez vos livres, emprunts et réservations en toute simplicité. Un système moderne pour une gestion efficace.',
    'home.login': 'Connexion',
    'home.catalogue': 'Catalogue',
    'home.catalogue.desc': 'Parcourez et gérez l\'ensemble de la collection de livres',
    'home.borrow': 'Emprunts',
    'home.borrow.desc': 'Empruntez et retournez vos livres facilement',
    'home.reservations': 'Réservations',
    'home.reservations.desc': 'Réservez vos livres à l\'avance pour ne rien manquer',

    // Login
    'login.title': 'Connexion',
    'login.subtitle': 'Accédez à votre espace Bibliothèque',
    'login.username': 'Nom d\'utilisateur',
    'login.username.placeholder': 'Entrez votre nom d\'utilisateur',
    'login.username.help': 'Identifiant fourni par l\'administrateur',
    'login.password': 'Mot de passe',
    'login.password.placeholder': 'Entrez votre mot de passe',
    'login.submit': 'Se connecter',

    // Books
    'books.title': 'Catalogue des livres',
    'books.subtitle': 'Gérez l\'ensemble de la collection de la bibliothèque',
    'books.id': 'ID',
    'books.name': 'Titre',
    'books.author': 'Auteur',
    'books.genre': 'Genre',
    'books.copies': 'Exemplaires',
    'books.actions': 'Actions',
    'books.details': 'Voir les détails',
    'books.edit': 'Modifier',
    'books.delete': 'Supprimer',

    // Create Book
    'book.create.title': 'Ajouter un livre',
    'book.name': 'Titre du livre',
    'book.name.placeholder': 'Entrez le titre du livre',
    'book.author': 'Auteur',
    'book.author.placeholder': 'Entrez le nom de l\'auteur',
    'book.genre': 'Genre',
    'book.genre.placeholder': 'Entrez le genre littéraire',
    'book.copies.label': 'Nombre d\'emplaires',
    'book.copies.placeholder': 'Entrez le nombre d\'emplaires',
    'book.save': 'Enregistrer',
    'book.back': 'Retour',

    // Edit Book
    'book.edit.title': 'Modifier le livre',

    // Users
    'users.title': 'Utilisateurs',
    'users.subtitle': 'Gestion des comptes utilisateurs de la bibliothèque',
    'users.id': 'ID',
    'users.name': 'Nom',
    'users.username': 'Nom d\'utilisateur',
    'users.role': 'Rôle',
    'users.actions': 'Actions',
    'users.history': 'Historique',
    'users.edit': 'Modifier',
    'users.admin': 'Administrateur',
    'users.user': 'Utilisateur',

    // Register User
    'user.register.title': 'Inscrire un utilisateur',
    'user.name': 'Nom complet',
    'user.name.placeholder': 'Entrez le nom complet',
    'user.username': 'Nom d\'utilisateur',
    'user.username.placeholder': 'Entrez le nom d\'utilisateur',
    'user.password': 'Mot de passe',
    'user.password.placeholder': 'Entrez le mot de passe',
    'user.role': 'Rôle',

    // Edit User
    'user.edit.title': 'Modifier l\'utilisateur',

    // Borrow
    'borrow.title': 'Livres disponibles',
    'borrow.subtitle': 'Sélectionnez un livre pour l\'emprunter',
    'borrow.action': 'Action',
    'borrow.btn': 'Emprunter',

    // Return
    'return.title': 'Livres à retourner',
    'return.subtitle': 'Retournez vos emprunts en cours',
    'return.id': 'ID Emprunt',
    'return.bookId': 'ID Livre',
    'return.issueDate': 'Date d\'emprunt',
    'return.returnDate': 'Date de retour',
    'return.dueDate': 'Date limite',
    'return.notReturned': 'Non retourné',
    'return.btn': 'Retourner',
    'return.done': 'Retourné',

    // Reservations
    'reservations.title': 'Gestion des réservations',
    'reservations.subtitle': 'Créez et gérez les réservations de livres',
    'reservations.create.title': 'Créer une réservation',
    'reservations.book': 'Livre',
    'reservations.book.placeholder': '-- Sélectionner un livre --',
    'reservations.member': 'Adhérent',
    'reservations.member.placeholder': '-- Sélectionner un adhérent --',
    'reservations.create.btn': 'Créer la réservation',
    'reservations.filter': 'Filtrer par statut :',
    'reservations.filter.all': 'Tous',
    'reservations.bookCol': 'Livre',
    'reservations.memberCol': 'Adhérent',
    'reservations.status': 'Statut',
    'reservations.dateRes': 'Date de réservation',
    'reservations.dateExp': 'Date d\'expiration',
    'reservations.actions': 'Actions',
    'reservations.cancel': 'Annuler',
    'reservations.cancel.error': 'Erreur d\'annulation :',
    'reservations.empty': 'Aucune réservation enregistrée',
    'reservations.noMatch': 'Aucune réservation avec le statut',
    'reservations.status.enAttente': 'En attente',
    'reservations.status.disponible': 'Disponible',
    'reservations.status.annulee': 'Annulée',
    'reservations.status.expiree': 'Expirée',
    'reservations.status.honoree': 'Honorée',
    'reservations.loading': 'Chargement des réservations...',
    'reservations.retry': 'Réessayer',
    'reservations.error': 'Erreur :',

    // History
    'history.title': 'Historique d\'emprunt',
    'history.userId': 'ID Utilisateur',
    'history.issueDate': 'Date d\'emprunt',
    'history.returnDate': 'Date de retour',
    'history.status': 'Statut',
    'history.returned': 'Retourné',
    'history.inProgress': 'En cours',

    // Forbidden
    'forbidden.title': 'Accès refusé',
    'forbidden.desc': 'Vous n\'avez pas les permissions nécessaires pour accéder à cette page.',
    'forbidden.home': 'Retour à l\'accueil',

    // Errors (messages d'erreur HTTP)
    'errors.serverUnreachable': "Impossible de contacter le serveur. Vérifiez qu'il est bien démarré, puis réessayez.",
    'errors.retry': 'Réessayer',
    'errors.loadBooks': 'Impossible de charger la liste des livres.',
    'errors.deleteBook': 'Impossible de supprimer le livre.',
    'errors.loadBook': 'Impossible de charger le livre.',
    'errors.loadUsers': 'Impossible de charger la liste des utilisateurs.',
    'errors.loadUser': 'Impossible de charger l\'utilisateur.',
    'errors.loadHistory': 'Impossible de charger l\'historique.',
    'errors.createBook': 'Impossible d\'enregistrer le livre.',
    'errors.updateBook': 'Impossible de mettre à jour le livre.',
    'errors.createUser': 'Impossible d\'inscrire l\'utilisateur.',
    'errors.updateUser': 'Impossible de mettre à jour l\'utilisateur.',
    'errors.borrowBook': "Impossible d'emprunter ce livre.",
    'errors.returnBook': "Impossible de retourner ce livre.",
    'errors.login': 'Erreur lors de la connexion. Veuillez réessayer.',
    'errors.loginBadCredentials': 'Nom d\'utilisateur ou mot de passe incorrect.',
    'errors.loginDisabled': 'Ce compte est désactivé.',

    // Common
    'common.save': 'Enregistrer',
    'common.back': 'Retour',
    'common.loading': 'Chargement...',
    'common.empty': 'Aucune donnée',
  },

  en: {
    // Nav
    'nav.books': 'Books',
    'nav.add': 'Add',
    'nav.users': 'Users',
    'nav.register': 'Register',
    'nav.reservations': 'Reservations',
    'nav.borrow': 'Borrow',
    'nav.return': 'Return',
    'nav.login': 'Login',
    'nav.logout': 'Logout',

    // Home
    'home.title': 'Digital Library',
    'home.subtitle': 'Manage your books, loans and reservations with ease. A modern system for efficient management.',
    'home.login': 'Login',
    'home.catalogue': 'Catalogue',
    'home.catalogue.desc': 'Browse and manage the entire book collection',
    'home.borrow': 'Loans',
    'home.borrow.desc': 'Borrow and return your books easily',
    'home.reservations': 'Reservations',
    'home.reservations.desc': 'Reserve your books in advance to never miss out',

    // Login
    'login.title': 'Login',
    'login.subtitle': 'Access your Library account',
    'login.username': 'Username',
    'login.username.placeholder': 'Enter your username',
    'login.username.help': 'Credentials provided by the administrator',
    'login.password': 'Password',
    'login.password.placeholder': 'Enter your password',
    'login.submit': 'Sign in',

    // Books
    'books.title': 'Book Catalogue',
    'books.subtitle': 'Manage the entire library collection',
    'books.id': 'ID',
    'books.name': 'Title',
    'books.author': 'Author',
    'books.genre': 'Genre',
    'books.copies': 'Copies',
    'books.actions': 'Actions',
    'books.details': 'View details',
    'books.edit': 'Edit',
    'books.delete': 'Delete',

    // Create Book
    'book.create.title': 'Add a book',
    'book.name': 'Book title',
    'book.name.placeholder': 'Enter the book title',
    'book.author': 'Author',
    'book.author.placeholder': 'Enter the author name',
    'book.genre': 'Genre',
    'book.genre.placeholder': 'Enter the literary genre',
    'book.copies.label': 'Number of copies',
    'book.copies.placeholder': 'Enter the number of copies',
    'book.save': 'Save',
    'book.back': 'Back',

    // Edit Book
    'book.edit.title': 'Edit book',

    // Users
    'users.title': 'Users',
    'users.subtitle': 'Library user account management',
    'users.id': 'ID',
    'users.name': 'Name',
    'users.username': 'Username',
    'users.role': 'Role',
    'users.actions': 'Actions',
    'users.history': 'History',
    'users.edit': 'Edit',
    'users.admin': 'Administrator',
    'users.user': 'User',

    // Register User
    'user.register.title': 'Register a user',
    'user.name': 'Full name',
    'user.name.placeholder': 'Enter full name',
    'user.username': 'Username',
    'user.username.placeholder': 'Enter username',
    'user.password': 'Password',
    'user.password.placeholder': 'Enter password',
    'user.role': 'Role',

    // Edit User
    'user.edit.title': 'Edit user',

    // Borrow
    'borrow.title': 'Available books',
    'borrow.subtitle': 'Select a book to borrow',
    'borrow.action': 'Action',
    'borrow.btn': 'Borrow',

    // Return
    'return.title': 'Books to return',
    'return.subtitle': 'Return your current loans',
    'return.id': 'Loan ID',
    'return.bookId': 'Book ID',
    'return.issueDate': 'Issue date',
    'return.returnDate': 'Return date',
    'return.dueDate': 'Due date',
    'return.notReturned': 'Not returned',
    'return.btn': 'Return',
    'return.done': 'Returned',

    // Reservations
    'reservations.title': 'Reservation Management',
    'reservations.subtitle': 'Create and manage book reservations',
    'reservations.create.title': 'Create a reservation',
    'reservations.book': 'Book',
    'reservations.book.placeholder': '-- Select a book --',
    'reservations.member': 'Member',
    'reservations.member.placeholder': '-- Select a member --',
    'reservations.create.btn': 'Create reservation',
    'reservations.filter': 'Filter by status:',
    'reservations.filter.all': 'All',
    'reservations.bookCol': 'Book',
    'reservations.memberCol': 'Member',
    'reservations.status': 'Status',
    'reservations.dateRes': 'Reservation date',
    'reservations.dateExp': 'Expiration date',
    'reservations.actions': 'Actions',
    'reservations.cancel': 'Cancel',
    'reservations.cancel.error': 'Cancellation error:',
    'reservations.empty': 'No reservations registered',
    'reservations.noMatch': 'No reservations with status',
    'reservations.status.enAttente': 'Pending',
    'reservations.status.disponible': 'Available',
    'reservations.status.annulee': 'Cancelled',
    'reservations.status.expiree': 'Expired',
    'reservations.status.honoree': 'Fulfilled',
    'reservations.loading': 'Loading reservations...',
    'reservations.retry': 'Retry',
    'reservations.error': 'Error:',

    // History
    'history.title': 'Loan history',
    'history.userId': 'User ID',
    'history.issueDate': 'Issue date',
    'history.returnDate': 'Return date',
    'history.status': 'Status',
    'history.returned': 'Returned',
    'history.inProgress': 'In progress',

    // Forbidden
    'forbidden.title': 'Access denied',
    'forbidden.desc': 'You do not have the necessary permissions to access this page.',
    'forbidden.home': 'Back to home',

    // Errors (HTTP error messages)
    'errors.serverUnreachable': 'Cannot reach the server. Make sure it is running, then try again.',
    'errors.retry': 'Retry',
    'errors.loadBooks': 'Unable to load the book list.',
    'errors.deleteBook': 'Unable to delete the book.',
    'errors.loadBook': 'Unable to load the book.',
    'errors.loadUsers': 'Unable to load the user list.',
    'errors.loadUser': 'Unable to load the user.',
    'errors.loadHistory': 'Unable to load the history.',
    'errors.createBook': 'Unable to save the book.',
    'errors.updateBook': 'Unable to update the book.',
    'errors.createUser': 'Unable to register the user.',
    'errors.updateUser': 'Unable to update the user.',
    'errors.borrowBook': 'Unable to borrow this book.',
    'errors.returnBook': 'Unable to return this book.',
    'errors.login': 'Login failed. Please try again.',
    'errors.loginBadCredentials': 'Incorrect username or password.',
    'errors.loginDisabled': 'This account is disabled.',

    // Common
    'common.save': 'Save',
    'common.back': 'Back',
    'common.loading': 'Loading...',
    'common.empty': 'No data',
  }
};

@Injectable({ providedIn: 'root' })
export class TranslationService {
  private readonly STORAGE_KEY = 'biblio-lang';
  private langSubject = new BehaviorSubject<Lang>(this.getSavedLang());
  lang$ = this.langSubject.asObservable();

  constructor() {
    this.applyLang();
  }

  private getSavedLang(): Lang {
    const saved = localStorage.getItem(this.STORAGE_KEY);
    return (saved === 'en' || saved === 'fr') ? saved : 'fr';
  }

  private applyLang(): void {
    document.documentElement.setAttribute('lang', this.langSubject.value);
  }

  toggleLang(): void {
    const next: Lang = this.langSubject.value === 'fr' ? 'en' : 'fr';
    localStorage.setItem(this.STORAGE_KEY, next);
    this.langSubject.next(next);
    this.applyLang();
  }

  t(key: string): string {
    const lang = this.langSubject.value;
    return TRANSLATIONS[lang]?.[key] || TRANSLATIONS['fr']?.[key] || key;
  }

  get currentLang(): Lang {
    return this.langSubject.value;
  }

  isFrench(): boolean {
    return this.langSubject.value === 'fr';
  }
}
