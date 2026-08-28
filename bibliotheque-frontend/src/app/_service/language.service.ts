import { Injectable } from '@angular/core';

type Language = 'fr' | 'en';

@Injectable({ providedIn: 'root' })
export class LanguageService {
  private current: Language = (localStorage.getItem('language') as Language) || 'fr';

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
    'common.submit': { fr: 'Enregistrer', en: 'Save' }, 'user.list': { fr: 'Liste des adhérents', en: 'Member list' },
    'user.add': { fr: 'Ajouter un adhérent', en: 'Add a member' }, 'user.edit': { fr: 'Modifier l’adhérent', en: 'Edit member' },
    'user.name': { fr: 'Nom', en: 'Name' }, 'user.username': { fr: 'Nom d’utilisateur', en: 'Username' },
    'user.password': { fr: 'Mot de passe', en: 'Password' }, 'user.role': { fr: 'Rôle', en: 'Role' },
    'login.welcome': { fr: 'Bon retour', en: 'Welcome back' }, 'login.text': { fr: 'Connectez-vous à votre espace bibliothèque.', en: 'Sign in to your library space.' },
    'reservation.title': { fr: 'Gestion des réservations', en: 'Reservation management' }, 'reservation.new': { fr: 'Nouvelle réservation', en: 'New reservation' },
    'reservation.list': { fr: 'Liste des réservations', en: 'Reservation list' }, 'reservation.book': { fr: 'Livre', en: 'Book' },
    'reservation.member': { fr: 'Adhérent', en: 'Member' }, 'reservation.status': { fr: 'Statut', en: 'Status' },
    'reservation.date': { fr: 'Date de réservation', en: 'Reservation date' }, 'reservation.expiry': { fr: 'Date d’expiration', en: 'Expiry date' },
    'reservation.all': { fr: 'Tous les statuts', en: 'All statuses' }, 'reservation.chooseBook': { fr: 'Choisir un livre', en: 'Choose a book' },
    'reservation.chooseMember': { fr: 'Choisir un adhérent', en: 'Choose a member' },     'reservation.create': { fr: 'Créer la réservation', en: 'Create reservation' },
    'reservation.cancel': { fr: 'Annuler', en: 'Cancel' },
    'reservation.success': { fr: 'Réservation créée avec succès.', en: 'Reservation created successfully.' }
  };

  get language(): Language { return this.current; }
  toggle(): void { this.current = this.current === 'fr' ? 'en' : 'fr'; localStorage.setItem('language', this.current); }
  translate(key: string): string { return this.texts[key] ? this.texts[key][this.current] : key; }
}
