import { Injectable } from '@angular/core';
import { BehaviorSubject } from 'rxjs';

type Language = 'fr' | 'en';

@Injectable({ providedIn: 'root' })
export class LanguageService {
  private current: Language = localStorage.getItem('language') === 'en' ? 'en' : 'fr';
  private readonly languageSubject = new BehaviorSubject<Language>(this.current);
  readonly languageChanges = this.languageSubject.asObservable();

  private readonly texts: { [key: string]: { fr: string; en: string } } = {
    'app.title': { fr: 'Gestion de bibliothèque', en: 'Library management' },
    'nav.home': { fr: 'Accueil', en: 'Home' }, 'nav.books': { fr: 'Livres', en: 'Books' },
    'nav.addBook': { fr: 'Ajouter un livre', en: 'Add a book' }, 'nav.members': { fr: 'Adhérents', en: 'Members' },
    'nav.addMember': { fr: 'Ajouter un adhérent', en: 'Add a member' }, 'nav.reservations': { fr: 'Réservations', en: 'Reservations' },
    'nav.borrow': { fr: 'Emprunter', en: 'Borrow' }, 'nav.returns': { fr: 'Retours', en: 'Returns' },
    'nav.navigation': { fr: 'Navigation', en: 'Navigation' }, 'auth.login': { fr: 'Connexion', en: 'Sign in' },
    'auth.logout': { fr: 'Déconnexion', en: 'Sign out' }, 'auth.connected': { fr: 'Connecté', en: 'Signed in' },
    'books.title': { fr: 'Liste des livres', en: 'Book list' }, 'books.id': { fr: 'ID livre', en: 'Book ID' },
    'books.name': { fr: 'Titre', en: 'Name' }, 'books.author': { fr: 'Auteur', en: 'Author' },
    'books.genre': { fr: 'Genre', en: 'Genre' }, 'books.copies': { fr: 'Exemplaires disponibles', en: 'Available copies' },
    'common.actions': { fr: 'Actions', en: 'Actions' }, 'common.view': { fr: 'Voir', en: 'View' },
    'common.edit': { fr: 'Modifier', en: 'Edit' }, 'common.delete': { fr: 'Supprimer', en: 'Delete' },
    'book.add': { fr: 'Ajouter un livre', en: 'Add a book' }, 'book.edit': { fr: 'Modifier le livre', en: 'Edit book' },
    'common.submit': { fr: 'Enregistrer', en: 'Save' }, 'common.none': { fr: 'Aucun résultat.', en: 'No results.' },
    'user.list': { fr: 'Liste des adhérents', en: 'Member list' },
    'user.add': { fr: 'Ajouter un adhérent', en: 'Add a member' }, 'user.edit': { fr: 'Modifier l’adhérent', en: 'Edit member' },
    'user.name': { fr: 'Nom', en: 'Name' }, 'user.username': { fr: 'Nom d’utilisateur', en: 'Username' },
    'user.password': { fr: 'Mot de passe', en: 'Password' }, 'user.role': { fr: 'Rôle', en: 'Role' },
    'user.id': { fr: 'ID adhérent', en: 'Member ID' }, 'user.history': { fr: 'Historique', en: 'View history' },
    'user.editAction': { fr: 'Modifier', en: 'Edit user' }, 'user.noRole': { fr: 'Aucun rôle', en: 'No role' },
    'user.loadError': { fr: 'Impossible de charger les adhérents.', en: 'Unable to load members.' },
    'login.welcome': { fr: 'Bon retour', en: 'Welcome back' }, 'login.text': { fr: 'Connectez-vous à votre espace bibliothèque.', en: 'Sign in to your library space.' },
    'reservation.title': { fr: 'Gestion des réservations', en: 'Reservation management' }, 'reservation.new': { fr: 'Nouvelle réservation', en: 'New reservation' },
    'reservation.list': { fr: 'Liste des réservations', en: 'Reservation list' }, 'reservation.book': { fr: 'Livre', en: 'Book' },
    'reservation.member': { fr: 'Adhérent', en: 'Member' }, 'reservation.status': { fr: 'Statut', en: 'Status' },
    'reservation.date': { fr: 'Date de réservation', en: 'Reservation date' }, 'reservation.expiry': { fr: 'Date d’expiration', en: 'Expiry date' },
    'reservation.all': { fr: 'Tous les statuts', en: 'All statuses' }, 'reservation.chooseBook': { fr: 'Choisir un livre', en: 'Choose a book' },
    'reservation.chooseMember': { fr: 'Choisir un adhérent', en: 'Choose a member' },     'reservation.create': { fr: 'Créer la réservation', en: 'Create reservation' },
    'reservation.cancel': { fr: 'Annuler', en: 'Cancel' },
    'reservation.success': { fr: 'Réservation créée avec succès.', en: 'Reservation created successfully.' },
    'reservation.loading': { fr: 'Chargement des réservations…', en: 'Loading reservations…' },
    'reservation.retry': { fr: 'Réessayer', en: 'Try again' },
    'reservation.empty': { fr: 'Aucune réservation.', en: 'No reservations.' },
    'reservation.status.pending': { fr: 'En attente', en: 'Pending' },
    'reservation.status.available': { fr: 'Disponible', en: 'Available' },
    'reservation.status.cancelled': { fr: 'Annulée', en: 'Cancelled' },
    'reservation.status.expired': { fr: 'Expirée', en: 'Expired' },
    'reservation.status.honoured': { fr: 'Honorée', en: 'Honoured' },
    'home.eyebrow': { fr: 'Votre bibliothèque, simplement', en: 'Your library, simply' },
    'home.title': { fr: 'Tout votre univers de lecture au même endroit.', en: 'Your entire reading world in one place.' },
    'home.text': { fr: 'Gérez les livres, les adhérents, les emprunts et les réservations depuis un espace clair et agréable.', en: 'Manage books, members, loans and reservations from one clear, pleasant space.' },
    'home.books': { fr: 'Livres', en: 'Books' }, 'home.booksText': { fr: 'Organisez votre catalogue et les exemplaires disponibles.', en: 'Organize your catalogue and available copies.' },
    'home.members': { fr: 'Adhérents', en: 'Members' }, 'home.membersText': { fr: 'Gardez une vue simple sur les utilisateurs de la bibliothèque.', en: 'Keep a clear view of library users.' },
    'home.reservations': { fr: 'Réservations', en: 'Reservations' }, 'home.reservationsText': { fr: 'Suivez les demandes en attente et les expirations.', en: 'Track pending requests and expirations.' }
  };

  get language(): Language { return this.current; }
  toggle(): void {
    this.setLanguage(this.current === 'fr' ? 'en' : 'fr');
  }

  setLanguage(language: Language): void {
    if (this.current === language) return;
    this.current = language;
    localStorage.setItem('language', language);
    this.languageSubject.next(language);
  }
  translate(key: string): string { return this.texts[key] ? this.texts[key][this.current] : key; }
}
