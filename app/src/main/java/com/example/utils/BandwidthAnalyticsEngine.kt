package com.example.utils

import com.example.model.BandwidthBucket
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

object BandwidthAnalyticsEngine {

    private const val HOUR_MS = 3_600_000L
    private const val DAY_MS = 86_400_000L

    fun currentHourEpochKey(nowMs: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun currentDayEpochKey(nowMs: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    private fun formatHourLabel(epochMs: Long): String {
        val sdf = SimpleDateFormat("HH:00", Locale.US)
        return sdf.format(Date(epochMs))
    }

    private fun formatDayLabel(epochMs: Long): String {
        val sdf = SimpleDateFormat("EEE", Locale.US)
        return sdf.format(Date(epochMs))
    }

    /**
     * Generates a clean 24-hour baseline history only on first launch before local traffic
     * buckets have been persisted, aligned to the current wall clock and [seedTodayMb].
     */
    fun buildInitialHourlyBuckets(
        nowMs: Long = System.currentTimeMillis(),
        seedTodayMb: Double = 48.6
    ): List<BandwidthBucket> {
        val currentHour = currentHourEpochKey(nowMs)
        // Diurnal traffic weights (overnight low, midday & evening peaks)
        val hourlyCurve = listOf(
            6.2, 4.1, 2.8, 1.9, 1.5, 2.4,
            5.8, 11.4, 18.6, 24.2, 21.5, 27.8,
            34.5, 29.1, 22.4, 26.8, 38.2, 46.5,
            52.4, 61.8, 54.2, 42.6, 28.9, 18.4
        )
        return (23 downTo 0).map { hoursAgo ->
            val key = currentHour - hoursAgo * HOUR_MS
            val cal = Calendar.getInstance().apply { timeInMillis = key }
            val hourOfDay = cal.get(Calendar.HOUR_OF_DAY)
            val baseTotal = if (hoursAgo == 0) {
                (seedTodayMb * 0.28).coerceIn(8.0, 68.0)
            } else {
                hourlyCurve[hourOfDay % 24]
            }
            val down = round2(baseTotal * 0.78)
            val up = round2(baseTotal * 0.22)
            BandwidthBucket(
                label = formatHourLabel(key),
                epochKey = key,
                downloadMb = down,
                uploadMb = up
            )
        }
    }

    /**
     * Generates a clean 7-day baseline history on first launch aligned to the current calendar week.
     */
    fun buildInitialDailyBuckets(
        nowMs: Long = System.currentTimeMillis(),
        seedTodayMb: Double = 48.6
    ): List<BandwidthBucket> {
        val todayKey = currentDayEpochKey(nowMs)
        val weeklyTotals = listOf(412.5, 586.2, 498.4, 672.8, 814.3, 938.6)
        return (6 downTo 0).map { daysAgo ->
            val key = todayKey - daysAgo * DAY_MS
            val total = if (daysAgo == 0) {
                seedTodayMb.coerceAtLeast(48.6)
            } else {
                weeklyTotals[(6 - daysAgo).coerceIn(0, weeklyTotals.lastIndex)]
            }
            BandwidthBucket(
                label = formatDayLabel(key),
                epochKey = key,
                downloadMb = round2(total * 0.79),
                uploadMb = round2(total * 0.21)
            )
        }
    }

    fun buildEmptyHourlyBuckets(nowMs: Long = System.currentTimeMillis()): List<BandwidthBucket> {
        val currentHour = currentHourEpochKey(nowMs)
        return (23 downTo 0).map { hoursAgo ->
            val key = currentHour - hoursAgo * HOUR_MS
            BandwidthBucket(formatHourLabel(key), key, 0.0, 0.0)
        }
    }

    fun buildEmptyDailyBuckets(nowMs: Long = System.currentTimeMillis()): List<BandwidthBucket> {
        val todayKey = currentDayEpochKey(nowMs)
        return (6 downTo 0).map { daysAgo ->
            val key = todayKey - daysAgo * DAY_MS
            BandwidthBucket(formatDayLabel(key), key, 0.0, 0.0)
        }
    }

    /**
     * Rolls the 24-hour and 7-day sliding windows forward to match [nowMs] and adds
     * live session [downloadDeltaMb] and [uploadDeltaMb] to the active buckets.
     */
    fun reconcileAndAddDelta(
        hourly: List<BandwidthBucket>,
        daily: List<BandwidthBucket>,
        downloadDeltaMb: Double,
        uploadDeltaMb: Double,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<List<BandwidthBucket>, List<BandwidthBucket>> {
        val currentHour = currentHourEpochKey(nowMs)
        val todayKey = currentDayEpochKey(nowMs)

        val hourlyByKey = hourly.associateBy { it.epochKey }
        val nextHourly = (23 downTo 0).map { hoursAgo ->
            val key = currentHour - hoursAgo * HOUR_MS
            val existing = hourlyByKey[key]
            val addDown = if (hoursAgo == 0) downloadDeltaMb else 0.0
            val addUp = if (hoursAgo == 0) uploadDeltaMb else 0.0
            BandwidthBucket(
                label = formatHourLabel(key),
                epochKey = key,
                downloadMb = round2((existing?.downloadMb ?: 0.0) + addDown),
                uploadMb = round2((existing?.uploadMb ?: 0.0) + addUp)
            )
        }

        val dailyByKey = daily.associateBy { it.epochKey }
        val nextDaily = (6 downTo 0).map { daysAgo ->
            val key = todayKey - daysAgo * DAY_MS
            val existing = dailyByKey[key]
            val addDown = if (daysAgo == 0) downloadDeltaMb else 0.0
            val addUp = if (daysAgo == 0) uploadDeltaMb else 0.0
            BandwidthBucket(
                label = formatDayLabel(key),
                epochKey = key,
                downloadMb = round2((existing?.downloadMb ?: 0.0) + addDown),
                uploadMb = round2((existing?.uploadMb ?: 0.0) + addUp)
            )
        }

        return nextHourly to nextDaily
    }

    fun formatDataVolume(mb: Double): String {
        return when {
            mb >= 1024.0 -> String.format(Locale.US, "%.2f GB", mb / 1024.0)
            mb >= 100.0 -> String.format(Locale.US, "%.0f MB", mb)
            mb >= 10.0 -> String.format(Locale.US, "%.1f MB", mb)
            else -> String.format(Locale.US, "%.2f MB", mb.coerceAtLeast(0.0))
        }
    }

    private fun round2(value: Double): Double = (value * 100.0).roundToLong() / 100.0
}
