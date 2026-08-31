import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { Users } from '../_model/users';
import { UsersService } from '../_service/users.service';
import { messageErreur } from '../_service/http-error';

@Component({
  selector: 'app-update-user',
  templateUrl: './update-user.component.html',
  styleUrls: ['./update-user.component.css']
})
export class UpdateUserComponent implements OnInit {

  userId: number;
  user: Users = new Users();
  loading = false;
  errorMessage = '';

  constructor(private usersService: UsersService,
    private route: ActivatedRoute,
    private router: Router) { }

  ngOnInit(): void {
    this.userId = this.route.snapshot.params['userId'];
    this.usersService.getUserById(this.userId).subscribe(data => {
      this.user = data;
    },
    error => {
      this.errorMessage = messageErreur(error, 'Cet adhérent est introuvable.');
    })
  }

  onSubmit() {
    this.loading = true;
    this.errorMessage = '';

    this.usersService.updateUser(this.userId, this.user).subscribe( data =>{
        this.goToUsersList();
    },
    error => {
      this.loading = false;
      this.errorMessage = messageErreur(error, "Les modifications n'ont pas pu être enregistrées.");
    });
  }

  goToUsersList() {
    this.router.navigate(['/users']);
  }

}
