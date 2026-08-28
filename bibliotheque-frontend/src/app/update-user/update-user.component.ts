import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { Users } from '../_model/users';
import { UsersService } from '../_service/users.service';

@Component({
  selector: 'app-update-user',
  templateUrl: './update-user.component.html',
  styleUrls: ['./update-user.component.css']
})
export class UpdateUserComponent implements OnInit {

  userId: number;
  user: Users = new Users();
  errorMsg = '';

  constructor(
    private usersService: UsersService,
    private route: ActivatedRoute,
    private router: Router
  ) { }

  ngOnInit(): void {
    this.userId = this.route.snapshot.params['userId'];
    this.usersService.getUserById(this.userId).subscribe({
      next: (data) => this.user = data,
      error: (err) => this.errorMsg = err.message || 'Utilisateur introuvable.'
    });
  }

  onSubmit() {
    this.errorMsg = '';
    this.usersService.updateUser(this.userId, this.user).subscribe({
      next: () => this.goToUsersList(),
      error: (err) => this.errorMsg = err.message || 'Erreur lors de la modification.'
    });
  }

  goToUsersList() {
    this.router.navigate(['/users']);
  }
}
