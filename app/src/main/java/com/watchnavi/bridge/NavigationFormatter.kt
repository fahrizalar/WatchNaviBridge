package com.watchnavi.bridge

import kotlin.math.roundToInt

/**
 * Formatted navigation cue tailored for the Redmi Watch 5 Active (2.0" 320x385 LCD)
 * notification HUD using pure 7-bit ASCII symbols so no missing-glyph boxes appear.
 */
data class WatchCue(
    val arrow: String,
    val distanceLabel: String,
    val actionLabel: String,
    val streetName: String,
    val etaText: String,
    val distanceMeters: Int?,
    val watchTitle: String,
    val watchBody: String
)

object NavigationFormatter {

    private val DISTANCE_REGEX = Regex("""(\d+(?:[.,]\d+)?)\s*(km|m|ft|mi)\b""", RegexOption.IGNORE_CASE)
    private val MILESTONES_METERS = listOf(1000, 500, 300, 150, 50, 20)

    fun parseAndFormat(
        rawTitle: String,
        rawText: String,
        rawSubText: String,
        useAscii: Boolean = true
    ): WatchCue? {
        val combined = listOf(rawTitle, rawText, rawSubText)
            .filter { it.isNotBlank() }
            .joinToString(" | ")
        if (combined.isBlank()) return null

        val lower = combined.lowercase()
        val (arrow, actionLabel) = detectManeuver(lower, useAscii)
        val distanceMatch = DISTANCE_REGEX.find(rawTitle) ?: DISTANCE_REGEX.find(rawText)
        val distanceMeters = distanceMatch?.let { parseMeters(it.groupValues[1], it.groupValues[2]) }
        val distanceLabel = distanceMatch?.let {
            "${it.groupValues[1].replace(',', '.')} ${it.groupValues[2].lowercase()}"
        } ?: ""

        val streetName = extractStreetName(rawTitle, rawText, useAscii)
        val etaText = formatEtaIndonesian(rawSubText, useAscii)

        val watchTitle = buildString {
            append(arrow)
            if (distanceLabel.isNotBlank()) {
                append(" ")
                append(distanceLabel)
            }
            if (actionLabel.isNotBlank()) {
                append(" | ")
                append(actionLabel)
            }
        }.take(34)

        val watchBody = buildString {
            if (streetName.isNotBlank()) {
                append("Jalan: ")
                append(streetName.take(44))
            }
            if (etaText.isNotBlank()) {
                if (isNotEmpty()) append("\n")
                append("Tiba: ")
                append(etaText.take(36))
            }
            if (isEmpty()) {
                append(sanitizeText(rawText.ifBlank { rawTitle }, useAscii).take(60))
            }
        }

        return WatchCue(
            arrow = arrow,
            distanceLabel = distanceLabel,
            actionLabel = actionLabel,
            streetName = streetName,
            etaText = etaText,
            distanceMeters = distanceMeters,
            watchTitle = watchTitle,
            watchBody = watchBody
        )
    }

    /**
     * Determines whether a new cue should trigger a watch vibration/alert.
     * Prevents spamming the Redmi Watch 5 Active every second as distance ticks down.
     */
    fun shouldNotifyWatch(previous: WatchCue?, current: WatchCue): Boolean {
        if (previous == null) return true
        if (previous.arrow != current.arrow || previous.actionLabel != current.actionLabel) {
            return true
        }
        if (previous.streetName != current.streetName && current.streetName.isNotBlank()) {
            return true
        }

        val prevDist = previous.distanceMeters
        val currDist = current.distanceMeters
        if (prevDist != null && currDist != null) {
            val prevBucket = milestoneBucket(prevDist)
            val currBucket = milestoneBucket(currDist)
            if (currBucket != prevBucket && currDist < prevDist) {
                return true
            }
        }
        return false
    }

    private fun milestoneBucket(meters: Int): Int {
        for ((index, threshold) in MILESTONES_METERS.withIndex()) {
            if (meters >= threshold) return index
        }
        return MILESTONES_METERS.size
    }

    private fun parseMeters(valueStr: String, unit: String): Int? {
        val value = valueStr.replace(',', '.').toDoubleOrNull() ?: return null
        return when (unit.lowercase()) {
            "km" -> (value * 1000).roundToInt()
            "m" -> value.roundToInt()
            "mi" -> (value * 1609.34).roundToInt()
            "ft" -> (value * 0.3048).roundToInt()
            else -> null
        }
    }

    private fun detectManeuver(lower: String, useAscii: Boolean): Pair<String, String> {
        return when {
            lower.contains("tiba") || lower.contains("arrived") || lower.contains("destination") ->
                (if (useAscii) "[OK]" else "✓") to "SAMPAI TUJUAN"
            lower.contains("putar balik") || lower.contains("u-turn") ->
                (if (useAscii) "[U]" else "↻") to "PUTAR BALIK"
            lower.contains("bundaran") || lower.contains("roundabout") ->
                (if (useAscii) "(O)" else "◎") to "BUNDARAN"
            lower.contains("belok tajam ke kanan") || lower.contains("sharp right") ->
                (if (useAscii) ">>" else "↱") to "KANAN TAJAM"
            lower.contains("belok tajam ke kiri") || lower.contains("sharp left") ->
                (if (useAscii) "<<" else "↰") to "KIRI TAJAM"
            lower.contains("serong kanan") || lower.contains("slight right") || lower.contains("keep right") ->
                (if (useAscii) "/>" else "↗") to "SERONG KANAN"
            lower.contains("serong kiri") || lower.contains("slight left") || lower.contains("keep left") ->
                (if (useAscii) "<\\" else "↖") to "SERONG KIRI"
            lower.contains("kanan") || lower.contains("right") ->
                (if (useAscii) "->" else "→") to "BELOK KANAN"
            lower.contains("kiri") || lower.contains("left") ->
                (if (useAscii) "<-" else "←") to "BELOK KIRI"
            lower.contains("keluar") || lower.contains("exit") || lower.contains("ramp") ->
                (if (useAscii) "/>" else "↗") to "KELUAR JALUR"
            lower.contains("lurus") || lower.contains("head") || lower.contains("continue") || lower.contains("straight") ->
                (if (useAscii) "^" else "↑") to "TERUS LURUS"
            else ->
                (if (useAscii) "*" else "◆") to "IKUTI JALAN"
        }
    }

    private fun extractStreetName(rawTitle: String, rawText: String, useAscii: Boolean): String {
        val candidate = if (rawText.isNotBlank()) rawText else rawTitle
        val cleaned = DISTANCE_REGEX.replace(candidate, "")
            .replace(Regex("""^(ke|menuju|onto|toward|towards|in)\s+""", RegexOption.IGNORE_CASE), "")
            .trim(' ', '-', '•', ',', '|')
        return sanitizeText(cleaned, useAscii)
    }

    private fun formatEtaIndonesian(rawSubText: String, useAscii: Boolean): String {
        var text = sanitizeText(rawSubText.trim(), useAscii)
        if (text.isBlank()) return ""
        text = text
            .replace(Regex("""\bETA\b[:\s]*""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\bmin\b""", RegexOption.IGNORE_CASE), "mnt")
            .replace(Regex("""\bhr\b""", RegexOption.IGNORE_CASE), "jam")
            .replace(Regex("""\bhrs\b""", RegexOption.IGNORE_CASE), "jam")
            .trim()
        return text
    }

    private fun sanitizeText(input: String, useAscii: Boolean): String {
        val normalized = input
            .replace("•", "-")
            .replace("·", "-")
            .replace("—", "-")
            .replace("–", "-")
        val filtered = if (useAscii) {
            normalized.replace(Regex("""[^\x20-\x7E]"""), "")
        } else {
            normalized.replace(Regex("""[\p{So}\p{Cn}]"""), "")
        }
        return filtered
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
    }
}
