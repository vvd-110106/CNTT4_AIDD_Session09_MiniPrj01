package com.pawcare.service;

import com.pawcare.exception.ApiException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;

public final class DateParser {
  private static final Pattern ISO_DATE_PATTERN = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}$");
  private static final DateTimeFormatter STRICT_ISO_DATE =
      DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

  private DateParser() {}

  public static LocalDate parseStrictDate(String rawValue, String fieldName) {
    if (rawValue == null || rawValue.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " is required");
    }
    String trimmed = rawValue.trim();
    if (!ISO_DATE_PATTERN.matcher(trimmed).matches()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, fieldName + " must follow YYYY-MM-DD format");
    }
    try {
      return LocalDate.parse(trimmed, STRICT_ISO_DATE);
    } catch (DateTimeParseException ex) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, fieldName + " is not a valid calendar date: " + trimmed);
    }
  }
}
