package com.pawcare.config;

import java.time.LocalDate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class SystemClock {
  private final LocalDate today;

  public SystemClock(@Value("${pawcare.today:2026-12-20}") String configuredToday) {
    this.today = LocalDate.parse(configuredToday.trim());
  }

  public LocalDate today() {
    return today;
  }
}
