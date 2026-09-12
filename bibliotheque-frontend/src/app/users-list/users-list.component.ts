import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { Users } from '../_model/users';
import { UsersService } from '../_service/users.service';
import { fadeAnimation } from '../_animations/route.animation';

@Component({
  selector: 'app-users-list',
  templateUrl: './users-list.component.html',
  styleUrls: ['./users-list.component.css'],
  animations: [fadeAnimation]
})
export class UsersListComponent implements OnInit {

  users: Users[] = [];
  pagedUsers: Users[] = [];
  loading: boolean = true;

  // Pagination
  currentPage = 1;
  pageSize = 5;

  constructor(private usersService: UsersService,
    private router: Router) { }

  ngOnInit(): void {
    this.getUsers();
  }

  private getUsers() {
    this.loading = true;
    this.usersService.getUsersList().subscribe({
      next: (data) => {
        this.users = data;
        this.loading = false;
        this.updatePagedUsers();
      },
      error: () => {
        this.loading = false;
      }
    });
  }

  updatePagedUsers() {
    const start = (this.currentPage - 1) * this.pageSize;
    this.pagedUsers = this.users.slice(start, start + this.pageSize);
  }

  onPageChange(page: number) {
    this.currentPage = page;
    this.updatePagedUsers();
  }

  onPageSizeChange(size: number) {
    this.pageSize = size;
    this.currentPage = 1;
    this.updatePagedUsers();
  }

  getRoleName(user: Users): string {
    if (user.role && user.role.length > 0 && user.role[0].roleName) {
      return user.role[0].roleName;
    }
    return 'N/A';
  }

  userDetails(userId: number) {
    this.router.navigate(['user-details', userId ]);
  }

  updateUser(userId: number) {
    this.router.navigate(['update-user', userId ]);
  }

}
