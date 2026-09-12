import { Component, OnInit, OnDestroy } from '@angular/core';
import { Router } from '@angular/router';
import { UserAuthService } from '../_service/user-auth.service';
import { UsersService } from '../_service/users.service';
import { ThemeService, ThemeMode } from '../_service/theme.service';
import { Subscription } from 'rxjs';
import { scaleAnimation } from '../_animations/route.animation';

@Component({
  selector: 'app-header',
  templateUrl: './header.component.html',
  styleUrls: ['./header.component.css'],
  animations: [scaleAnimation]
})
export class HeaderComponent implements OnInit, OnDestroy {

  menuOpen = false;
  themeDropdownOpen = false;
  isDark = false;
  currentTheme: ThemeMode = 'system';
  private themeSub!: Subscription;

  constructor(
    private userAuthService: UserAuthService,
    private router: Router,
    public userService: UsersService,
    private themeService: ThemeService
  ) { }

  name = this.userAuthService.getName();

  ngOnInit(): void {
    this.themeSub = this.themeService.isDark$.subscribe(
      isDark => this.isDark = isDark
    );
    this.currentTheme = this.themeService.currentMode;
  }

  ngOnDestroy(): void {
    this.themeSub?.unsubscribe();
  }

  public isLoggedIn() {
    return this.userAuthService.isLoggedIn();
  }

  public logout() {
    this.userAuthService.clear();
    this.router.navigate(['/']);
  }

  toggleMenu() {
    this.menuOpen = !this.menuOpen;
  }

  closeMenu() {
    this.menuOpen = false;
  }

  toggleThemeDropdown(event: Event) {
    event.stopPropagation();
    this.themeDropdownOpen = !this.themeDropdownOpen;
    if (this.themeDropdownOpen) {
      this.currentTheme = this.themeService.currentMode;
    }
  }

  selectTheme(mode: ThemeMode) {
    this.currentTheme = mode;
    this.themeService.setMode(mode);
    this.themeDropdownOpen = false;
  }
}
