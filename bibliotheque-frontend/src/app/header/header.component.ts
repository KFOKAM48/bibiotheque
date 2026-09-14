import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { UserAuthService } from '../_service/user-auth.service';
import { UsersService } from '../_service/users.service';
import { LanguageService } from '../_service/language.service';

@Component({
  selector: 'app-header',
  templateUrl: './header.component.html',
  styleUrls: ['./header.component.css']
})
export class HeaderComponent implements OnInit {
  menuOpen = false;

  constructor(
    private userAuthService: UserAuthService, 
    private router: Router,
    public userService: UsersService,
    public language: LanguageService,
  ) { }

  name = this.userAuthService.getName();
  ngOnInit(): void {
  }

  public isLoggedIn() {
    const loggedIn = this.userAuthService.isLoggedIn();
    if (loggedIn) {
      this.name = this.userAuthService.getName();
    }
    return loggedIn;
  }

  toggleMenu(): void {
    this.menuOpen = !this.menuOpen;
  }

  closeMenu(): void {
    this.menuOpen = false;
  }

  setLanguage(language: 'fr' | 'en'): void {
    this.language.setLanguage(language);
  }

  public logout() {
    this.userAuthService.clear();
    this.closeMenu();
    this.router.navigate(['/']);
  }
}
