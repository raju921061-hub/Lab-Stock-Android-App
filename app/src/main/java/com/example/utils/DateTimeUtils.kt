package com.example.utils

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateTimeUtils {
  private val timeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)

  private val dateShortFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)

  private val dateTimeShortFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd MMM yyyy, h:mm a", Locale.ENGLISH)

  private val transactionDateTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd MMMM yyyy — h:mm a", Locale.ENGLISH)

  private val fileStampFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyyMMdd_HHmm", Locale.US)

  private val monthDisplayFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

  fun resolveTransactionZone(
    zoneId: String,
    offsetSeconds: Int,
    fallbackZone: ZoneId = ZoneId.systemDefault(),
  ): ZoneId {
    if (zoneId.isNotBlank()) {
      runCatching { return ZoneId.of(zoneId) }
      return runCatching { ZoneOffset.ofTotalSeconds(offsetSeconds) }.getOrElse { fallbackZone }
    }
    if (offsetSeconds != 0) {
      return runCatching { ZoneOffset.ofTotalSeconds(offsetSeconds) }.getOrElse { fallbackZone }
    }
    return fallbackZone
  }

  fun transactionZonedDateTime(
    timestamp: Long,
    zoneId: String = "",
    offsetSeconds: Int = 0,
    fallbackZone: ZoneId = ZoneId.systemDefault(),
  ): ZonedDateTime =
    Instant.ofEpochMilli(timestamp).atZone(resolveTransactionZone(zoneId, offsetSeconds, fallbackZone))

  fun formatTime(
    timestamp: Long,
    zoneId: String = "",
    offsetSeconds: Int = 0,
    fallbackZone: ZoneId = ZoneId.systemDefault(),
  ): String =
    transactionZonedDateTime(timestamp, zoneId, offsetSeconds, fallbackZone)
      .format(timeFormatter)
      .uppercase(Locale.ENGLISH)

  fun formatDate(
    timestamp: Long,
    zoneId: String = "",
    offsetSeconds: Int = 0,
    fallbackZone: ZoneId = ZoneId.systemDefault(),
  ): String =
    transactionZonedDateTime(timestamp, zoneId, offsetSeconds, fallbackZone)
      .format(dateShortFormatter)

  fun formatDateTime(
    timestamp: Long,
    zoneId: String = "",
    offsetSeconds: Int = 0,
    fallbackZone: ZoneId = ZoneId.systemDefault(),
  ): String =
    transactionZonedDateTime(timestamp, zoneId, offsetSeconds, fallbackZone)
      .format(dateTimeShortFormatter)

  fun formatTransactionDateTime(
    timestamp: Long,
    zoneId: String = "",
    offsetSeconds: Int = 0,
    fallbackZone: ZoneId = ZoneId.systemDefault(),
  ): String =
    transactionZonedDateTime(timestamp, zoneId, offsetSeconds, fallbackZone)
      .format(transactionDateTimeFormatter)

  fun formatFileStamp(
    timestamp: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault(),
  ): String = Instant.ofEpochMilli(timestamp).atZone(zoneId).format(fileStampFormatter)

  fun monthRange(
    year: Int,
    monthZeroBased: Int,
    zoneId: ZoneId = ZoneId.systemDefault(),
  ): Pair<Long, Long> {
    val ym = YearMonth.of(year, monthZeroBased + 1)
    val startMillis = ym.atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
    val endMillis =
      ym.plusMonths(1).atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
    return startMillis to endMillis
  }

  fun monthDisplayLabel(year: Int, monthZeroBased: Int): String =
    LocalDate.of(year, monthZeroBased + 1, 1).format(monthDisplayFormatter)
}
