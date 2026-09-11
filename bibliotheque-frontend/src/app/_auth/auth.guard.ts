import { Injectable } from '@angular/core';
import { ActivatedRouteSnapshot, CanActivate, Router, RouterStateSnapshot, UrlTree } from '@angular/router';
import { Observable } from 'rxjs';
import { UserAuthService } from '../_service/user-auth.service';
import { UsersService } from '../_service/users.service';

@Injectable({
  providedIn: 'root'
})
export class AuthGuard implements CanActivate {

  constructor(private userAuthService: UserAuthService,
    private router: Router,
    private userService: UsersService
  ) {}

  canActivate(
    route: ActivatedRouteSnapshot,
    state: RouterStateSnapshot): Observable<boolean | UrlTree> | Promise<boolean | UrlTree> | boolean | UrlTree {

    console.log('🔍 AuthGuard appelé pour:', state.url);
    console.log('🔍 Rôles requis:', route.data['roles']);
    console.log('🔍 Token présent:', this.userAuthService.getToken() !== null);

    if(this.userAuthService.getToken() !== null) {
      const role = route.data["roles"] as Array<string>;

      if(role) {
        const match = this.userService.roleMatch(role);
        console.log('🔍 Match:', match);

        if(match) {
          return true;
        } else {
          this.router.navigate(['/forbidden']);
          return false;
        }
      }
    }

    this.router.navigate(['/login']);
    return false;
  }
}
