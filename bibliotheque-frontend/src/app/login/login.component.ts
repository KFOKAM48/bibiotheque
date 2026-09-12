import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit } from '@angular/core';
import { NgForm } from '@angular/forms';
import { Router } from '@angular/router';
import { LoginResponse } from '../_model/login-response';
import { getSuccessMessage, resolveErrorMessage } from '../_model/response-messages';
import { NotificationService } from '../_service/notification.service';
import { UserAuthService } from '../_service/user-auth.service';
import { UsersService } from '../_service/users.service';

@Component({
  standalone: false,
  selector: 'app-login',
  templateUrl: './login.component.html',
  styleUrls: ['./login.component.css']
})
export class LoginComponent implements OnInit {

  errorMessage: string | null = null;
  submitting = false;

  constructor(private userService: UsersService,
    private userAuthService: UserAuthService,
    private router: Router,
    private notification: NotificationService
  ) { }

  ngOnInit() {
  }

  login(loginForm: NgForm) {
    if (this.submitting) {
      return;
    }
    this.errorMessage = null;
    this.submitting = true;

    this.userService.login(loginForm.value).subscribe({
      next: (response: LoginResponse) => {
        this.userAuthService.setRoles(response.user.role);
        this.userAuthService.setToken(response.jwtToken);
        this.userAuthService.setUserId(response.user.userId);
        this.userAuthService.setName(response.user.name);

        const successMsg = getSuccessMessage('POST', '/authenticate', 200);
        if (successMsg) {
          this.notification.success(successMsg);
        }

        const isAdmin = response.user.role.some(role => role.roleName === 'Admin');
        this.router.navigate([isAdmin ? '/books' : '/borrow-book']);
      },
      error: (error: HttpErrorResponse) => {
        this.submitting = false;
        this.errorMessage = resolveErrorMessage(error, 'POST');
      }
    });
  }
}
