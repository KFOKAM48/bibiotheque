import { Component } from '@angular/core';
import { UserAuthService } from './_service/user-auth.service';

@Component({
  selector: 'app-root',
  templateUrl: './app.component.html',
  styleUrls: ['./app.component.css']
})
export class AppComponent {
  title = 'Library Management System';

  constructor(public userAuthService: UserAuthService) { }
}
