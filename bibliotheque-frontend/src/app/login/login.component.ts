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

        // Un compte sans rôle ferait planter role[0] et gèlerait la page de
        // login : on accède au rôle de façon défensive.
        const roles = response.user.role;
        const role = roles && roles[0] ? roles[0].roleName : null;
        if(role === 'Admin') {
          this.router.navigate(['/books']);
        } else if (role === 'User') {
          this.router.navigate(['/borrow-book']) //update later
        } else {
          console.error('Compte sans rôle valide :', response.user);
        }
      },
      (error)=>{
        console.log(error);
      }
    );
  }

}