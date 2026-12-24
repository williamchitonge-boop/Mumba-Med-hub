package com.example.cloud

import android.content.Context
import android.os.Build
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

/** Single source of truth for device identity, student access codes, Pro unlocking, and daily AI credits. */
object AccessManager {
    private const val PREFS = "medhub_access_prefs"
    private const val KEY_DEVICE_ID = "device_id"

    fun getOrCreateDeviceId(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_DEVICE_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val generated = "dev_" + UUID.randomUUID().toString().replace("-", "").take(16)
        prefs.edit().putString(KEY_DEVICE_ID, generated).apply()
        return generated
    }

    fun currentDeviceName(): String {
        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        return when {
            model.isBlank() -> "Android Device"
            model.startsWith(manufacturer, ignoreCase = true) -> model
            manufacturer.isNotBlank() -> "${manufacturer.replaceFirstChar { it.uppercase() }} $model"
            else -> model
        }.take(60)
    }

    /** Generates a stable human-readable approval code like MH-4829 from Firebase UID. */
    fun studentCodeFor(uid: String): String {
        if (uid.isBlank()) return "MH-0000"
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val h1 = abs(uid.hashCode())
        val h2 = abs((uid.reversed() + "_mh").hashCode())
        val c1 = chars[h1 % chars.length]
        val c2 = chars[(h1 / 7) % chars.length]
        val c3 = chars[h2 % chars.length]
        val c4 = chars[(h2 / 11) % chars.length]
        return "MH-$c1$c2$c3$c4"
    }

    fun isPromoCurrentlyActive(config: AccessConfig, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!config.promoActive) return false
        return config.promoEndsAtMillis == 0L || config.promoEndsAtMillis > nowMs
    }

    fun isGlobalFreeMode(config: AccessConfig, nowMs: Long = System.currentTimeMillis()): Boolean {
        return config.accessMode != "monetized" || isPromoCurrentlyActive(config, nowMs)
    }

    fun hasActivePersonalPro(entitlement: UserEntitlement?, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (entitlement == null || !entitlement.isPremium) return false
        return entitlement.expiresAtMillis == 0L || entitlement.expiresAtMillis > nowMs
    }

    /** True when the user can open premium content without restriction (honoring 2-device cap). */
    fun isProUnlocked(
        config: AccessConfig,
        entitlement: UserEntitlement?,
        isAdmin: Boolean,
        currentDeviceId: String,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (isAdmin) return true
        if (isGlobalFreeMode(config, nowMs)) return true
        if (!hasActivePersonalPro(entitlement, nowMs)) return false
        val devices = entitlement?.approvedDeviceIds.orEmpty()
        return devices.isEmpty() || currentDeviceId.isBlank() || currentDeviceId in devices
    }

    fun isContentLocked(
        accessTier: String,
        config: AccessConfig,
        entitlement: UserEntitlement?,
        isAdmin: Boolean,
        currentDeviceId: String,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (accessTier != "premium") return false
        return !isProUnlocked(config, entitlement, isAdmin, currentDeviceId, nowMs)
    }

    fun remainingAiCredits(
        config: AccessConfig,
        entitlement: UserEntitlement?,
        usedToday: Int,
        isAdmin: Boolean,
        currentDeviceId: String,
        nowMs: Long = System.currentTimeMillis()
    ): Int? {
        // null means unlimited
        if (isProUnlocked(config, entitlement, isAdmin, currentDeviceId, nowMs)) return null
        return (config.dailyFreeAiCredits - usedToday).coerceAtLeast(0)
    }

    fun isDeviceCapBlocked(
        entitlement: UserEntitlement?,
        config: AccessConfig,
        currentDeviceId: String,
        isAdmin: Boolean
    ): Boolean {
        if (isAdmin || !hasActivePersonalPro(entitlement)) return false
        val devices = entitlement?.approvedDeviceIds.orEmpty()
        return devices.size >= config.maxDevices && currentDeviceId.isNotBlank() && currentDeviceId !in devices
    }

    fun formatDateMillis(ms: Long): String {
        if (ms <= 0L) return "No expiry"
        return SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(ms))
    }

    fun statusBadgeLabel(
        config: AccessConfig,
        entitlement: UserEntitlement?,
        usedToday: Int,
        isAdmin: Boolean,
        currentDeviceId: String,
        nowMs: Long = System.currentTimeMillis()
    ): String = when {
        isAdmin -> "Admin · Unlimited"
        isPromoCurrentlyActive(config, nowMs) -> "Promo Free"
        config.accessMode != "monetized" -> "Free Mode"
        hasActivePersonalPro(entitlement, nowMs) && !isDeviceCapBlocked(entitlement, config, currentDeviceId, false) -> "MEDHUB Pro"
        hasActivePersonalPro(entitlement, nowMs) -> "Device Limit"
        else -> {
            val rem = (config.dailyFreeAiCredits - usedToday).coerceAtLeast(0)
            "$rem/${config.dailyFreeAiCredits} AI left"
        }
    }
}
