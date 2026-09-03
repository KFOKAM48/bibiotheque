import { Component, OnInit } from '@angular/core';
import { TranslationService } from '../_service/translation.service';

@Component({
  selector: 'app-home',
  templateUrl: './home.component.html',
  styleUrls: ['./home.component.css']
})
export class HomeComponent implements OnInit {

  constructor(public translate: TranslationService) { }

  ngOnInit(): void {
  }
}
