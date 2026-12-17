package com.pawcare.dto;

import java.util.List;

public record RescheduleHistoryResponse(
    Long stayId,
    String petName,
    int rescheduleCount,
    int totalFee,
    List<RescheduleLogResponse> history) {}
