import { Component, OnInit } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { Borrow } from '../_model/borrow';
import { Users } from '../_model/users';
import { BorrowService } from '../_service/borrow.service';
import { UsersService } from '../_service/users.service';

@Component({
  standalone: false,
  selector: 'app-user-details',
  templateUrl: './user-details.component.html',
  styleUrls: ['./user-details.component.css']
})
export class UserDetailsComponent implements OnInit {

  id: number;
  user: Users = new Users();
  borrow: Borrow[] = [];

  constructor(private route: ActivatedRoute,
    private borrowService: BorrowService,
    private userService: UsersService
  ) { }

  ngOnInit(): void {
    this.id = Number(this.route.snapshot.paramMap.get('userId'));

    this.userService.getUserById(this.id).subscribe({
      next: (data) => { this.user = data; },
      error: () => { /* Le toast d'erreur est géré par l'intercepteur. */ }
    });

    this.getBorrowedByUser(this.id);
  }

  private getBorrowedByUser(userId: number) {
    this.borrowService.getBooksBorrowedByUser(userId).subscribe({
      next: (data) => { this.borrow = data; },
      error: () => { this.borrow = []; }
    });
  }

}
