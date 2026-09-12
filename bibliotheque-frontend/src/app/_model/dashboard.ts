export interface DashboardStats {
  activeUsers: number;
  certifiedProviders: number;
  openDisputes: number;
  monthlyRevenue: number;
  revenuePreviousMonth: number;
  revenueEvolutionPercent: number;
}

export interface ActivityEvent {
  id: number;
  type: string;
  description: string;
  date: string;
}

export interface DashboardAlerts {
  title: string;
  message: string;
  link?: string;
}
