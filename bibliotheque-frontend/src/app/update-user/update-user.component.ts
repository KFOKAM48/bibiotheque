import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { Users } from '../_model/users';
import { UsersService } from '../_service/users.service';

@Component({
  standalone: false,
  selector: 'app-update-user',
  templateUrl: './update-user.component.html',
  styleUrls: ['./update-user.component.css']
})
export class UpdateUserComponent implements OnInit {

  userId: number;
  user: Users = new Users();
  loading = true;

  constructor(private usersService: UsersService,
    private route: ActivatedRoute,
    private router: Router) { }

  ngOnInit(): void {
    this.userId = Number(this.route.snapshot.paramMap.get('userId'));
    // Valeur par défaut : évite une erreur dans le template (user.role[0]) pendant le chargement.
    this.user.role = [{ roleName: 'User' }];

    this.usersService.getUserById(this.userId).subscribe({
      next: (data) => {
        this.user.name = data.name;
        this.user.username = data.username;
        this.user.role = Array.isArray(data.role) && data.role.length > 0
          ? data.role
          : [{ roleName: 'User' }];
        this.loading = false;
      },
      error: () => {
        // Le toast d'erreur est géré par l'intercepteur : retour à la liste.
        this.router.navigate(['/users']);
      }
    });
  }

  onSubmit() {
    if (this.loading) {
      return;
    }
    this.usersService.updateUser(this.userId, this.user).subscribe({
      next: () => { this.goToUsersList(); }
    });
  }

  goToUsersList() {
    this.router.navigate(['/users']);
  }

}
