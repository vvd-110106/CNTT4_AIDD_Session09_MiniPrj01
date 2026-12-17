package com.pawcare.service;

import com.pawcare.dto.DailyReportResponse;
import com.pawcare.dto.DailyReportResponse.KennelCapacitySummary;
import com.pawcare.dto.DailyReportResponse.RevenueSummary;
import com.pawcare.entity.KennelType;
import com.pawcare.entity.Stay;
import com.pawcare.entity.StayStatus;
import com.pawcare.repository.StayRepository;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class ReportService {
  private final StayRepository stayRepository;

  public ReportService(StayRepository stayRepository) {
    this.stayRepository = stayRepository;
  }

  public DailyReportResponse getDailyReport(String rawDate) {
    LocalDate targetDate = DateParser.parseStrictDate(rawDate, "date");

    int smallUsed =
        (int)
            stayRepository.countByCheckInDateAndKennelTypeAndStatus(
                targetDate, KennelType.SMALL, StayStatus.BOOKED);
    int largeUsed =
        (int)
            stayRepository.countByCheckInDateAndKennelTypeAndStatus(
                targetDate, KennelType.LARGE, StayStatus.BOOKED);

    Map<String, KennelCapacitySummary> capacity = new LinkedHashMap<>();
    capacity.put(
        KennelType.SMALL.name(),
        new KennelCapacitySummary(
            smallUsed,
            Math.max(0, StayService.MAX_CAPACITY_PER_TYPE - smallUsed),
            StayService.MAX_CAPACITY_PER_TYPE));
    capacity.put(
        KennelType.LARGE.name(),
        new KennelCapacitySummary(
            largeUsed,
            Math.max(0, StayService.MAX_CAPACITY_PER_TYPE - largeUsed),
            StayService.MAX_CAPACITY_PER_TYPE));

    List<Stay> completedStays =
        stayRepository.findByCheckInDateAndStatusOrderByIdAsc(targetDate, StayStatus.COMPLETED);

    int baseRevenue = 0;
    int totalRescheduleFee = 0;
    int totalDiscount = 0;
    int netRevenue = 0;

    for (Stay stay : completedStays) {
      int price = stay.getTotalPrice();
      int fee = stay.getTotalFee();
      int discount = stay.getDiscount();
      int finalAmount =
          stay.getFinalAmount() != null ? stay.getFinalAmount() : (price + fee - discount);

      baseRevenue += price;
      totalRescheduleFee += fee;
      totalDiscount += discount;
      netRevenue += finalAmount;
    }

    RevenueSummary revenue =
        new RevenueSummary(
            completedStays.size(), baseRevenue, totalRescheduleFee, totalDiscount, netRevenue);

    return new DailyReportResponse(targetDate.toString(), capacity, revenue);
  }
}
