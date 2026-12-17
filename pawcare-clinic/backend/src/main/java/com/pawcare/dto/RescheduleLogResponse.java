package com.pawcare.dto;

import com.pawcare.entity.RescheduleLog;

public record RescheduleLogResponse(
    Long id,
    Long stayId,
    String oldDate,
    String newDate,
    int daysBefore,
    int fee,
    String rescheduledAt) {

  public static RescheduleLogResponse fromEntity(RescheduleLog log) {
    return new RescheduleLogResponse(
        log.getId(),
        log.getStayId(),
        log.getOldDate().toString(),
        log.getNewDate().toString(),
        log.getDaysBefore(),
        log.getFee(),
        log.getRescheduledAt().toString());
  }
}
