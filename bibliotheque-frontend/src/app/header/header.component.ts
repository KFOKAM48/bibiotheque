import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { UserAuthService } from '../_service/user-auth.service';
import { UsersService } from '../_service/users.service';

@Component({
  standalone: false,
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

  // Accesseur plutot qu'initialiseur de champ, pour deux raisons :
  //  - avec target ES2022 les initialiseurs sont evalues avant l'affectation
  //    des parametres du constructeur (`this.userAuthService` n'existe pas encore) ;
  //  - le header n'est construit qu'une fois, au demarrage : un champ fige
  //    resterait vide apres la connexion.
  get name(): string | null {
    return this.userAuthService.getName();
  }

  ngOnInit(): void {
  }

  public isLoggedIn() {
    return this.userAuthService.isLoggedIn();
  }

  public logout() {
    this.userAuthService.clear();
    this.router.navigate(['/']);
  }
}
