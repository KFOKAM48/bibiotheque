import { NgModule } from '@angular/core';
import { BrowserModule } from '@angular/platform-browser';
import { HTTP_INTERCEPTORS, provideHttpClient, withInterceptorsFromDi } from '@angular/common/http';
import { AppRoutingModule } from './app-routing.module';
import { AppComponent } from './app.component';
import { BooksListComponent } from './books-list/books-list.component';
import { CreateBookComponent } from './create-book/create-book.component';
import { FormsModule } from '@angular/forms';
import { UpdateBookComponent } from './update-book/update-book.component';
import { BookDetailsComponent } from './book-details/book-details.component';
import { RegistrationComponent } from './registration/registration.component';
import { UsersListComponent } from './users-list/users-list.component';
import { UserDetailsComponent } from './user-details/user-details.component';
import { UpdateUserComponent } from './update-user/update-user.component';
import { LoginComponent } from './login/login.component';
import { LogoutComponent } from './logout/logout.component';
import { HeaderComponent } from './header/header.component';
import { HomeComponent } from './home/home.component';
import { BooksService } from './_service/books.service';
import { UsersService } from './_service/users.service';
import { RouterModule } from '@angular/router';
import { AuthGuard } from './_auth/auth.guard';
import { AuthInterceptor } from './_auth/auth.interceptor';
import { ForbiddenComponent } from './forbidden/forbidden.component';
import { BorrowBookComponent } from './borrow-book/borrow-book.component';
import { ReturnBookComponent } from './return-book/return-book.component';
import { ReservationsComponent } from './reservations/reservations.component';
import { ReservationsListComponent } from './reservations-list/reservations-list.component';
import { CreateReservationComponent } from './create-reservation/create-reservation.component';

// Briques partagees du design system : declarees une fois, utilisees partout.
import { IconComponent } from './_shared/icon/icon.component';
import { PasswordInputComponent } from './_shared/password-input/password-input.component';
import { ConfirmDialogComponent } from './_shared/confirm-dialog/confirm-dialog.component';
import { ToastContainerComponent } from './_shared/toast/toast-container.component';
import { EmptyStateComponent } from './_shared/empty-state/empty-state.component';
import { ErrorStateComponent } from './_shared/error-state/error-state.component';
import { FieldErrorComponent } from './_shared/field-error/field-error.component';
import { DateFrPipe } from './_shared/date-fr.pipe';
import { JaugeComponent } from './_shared/jauge/jauge.component';
import { BookFormComponent } from './book-form/book-form.component';
import { UserFormComponent } from './user-form/user-form.component';

@NgModule({
  declarations: [
    AppComponent,
    BooksListComponent,
    CreateBookComponent,
    UpdateBookComponent,
    BookDetailsComponent,
    RegistrationComponent,
    UsersListComponent,
    UserDetailsComponent,
    UpdateUserComponent,
    LoginComponent,
    LogoutComponent,
    HeaderComponent,
    HomeComponent,
    ForbiddenComponent,
    BorrowBookComponent,
    ReturnBookComponent,
    ReservationsComponent,
    ReservationsListComponent,
    CreateReservationComponent,

    IconComponent,
    PasswordInputComponent,
    ConfirmDialogComponent,
    ToastContainerComponent,
    EmptyStateComponent,
    ErrorStateComponent,
    FieldErrorComponent,
    DateFrPipe,
    JaugeComponent,
    BookFormComponent,
    UserFormComponent,
  ],
  imports: [
    BrowserModule,
    AppRoutingModule,
    FormsModule,
    RouterModule
  ],
  providers: [
    AuthGuard,
    // HttpClientModule est deprecie depuis Angular 18 : on fournit HttpClient
    // par provider, en conservant les intercepteurs declares via HTTP_INTERCEPTORS.
    provideHttpClient(withInterceptorsFromDi()),
    {
      provide: HTTP_INTERCEPTORS,
      useClass: AuthInterceptor,
      multi: true
    },
    UsersService,
    BooksService
   ],
  bootstrap: [AppComponent]
})
export class AppModule { }
