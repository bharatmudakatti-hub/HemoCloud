package com.hemocloud.app.util

import java.time.Instant
import java.time.temporal.ChronoUnit

fun computeNextEligibleMillis(lastDonationMillis: Long): Long {
    return Instant.ofEpochMilli(lastDonationMillis).plus(90, ChronoUnit.DAYS).toEpochMilli()
}
