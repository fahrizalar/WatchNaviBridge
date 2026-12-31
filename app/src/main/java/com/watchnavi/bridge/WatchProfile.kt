package com.watchnavi.bridge

import android.content.Context
import android.content.SharedPreferences

enum class WatchProfile(
    val id: String,
    val displayName: String,
    val previewLabel: String,
    val defaultAscii: Boolean,
    val defaultLegacyRepost: Boolean,
    val guideText: String
) {
    UNIVERSAL(
        id = "universal",
        displayName = "Universal / Lawas",
        previewLabel = "UNIVERSAL / LAWAS",
        defaultAscii = true,
        defaultLegacyRepost = true,
        guideText = "• Cocok untuk smartwatch lawas & semua aplikasi (Da Fit, FitPro, VeryFit, GloryFit, Zepp Life, Gadgetbridge, dll).\n" +
            "• Buka aplikasi smartwatch Anda → Notifikasi Aplikasi (atau 'Aplikasi Lain / Other Apps').\n" +
            "• AKTIFKAN 'WatchNavi Bridge' & NONAKTIFKAN 'Maps'.\n" +
            "• Gunakan simbol ASCII & Repost Notifikasi agar terbaca di jam lawas."
    ),
    REDMI(
        id = "redmi",
        displayName = "Redmi / Xiaomi",
        previewLabel = "REDMI / MI FITNESS",
        defaultAscii = true,
        defaultLegacyRepost = false,
        guideText = "• Buka aplikasi Mi Fitness (atau Zepp Life) → Perangkat → Notifikasi Aplikasi.\n" +
            "• AKTIFKAN 'WatchNavi Bridge'.\n" +
            "• NONAKTIFKAN 'Maps' agar notifikasi tidak muncul ganda.\n" +
            "• Jika jam Redmi/Mi Band lawas tidak bergetar saat belokan berubah, aktifkan 'Mode App Lawas'."
    ),
    AMAZFIT(
        id = "amazfit",
        displayName = "Amazfit (Zepp)",
        previewLabel = "AMAZFIT / ZEPP",
        defaultAscii = false,
        defaultLegacyRepost = false,
        guideText = "• Buka aplikasi Zepp (atau Zepp Life) → Profil → Perangkat → Notifikasi & Pengingat → Notifikasi Aplikasi.\n" +
            "• AKTIFKAN 'WatchNavi Bridge' & NONAKTIFKAN 'Maps'.\n" +
            "• Untuk Amazfit seri lawas (Bip/GTR 1/Band), aktifkan 'Simbol ASCII' jika panah terlihat kotak (□)."
    ),
    HUAWEI(
        id = "huawei",
        displayName = "Huawei / Honor",
        previewLabel = "HUAWEI HEALTH",
        defaultAscii = false,
        defaultLegacyRepost = true,
        guideText = "• Buka aplikasi Huawei Health → Perangkat → Notifikasi.\n" +
            "• AKTIFKAN notifikasi untuk 'WatchNavi Bridge' & NONAKTIFKAN 'Maps'.\n" +
            "• Mode Repost Notifikasi aktif secara default agar Huawei Health selalu meneruskan setiap perubahan belokan."
    );

    companion object {
        fun fromId(id: String?): WatchProfile {
            return entries.firstOrNull { it.id == id } ?: UNIVERSAL
        }
    }
}

object WatchPrefs {
    private const val PREFS_NAME = "watch_navi_prefs"
    private const val KEY_PROFILE = "profile"
    private const val KEY_USE_ASCII = "use_ascii_arrows"
    private const val KEY_LEGACY_REPOST = "legacy_repost_mode"

    private fun prefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun getProfile(context: Context): WatchProfile {
        return WatchProfile.fromId(prefs(context).getString(KEY_PROFILE, WatchProfile.UNIVERSAL.id))
    }

    fun selectProfile(context: Context, profile: WatchProfile) {
        prefs(context).edit()
            .putString(KEY_PROFILE, profile.id)
            .putBoolean(KEY_USE_ASCII, profile.defaultAscii)
            .putBoolean(KEY_LEGACY_REPOST, profile.defaultLegacyRepost)
            .apply()
    }

    fun useAsciiArrows(context: Context): Boolean {
        val p = prefs(context)
        if (!p.contains(KEY_USE_ASCII)) {
            return getProfile(context).defaultAscii
        }
        return p.getBoolean(KEY_USE_ASCII, true)
    }

    fun setUseAsciiArrows(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_USE_ASCII, enabled).apply()
    }

    fun isLegacyRepostMode(context: Context): Boolean {
        val p = prefs(context)
        if (!p.contains(KEY_LEGACY_REPOST)) {
            return getProfile(context).defaultLegacyRepost
        }
        return p.getBoolean(KEY_LEGACY_REPOST, true)
    }

    fun setLegacyRepostMode(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_LEGACY_REPOST, enabled).apply()
    }
}
