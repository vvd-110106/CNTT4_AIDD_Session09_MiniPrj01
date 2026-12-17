package com.pawcare.service;

import com.pawcare.config.SystemClock;
import com.pawcare.dto.CompleteStayRequest;
import com.pawcare.dto.CreateStayRequest;
import com.pawcare.dto.RescheduleHistoryResponse;
import com.pawcare.dto.RescheduleLogResponse;
import com.pawcare.dto.RescheduleRequest;
import com.pawcare.dto.RescheduleResponse;
import com.pawcare.dto.StayResponse;
import com.pawcare.entity.KennelType;
import com.pawcare.entity.RescheduleLog;
import com.pawcare.entity.Stay;
import com.pawcare.entity.StayStatus;
import com.pawcare.exception.ApiException;
import com.pawcare.repository.RescheduleLogRepository;
import com.pawcare.repository.StayRepository;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StayService {
  public static final int MAX_CAPACITY_PER_TYPE = 4;
  private static final int MAX_RESCHEDULES = 2;
  private static final int MIN_NIGHTS = 1;
  private static final int MAX_NIGHTS = 30;
  private static final String LOYALTY_CODE_PAW10 = "PAW10";
  private static final int MAX_PAW10_DISCOUNT = 100_000;

  private final StayRepository stayRepository;
  private final RescheduleLogRepository rescheduleLogRepository;
  private final SystemClock systemClock;

  public StayService(
      StayRepository stayRepository,
      RescheduleLogRepository rescheduleLogRepository,
      SystemClock systemClock) {
    this.stayRepository = stayRepository;
    this.rescheduleLogRepository = rescheduleLogRepository;
    this.systemClock = systemClock;
  }

  public List<StayResponse> listStays(String rawPetName, String rawStatus) {
    String normalizedPetName =
        (rawPetName != null && !rawPetName.trim().isEmpty()) ? rawPetName.trim() : null;

    StayStatus parsedStatus = null;
    if (rawStatus != null && !rawStatus.trim().isEmpty()) {
      String trimmedStatus = rawStatus.trim();
      try {
        parsedStatus = StayStatus.valueOf(trimmedStatus);
      } catch (IllegalArgumentException ex) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST,
            "Invalid status '" + trimmedStatus + "'. Allowed values: BOOKED, CANCELLED, COMPLETED");
      }
    }

    return stayRepository.findByFilters(normalizedPetName, parsedStatus).stream()
        .map(StayResponse::fromEntity)
        .toList();
  }

  @Transactional
  public StayResponse createStay(CreateStayRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request body is required");
    }

    String petName = requireNonBlank(request.petName(), "petName");
    String ownerName = requireNonBlank(request.ownerName(), "ownerName");
    KennelType kennelType = parseKennelType(request.kennelType());
    LocalDate checkInDate = DateParser.parseStrictDate(request.checkInDate(), "checkInDate");

    if (checkInDate.isBefore(systemClock.today())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "checkInDate cannot be earlier than TODAY (" + systemClock.today() + ")");
    }

    Integer nights = request.nights();
    if (nights == null || nights < MIN_NIGHTS || nights > MAX_NIGHTS) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "nights must be an integer between 1 and 30");
    }

    long bookedCount =
        stayRepository.countByCheckInDateAndKennelTypeAndStatus(
            checkInDate, kennelType, StayStatus.BOOKED);
    if (bookedCount >= MAX_CAPACITY_PER_TYPE) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Kennel capacity full for " + kennelType + " on " + checkInDate + " (max 4)");
    }

    Stay stay = new Stay();
    stay.setPetName(petName);
    stay.setOwnerName(ownerName);
    stay.setKennelType(kennelType);
    stay.setCheckInDate(checkInDate);
    stay.setNights(nights);
    stay.setTotalPrice(kennelType.getPricePerNight() * nights);
    stay.setRescheduleCount(0);
    stay.setTotalFee(0);
    stay.setDiscount(0);
    stay.setFinalAmount(null);
    stay.setLoyaltyCode(null);
    stay.setStatus(StayStatus.BOOKED);

    return StayResponse.fromEntity(stayRepository.save(stay));
  }

  @Transactional
  public StayResponse cancelStay(Long stayId) {
    Stay stay =
        stayRepository
            .findById(stayId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Stay not found: " + stayId));

    if (stay.getStatus() != StayStatus.BOOKED) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Only BOOKED stays can be cancelled (current status: " + stay.getStatus() + ")");
    }

    stay.setStatus(StayStatus.CANCELLED);
    return StayResponse.fromEntity(stayRepository.save(stay));
  }

  @Transactional
  public RescheduleResponse rescheduleStay(Long stayId, RescheduleRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request body is required");
    }

    Stay stay =
        stayRepository
            .findById(stayId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Stay not found: " + stayId));

    if (stay.getStatus() != StayStatus.BOOKED) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Only BOOKED stays can be rescheduled (current status: " + stay.getStatus() + ")");
    }

    LocalDate today = systemClock.today();
    LocalDate newDate = DateParser.parseStrictDate(request.newDate(), "newDate");
    if (newDate.isBefore(today)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "newDate cannot be earlier than TODAY (" + today + ")");
    }
    if (newDate.equals(stay.getCheckInDate())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "newDate must be different from current checkInDate");
    }

    if (stay.getRescheduleCount() >= MAX_RESCHEDULES) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Maximum reschedule limit reached (" + MAX_RESCHEDULES + " times per stay)");
    }

    LocalDate oldDate = stay.getCheckInDate();
    long daysBefore = ChronoUnit.DAYS.between(today, oldDate);
    if (daysBefore < 0) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Cannot reschedule a stay whose checkInDate (" + oldDate + ") is before TODAY (" + today + ")");
    }

    long bookedOnNewDate =
        stayRepository.countByCheckInDateAndKennelTypeAndStatus(
            newDate, stay.getKennelType(), StayStatus.BOOKED);
    if (bookedOnNewDate >= MAX_CAPACITY_PER_TYPE) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Kennel capacity full for " + stay.getKennelType() + " on " + newDate + " (max 4)");
    }

    int fee = calculateRescheduleFee(daysBefore, stay.getTotalPrice());

    stay.setCheckInDate(newDate);
    stay.setRescheduleCount(stay.getRescheduleCount() + 1);
    stay.setTotalFee(stay.getTotalFee() + fee);
    Stay updatedStay = stayRepository.save(stay);

    RescheduleLog log = new RescheduleLog();
    log.setStayId(stay.getId());
    log.setOldDate(oldDate);
    log.setNewDate(newDate);
    log.setDaysBefore((int) daysBefore);
    log.setFee(fee);
    log.setRescheduledAt(today);
    rescheduleLogRepository.save(log);

    List<RescheduleLogResponse> history =
        rescheduleLogRepository.findByStayIdOrderByIdAsc(stay.getId()).stream()
            .map(RescheduleLogResponse::fromEntity)
            .toList();

    return new RescheduleResponse(StayResponse.fromEntity(updatedStay), fee, history);
  }

  public RescheduleHistoryResponse getRescheduleHistory(Long stayId) {
    Stay stay =
        stayRepository
            .findById(stayId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Stay not found: " + stayId));

    List<RescheduleLogResponse> history =
        rescheduleLogRepository.findByStayIdOrderByIdAsc(stay.getId()).stream()
            .map(RescheduleLogResponse::fromEntity)
            .toList();

    return new RescheduleHistoryResponse(
        stay.getId(), stay.getPetName(), stay.getRescheduleCount(), stay.getTotalFee(), history);
  }

  @Transactional
  public StayResponse completeStay(Long stayId, CompleteStayRequest request) {
    Stay stay =
        stayRepository
            .findById(stayId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Stay not found: " + stayId));

    if (stay.getStatus() != StayStatus.BOOKED) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Only BOOKED stays can be completed (current status: " + stay.getStatus() + ")");
    }

    String rawCode = request != null ? request.loyaltyCode() : null;
    String trimmedCode = rawCode != null ? rawCode.trim() : "";

    int discount = 0;
    String appliedCode = null;

    if (!trimmedCode.isEmpty()) {
      if (!LOYALTY_CODE_PAW10.equals(trimmedCode)) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST, "Invalid loyalty code: " + trimmedCode);
      }
      if (stay.getNights() < 2) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST, "Loyalty code PAW10 requires a stay of at least 2 nights");
      }
      int rawDiscount = (int) Math.round(stay.getTotalPrice() * 0.10);
      discount = Math.min(rawDiscount, MAX_PAW10_DISCOUNT);
      appliedCode = LOYALTY_CODE_PAW10;
    }

    int finalAmount = stay.getTotalPrice() + stay.getTotalFee() - discount;

    stay.setDiscount(discount);
    stay.setFinalAmount(finalAmount);
    stay.setLoyaltyCode(appliedCode);
    stay.setStatus(StayStatus.COMPLETED);

    return StayResponse.fromEntity(stayRepository.save(stay));
  }

  private int calculateRescheduleFee(long daysBefore, int totalPrice) {
    if (daysBefore >= 3) {
      return 0;
    }
    if (daysBefore >= 1) {
      return (int) Math.round(totalPrice * 0.15);
    }
    return (int) Math.round(totalPrice * 0.30);
  }

  private String requireNonBlank(String value, String fieldName) {
    if (value == null || value.trim().isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must not be blank");
    }
    return value.trim();
  }

  private KennelType parseKennelType(String rawKennelType) {
    if (rawKennelType == null || rawKennelType.trim().isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "kennelType is required");
    }
    String trimmed = rawKennelType.trim();
    try {
      return KennelType.valueOf(trimmed);
    } catch (IllegalArgumentException ex) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Invalid kennelType '" + trimmed + "'. Allowed values: SMALL, LARGE");
    }
  }
}
