import { NgModule } from '@angular/core';
import { RouterModule, Routes, TitleStrategy } from '@angular/router';
import { BookDetailsComponent } from './book-details/book-details.component';
import { BooksListComponent } from './books-list/books-list.component';
import { BorrowBookComponent } from './borrow-book/borrow-book.component';
import { CreateBookComponent } from './create-book/create-book.component';
import { ForbiddenComponent } from './forbidden/forbidden.component';
import { HomeComponent } from './home/home.component';
import { LoginComponent } from './login/login.component';
import { RegistrationComponent } from './registration/registration.component';
import { ReturnBookComponent } from './return-book/return-book.component';
import { UpdateBookComponent } from './update-book/update-book.component';
import { UpdateUserComponent } from './update-user/update-user.component';
import { UserDetailsComponent } from './user-details/user-details.component';
import { UsersListComponent } from './users-list/users-list.component';
import { ReservationsComponent } from './reservations/reservations.component';
import { AuthGuard } from './_auth/auth.guard';
import { TitreDeLaPage } from './_shared/titre-de-la-page';

const routes: Routes = [
  {path: 'books', component: BooksListComponent, title: 'Catalogue', canActivate:[AuthGuard], data:{roles:['Admin']}},
  {path: 'create-book', component: CreateBookComponent, title: 'Ajouter un livre', canActivate:[AuthGuard], data:{roles:['Admin']}},
  {path: '', component: HomeComponent, title: 'Accueil'},
  {path: 'update-book/:bookId', component: UpdateBookComponent, title: 'Modifier un livre', canActivate:[AuthGuard], data:{roles:['Admin']}},
  {path: 'book-details/:bookId', component: BookDetailsComponent, title: 'Historique du livre', canActivate:[AuthGuard], data:{roles:['Admin']}},
  {path: 'users', component: UsersListComponent, title: 'Adhérents', canActivate:[AuthGuard], data:{roles:['Admin']}},
  {path: 'register-user', component: RegistrationComponent, title: 'Ajouter un compte', canActivate:[AuthGuard], data:{roles:['Admin']}},
  {path: 'user-details/:userId', component: UserDetailsComponent, title: "Emprunts de l'adhérent", canActivate:[AuthGuard], data:{roles:['Admin']}},
  {path: 'update-user/:userId', component: UpdateUserComponent, title: 'Modifier un compte', canActivate:[AuthGuard], data:{roles:['Admin']}},
  {path: 'login', component: LoginComponent, title: 'Connexion'},
  {path: 'forbidden', component: ForbiddenComponent, title: 'Accès refusé'},
  {path: 'borrow-book', component: BorrowBookComponent, title: 'Emprunter un livre', canActivate:[AuthGuard], data:{roles:['User']}},
  {path: 'return-book', component: ReturnBookComponent, title: 'Mes emprunts', canActivate:[AuthGuard], data:{roles:['User']}},
  // Ouvert aux deux roles, mais pas au meme ecran. Le bibliothecaire (Admin)
  // voit toutes les reservations et choisit l'adherent dans une liste
  // deroulante alimentee par GET /admin/users ; l'adherent (User) ne voit que
  // les siennes et ne choisit personne — le serveur deduit son identite du
  // jeton (RS-04). C'est ce second cas qui interdit de charger /admin/users
  // sans distinction : cette route repond 403 a un simple adherent.
  {path: 'reservations', component: ReservationsComponent, title: 'Réservations', canActivate:[AuthGuard], data:{roles:['Admin', 'User']}}
];

@NgModule({
  imports: [RouterModule.forRoot(routes)],
  exports: [RouterModule],
  // Compose le titre de l'onglet a partir du `title` de chaque route.
  providers: [{ provide: TitleStrategy, useClass: TitreDeLaPage }]
})
export class AppRoutingModule { }
