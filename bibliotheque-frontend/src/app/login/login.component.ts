import { Component, OnInit } from '@angular/core';
import { NgForm } from '@angular/forms';
import { Router } from '@angular/router';
import { UserAuthService } from '../_service/user-auth.service';
import { UsersService } from '../_service/users.service';

@Component({
  selector: 'app-login',
  templateUrl: './login.component.html',
  styleUrls: ['./login.component.css']
})
export class LoginComponent implements OnInit {

  constructor(private userService: UsersService,
    private userAuthSerivce: UserAuthService,
    private router: Router
  ) { }

  ngOnInit() {
  }

  login(loginForm: NgForm) {
    this.userService.login(loginForm.value).subscribe(
      (response: any)=>{
        this.userAuthSerivce.setRoles(response.user.role);
        this.userAuthSerivce.setToken(response.jwtToken);
        this.userAuthSerivce.setUserId(response.user.userId);
        this.userAuthSerivce.setName(response.user.name);

        // Redirection selon le rôle réel (rôles en base : Admin, ADHERENT,
        // BIBLIOTHECAIRE). Un utilisateur peut avoir plusieurs rôles.
        const roles: string[] = (response.user.role || []).map((r: any) => r.roleName);
        if(roles.includes('Admin')) {
          this.router.navigate(['/books']);
        } else if(roles.includes('BIBLIOTHECAIRE')) {
          this.router.navigate(['/reservations'])
        } else {
          this.router.navigate(['/borrow-book'])
        }
      },
      (error)=>{
        console.log(error);
      }
    );
  }

}