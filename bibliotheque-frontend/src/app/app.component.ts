import { Component, OnInit, OnDestroy } from '@angular/core';
import { Subscription } from 'rxjs';
import { SidebarService } from './_service/sidebar.service';

@Component({
  selector: 'app-root',
  templateUrl: './app.component.html',
  styleUrls: ['./app.component.css']
})
export class AppComponent implements OnInit, OnDestroy {
  sidebarCollapsed = false;
  private sub!: Subscription;

  constructor(private sidebarService: SidebarService) {}

  ngOnInit(): void {
    this.sub = this.sidebarService.isCollapsed$.subscribe(
      collapsed => this.sidebarCollapsed = collapsed
    );
  }

  ngOnDestroy(): void {
    this.sub?.unsubscribe();
  }
}
