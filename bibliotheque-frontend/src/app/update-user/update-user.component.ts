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
  errorMessage: string | null = null;
  submitting: boolean = false;

  constructor(private usersService: UsersService,
    private route: ActivatedRoute,
    private router: Router) { }

  ngOnInit(): void {
    this.userId = this.route.snapshot.params['userId'];
    this.usersService.getUserById(this.userId).subscribe(data => {
      this.user = data;
    })
  }

  onSubmit() {
    this.submitting = true;
    this.errorMessage = null;
    this.usersService.updateUser(this.userId, this.user).subscribe(data => {
      this.submitting = false;
      this.goToUsersList();
    },
    error => {
      this.submitting = false;
      this.errorMessage = error.error?.message || 'Erreur lors de la modification de l\'utilisateur.';
    });
  }

  goToUsersList() {
    this.router.navigate(['/users']);
  }

}
