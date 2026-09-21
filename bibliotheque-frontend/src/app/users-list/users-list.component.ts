import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { Users } from '../_model/users';
import { UsersService } from '../_service/users.service';
import { TranslationService } from '../_service/translation.service';
import { ErrorMessageService } from '../_service/error-message.service';

@Component({
  selector: 'app-users-list',
  templateUrl: './users-list.component.html',
  styleUrls: ['./users-list.component.css']
})
export class UsersListComponent implements OnInit {

  users: Users[];
  loadError: string | null = null;

  constructor(private usersService: UsersService,
    private router: Router,
    private errorMessages: ErrorMessageService,
    public translate: TranslationService) { }

  ngOnInit(): void {
    this.getUsers();
  }

  getUsers() {
    this.loadError = null;
    this.usersService.getUsersList().subscribe({
      next: (data) => {
        this.users = data;
      },
      error: (err) => {
        this.loadError = this.errorMessages.fromHttp(err, this.translate.t('errors.loadUsers'));
      }
    });
  }

  userDetails(userId: number) {
    this.router.navigate(['user-details', userId ]);
  }

  updateUser(userId: number) {
    this.router.navigate(['update-user', userId ]);
  }

}
