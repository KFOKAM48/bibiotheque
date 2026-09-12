package com.ibizabroker.bibliotheque.dto;

import lombok.Data;
import java.util.List;

@Data
public class DashboardStats {
    private long activeUsers;
    private long certifiedProviders;
    private long openDisputes;
    private double monthlyRevenue;
    private long revenuePreviousMonth;
    private double revenueEvolutionPercent;
}
