package com.pawcare.dto;

import com.pawcare.entity.Stay;

public record StayResponse(
    Long id,
    String petName,
    String ownerName,
    String kennelType,
    String checkInDate,
    int nights,
    int totalPrice,
    int rescheduleCount,
    int totalFee,
    int discount,
    Integer finalAmount,
    String loyaltyCode,
    String status) {

  public static StayResponse fromEntity(Stay stay) {
    return new StayResponse(
        stay.getId(),
        stay.getPetName(),
        stay.getOwnerName(),
        stay.getKennelType().name(),
        stay.getCheckInDate().toString(),
        stay.getNights(),
        stay.getTotalPrice(),
        stay.getRescheduleCount(),
        stay.getTotalFee(),
        stay.getDiscount(),
        stay.getFinalAmount(),
        stay.getLoyaltyCode(),
        stay.getStatus().name());
  }
}
