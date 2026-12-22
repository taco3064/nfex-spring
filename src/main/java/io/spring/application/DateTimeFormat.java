package io.spring.application;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * The time format shown to clients: UTC ISO 8601 with exactly three fraction digits, for example
 * {@code 2026-12-22T12:00:00.000Z}. {@code Instant.toString()} is not used because it drops the
 * fraction when it is zero.
 */
public final class DateTimeFormat {

  public static final DateTimeFormatter ISO_MILLIS_UTC =
      DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC);

  private DateTimeFormat() {}

  public static String format(Instant instant) {
    return instant == null ? null : ISO_MILLIS_UTC.format(instant);
  }
}
