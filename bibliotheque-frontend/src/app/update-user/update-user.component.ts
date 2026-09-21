import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { Users } from '../_model/users';
import { UsersService } from '../_service/users.service';
import { TranslationService } from '../_service/translation.service';
import { ErrorMessageService } from '../_service/error-message.service';

@Component({
  selector: 'app-update-user',
  templateUrl: './update-user.component.html',
  styleUrls: ['./update-user.component.css']
})
export class UpdateUserComponent implements OnInit {

  userId: number;
  user: Users = new Users();
  loadError: string | null = null;
  saveError: string | null = null;

  constructor(private usersService: UsersService,
    private route: ActivatedRoute,
    private router: Router,
    private errorMessages: ErrorMessageService,
    public translate: TranslationService) { }

  ngOnInit(): void {
    this.userId = this.route.snapshot.params['userId'];
    this.getUser();
  }

  getUser() {
    this.loadError = null;
    this.usersService.getUserById(this.userId).subscribe({
      next: (data) => {
        this.user = data;
      },
      error: (err) => {
        this.loadError = this.errorMessages.fromHttp(err, this.translate.t('errors.loadUser'));
      }
    });
  }

  onSubmit() {
    this.saveError = null;
    this.usersService.updateUser(this.userId, this.user).subscribe({
      next: () => {
        this.goToUsersList();
      },
      error: (err) => {
        this.saveError = this.errorMessages.fromHttp(err, this.translate.t('errors.updateUser'));
      }
    });
  }

  goToUsersList() {
    this.router.navigate(['/users']);
  }

}
