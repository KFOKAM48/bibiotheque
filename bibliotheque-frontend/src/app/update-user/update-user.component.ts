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

  constructor(private usersService: UsersService,
    private route: ActivatedRoute,
    private router: Router) {
    // sécurité au tout premier rendu, avant la réponse de l'API
    this.user.role = [{ roleId: null, roleName: '' }];
  }

  ngOnInit(): void {
    this.userId = this.route.snapshot.params['userId'];
    this.usersService.getUserById(this.userId).subscribe(data => {
      this.user = data;
      // sécurité si l'API renvoie un user sans rôle
      if (!this.user.role || this.user.role.length === 0) {
        this.user.role = [{ roleId: null, roleName: '' }];
      }
    });
  }

  onSubmit() {
    this.usersService.updateUser(this.userId, this.user).subscribe(data => {
      this.goToUsersList();
    },
    error => console.log(error));
  }

  goToUsersList() {
    this.router.navigate(['/users']);
  }

}