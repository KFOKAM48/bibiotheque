import { Component } from '@angular/core';
import { ApiErrorService } from './_service/api-error.service';

@Component({
  selector: 'app-root',
  templateUrl: './app.component.html',
  styleUrls: ['./app.component.css']
})
export class AppComponent {
  title = 'Library Management System';

  constructor(public apiError: ApiErrorService) {}
}
