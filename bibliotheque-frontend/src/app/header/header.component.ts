import { Component, OnInit, OnDestroy, HostListener } from '@angular/core';
import { Router } from '@angular/router';
import { Subscription } from 'rxjs';
import { UserAuthService } from '../_service/user-auth.service';
import { UsersService } from '../_service/users.service';
import { ThemeService } from '../_service/theme.service';
import { TranslationService } from '../_service/translation.service';
import { SidebarService } from '../_service/sidebar.service';

@Component({
  selector: 'app-header',
  templateUrl: './header.component.html',
  styleUrls: ['./header.component.css']
})
export class HeaderComponent implements OnInit, OnDestroy {

  sidebarCollapsed = false;
  mobileMenuOpen = false;
  private sub!: Subscription;

  constructor(
    private userAuthService: UserAuthService,
    private router: Router,
    public userService: UsersService,
    public themeService: ThemeService,
    public translate: TranslationService,
    private sidebarService: SidebarService,
  ) { }

  // Getter (et non champ simple) : le nom est relu à chaque cycle de détection
  // de changement, donc il suit bien la personne connectée (et se vide au logout).
  // Avant, `name = userAuthService.getName()` n'était lu qu'une fois à la création
  // du composant (toujours présent), d'où un profil figé sur le 1er nom lu.
  get name(): string {
    return this.userAuthService.getName() || '';
  }

  ngOnInit(): void {
    this.sub = this.sidebarService.isCollapsed$.subscribe(
      collapsed => this.sidebarCollapsed = collapsed
    );
  }

  ngOnDestroy(): void {
    this.sub?.unsubscribe();
    document.body.style.overflow = '';
  }

  @HostListener('window:resize', ['$event'])
  onResize(): void {
    const width = window.innerWidth;

    // En mobile/tablette, le drawer doit toujours être déplié et le menu se ferme
    // dès qu'on repasse sur une largeur bureau (sinon l'overlay resterait affiché).
    if (width <= 768) {
      if (this.sidebarCollapsed) {
        this.sidebarService.setCollapsed(false);
      }
    } else if (this.mobileMenuOpen) {
      this.closeMobileMenu();
    }
  }

  public isLoggedIn() {
    return this.userAuthService.isLoggedIn();
  }

  public logout() {
    this.userAuthService.clear();
    this.router.navigate(['/']);
  }

  toggleTheme(): void {
    this.themeService.toggleTheme();
  }

  toggleLang(): void {
    this.translate.toggleLang();
  }

  toggleSidebar(): void {
    this.sidebarService.toggle();
  }

  toggleMobileMenu(): void {
    this.mobileMenuOpen = !this.mobileMenuOpen;

    // En drawer, la sidebar doit être dépliée pour afficher les libellés.
    if (this.mobileMenuOpen && this.sidebarCollapsed) {
      this.sidebarService.setCollapsed(false);
    }

    // Empêche le scroll de la page derrière le menu ouvert.
    document.body.style.overflow = this.mobileMenuOpen ? 'hidden' : '';
  }

  closeMobileMenu(): void {
    this.mobileMenuOpen = false;
    document.body.style.overflow = '';
  }
}
