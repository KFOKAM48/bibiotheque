import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { UserAuthService } from '../_service/user-auth.service';
import { UsersService } from '../_service/users.service';

@Component({
  selector: 'app-header',
  templateUrl: './header.component.html',
  styleUrls: ['./header.component.css']
})
export class HeaderComponent implements OnInit {

  constructor(
    private userAuthService: UserAuthService, 
    private router: Router,
    public userService: UsersService,
  ) { }

  name = this.userAuthService.getName();

  // Tiroir de navigation mobile : piloté par Angular, pas par le JS de Bootstrap.
  menuOpen = false;

  ngOnInit(): void {
  }

  public toggleMenu() {
    this.menuOpen = !this.menuOpen;
  }

  public closeMenu() {
    this.menuOpen = false;
  }

  public initials(): string {
    if (!this.name) {
      return '?';
    }
    return String(this.name).trim().charAt(0);
  }

  public isLoggedIn() {
    console.log(this.name);
    return this.userAuthService.isLoggedIn();
  }

  public logout() {
    this.userAuthService.clear();
    this.router.navigate(['/']);
  }
}
