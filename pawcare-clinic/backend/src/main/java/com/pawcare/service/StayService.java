package com.pawcare.service;

import com.pawcare.config.SystemClock;
import com.pawcare.dto.CreateStayRequest;
import com.pawcare.dto.StayResponse;
import com.pawcare.entity.KennelType;
import com.pawcare.entity.Stay;
import com.pawcare.entity.StayStatus;
import com.pawcare.exception.ApiException;
import com.pawcare.repository.StayRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StayService {
  public static final int MAX_CAPACITY_PER_TYPE = 4;
  private static final int MIN_NIGHTS = 1;
  private static final int MAX_NIGHTS = 30;

  private final StayRepository stayRepository;
  private final SystemClock systemClock;

  public StayService(StayRepository stayRepository, SystemClock systemClock) {
    this.stayRepository = stayRepository;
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
