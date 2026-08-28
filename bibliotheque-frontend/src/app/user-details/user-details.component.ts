import { Component, OnInit } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { Borrow } from '../_model/borrow';
import { Users } from '../_model/users';
import { BorrowService } from '../_service/borrow.service';
import { UsersService } from '../_service/users.service';

@Component({
  selector: 'app-user-details',
  templateUrl: './user-details.component.html',
  styleUrls: ['./user-details.component.css']
})
export class UserDetailsComponent implements OnInit {

  id: number;
  borrow: Borrow[] = [];
  user: Users = new Users();
  loading = false;
  errorMsg = '';

  constructor(
    private route: ActivatedRoute,
    private borrowService: BorrowService,
    private userService: UsersService
  ) { }

  ngOnInit(): void {
    this.id = this.route.snapshot.params['userId'];
    this.loadData();
  }

  loadData() {
    this.loading = true;
    this.errorMsg = '';

    this.userService.getUserById(this.id).subscribe({
      next: (data) => {
        this.user = data;
        this.loading = false;
      },
      error: (err) => {
        this.errorMsg = err.message || 'Utilisateur introuvable.';
        this.loading = false;
      }
    });

    this.borrowService.getBooksBorrowedByUser(this.id).subscribe({
      next: (data) => this.borrow = data,
      error: () => {}
    });
  }

  reload() {
    this.loadData();
  }
}
