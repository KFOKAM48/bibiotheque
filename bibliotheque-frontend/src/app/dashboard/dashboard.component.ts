import { Component, OnInit, AfterViewInit, ViewChild, ElementRef, OnDestroy } from '@angular/core';
import { DashboardStats } from '../_model/dashboard';
import { DashboardService } from '../_service/dashboard.service';
import { ActivityEvent, DashboardAlerts } from '../_model/dashboard';

@Component({
  selector: 'app-dashboard',
  standalone: false,
  templateUrl: './dashboard.component.html',
  styleUrls: ['./dashboard.component.css']
})
export class DashboardComponent implements OnInit, AfterViewInit, OnDestroy {

  @ViewChild('requestsChartCanvas') requestsChartCanvas!: ElementRef<HTMLCanvasElement>;

  stats: DashboardStats | null = null;
  loading = true;
  error: string | null = null;
  recentActivity: ActivityEvent[] = [];
  alerts: DashboardAlerts[] = [];
  averageRequests = 0;

  private chart: any = null;

  constructor(private dashboardService: DashboardService) { }

  ngOnInit(): void {
    this.loadStats();
    this.loadActivityAndAlerts();
  }

  ngAfterViewInit(): void {
    this.initChart();
  }

  ngOnDestroy(): void {
    if (this.chart) {
      this.chart.destroy();
      this.chart = null;
    }
  }

  loadStats() {
    this.loading = true;
    this.error = null;
    this.dashboardService.getStats().subscribe({
      next: (data) => {
        this.stats = data;
        this.loading = false;
      },
      error: (err) => {
        this.loading = false;
        this.error = err.message;
      }
    });
  }

  loadActivityAndAlerts() {
    // Simulation de données d'activité et d'alertes - à remplacer par un appel API réel
    this.recentActivity = [
      { id: 1, type: 'Nouvel utilisateur inscrit', description: 'Marie Dupont a créé un nouveau compte.', date: new Date() },
      { id: 2, type: 'Certification approuvée', description: 'Le dossier de certification de Paul Martin a été approuvé.', date: new Date() },
      { id: 3, type: 'Paiement validé', description: 'Un paiement de 45,00 € a été validé.', date: new Date() },
      { id: 4, type: 'Litige ouvert', description: 'Un litige a été ouvert pour la réservation #123.', date: new Date() },
      { id: 5, type: 'Document mis à jour', description: 'Le document de profil de Sophie Leroy a été mis à jour.', date: new Date() }
    ];
    this.alerts = [
      { title: 'Litige en attente', message: 'Un litige nécessite votre attention.', link: '/litiges' },
      { title: 'Dossiers de certification en attente', message: '3 dossiers de certification sont en attente de validation.', link: '/certifications' },
      { title: 'Paiements échoués', message: '2 paiements ont échoué ce mois-ci.', link: '/paiements' }
    ];
    this.averageRequests = 15;
  }

  initChart() {
    if (!this.requestsChartCanvas) return;
    const ctx = this.requestsChartCanvas.nativeElement.getContext('2d');
    if (!ctx) return;

    // Données de chart - à remplacer par des données réelles de l'API
    const labels = [];
    const newRequests = [];
    const processing = [];
    const validated = [];
    const pending = [];
    for (let i = 29; i >= 0; i--) {
      const date = new Date();
      date.setDate(date.getDate() - i);
      labels.push(date.toLocaleDateString('fr-FR', { day: '2-digit', month: '2-digit' }));
      newRequests.push(Math.floor(Math.random() * 10) + 5);
      processing.push(Math.floor(Math.random() * 5) + 2);
      validated.push(Math.floor(Math.random() * 8) + 3);
      pending.push(Math.floor(Math.random() * 4));
    }

    this.chart = new (window as any).Chart(ctx, {
      type: 'line',
      data: {
        labels,
        datasets: [
          { label: 'Nouvelles demandes', data: newRequests, borderColor: '#10B981', backgroundColor: 'rgba(16, 185, 129, 0.1)', tension: 0.3, fill: true },
          { label: 'En traitement', data: processing, borderColor: '#F59E0B', backgroundColor: 'rgba(245, 158, 11, 0.1)', tension: 0.3, fill: true },
          { label: 'Validées', data: validated, borderColor: '#3B82F6', backgroundColor: 'rgba(59, 130, 246, 0.1)', tension: 0.3, fill: true },
          { label: 'En attente', data: pending, borderColor: '#EF4444', backgroundColor: 'rgba(239, 68, 68, 0.1)', tension: 0.3, fill: true }
        ]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: {
          legend: {
            display: false
          },
          tooltip: {
            mode: 'index',
            intersect: false,
            callbacks: {
              label: (context: any) => context.dataset.label + ': ' + context.parsed.y + ' demandes'
            }
          }
        },
        scales: {
          y: {
            beginAtZero: true,
            ticks: {
              stepSize: 5
            }
          }
        }
      }
    });
  }

  activityIcon(type: string): string {
    switch (type) {
      case 'Nouvel utilisateur inscrit': return 'fa-user-plus';
      case 'Certification approuvée': return 'fa-certificate';
      case 'Paiement validé': return 'fa-credit-card';
      case 'Litige ouvert': return 'fa-scale-balanced';
      case 'Document mis à jour': return 'fa-file-pen';
      default: return 'fa-circle-info';
    }
  }

  today = new Date();
}
