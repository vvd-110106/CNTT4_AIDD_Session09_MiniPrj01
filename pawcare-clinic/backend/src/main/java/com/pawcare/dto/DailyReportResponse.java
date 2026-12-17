package com.pawcare.dto;

import java.util.Map;

public record DailyReportResponse(
    String date,
    Map<String, KennelCapacitySummary> capacity,
    RevenueSummary revenue) {

  public record KennelCapacitySummary(int used, int available, int limit) {}

  public record RevenueSummary(
      int completedCount,
      int baseRevenue,
      int totalRescheduleFee,
      int totalDiscount,
      int netRevenue) {}
}
