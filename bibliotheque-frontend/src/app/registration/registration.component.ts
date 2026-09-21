import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { Users } from '../_model/users';
import { UsersService } from '../_service/users.service';
import { TranslationService } from '../_service/translation.service';
import { ErrorMessageService } from '../_service/error-message.service';

@Component({
  selector: 'app-registration',
  templateUrl: './registration.component.html',
  styleUrls: ['./registration.component.css']
})
export class RegistrationComponent implements OnInit {

  user: Users = new Users();
  errorMessage: string | null = null;

  constructor(private usersService: UsersService,
    private router: Router,
    private errorMessages: ErrorMessageService,
    public translate: TranslationService) { }

  ngOnInit(): void {
    // user.role n'est pas initialisé dans le modèle : sans cette ligne, la
    // liaison role[0].roleName échoue et un compte peut être créé SANS rôle,
    // ce qui bloque ensuite la connexion (cf. login.component.ts).
    this.user.role = [{ roleName: 'User' }];
  }

  saveUser() {
    this.errorMessage = null;
    this.usersService.createUser(this.user).subscribe({
      next: () => {
        this.goToUsersList();
      },
      error: (err) => {
        this.errorMessage = this.errorMessages.fromHttp(err, this.translate.t('errors.createUser'));
      }
    });
  }

  goToUsersList() {
    this.router.navigate(['/users']);
  }

  onSubmit() {
    this.saveUser();
  }

}
