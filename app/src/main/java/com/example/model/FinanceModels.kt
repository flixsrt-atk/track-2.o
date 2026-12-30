package com.example.model

enum class AccountKind(val key: String, val label: String) {
    BANK("bank", "Bank"),
    CASH("cash", "Cash"),
    BKASH("bkash", "bKash"),
    CARD("card", "Card"),
    CUSTOM("custom", "Custom");

    companion object {
        fun fromKey(key: String?): AccountKind =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: CUSTOM
    }
}

data class AccountBucket(
    val id: String,
    val name: String,
    val balance: Double,
    val isCore: Boolean,
    val kind: AccountKind,
)

enum class TransactionType(val key: String) {
    EXPENSE("expense"),
    INCOME("income"),
    TRANSFER("transfer");

    companion object {
        fun fromKey(key: String?): TransactionType =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: EXPENSE
    }
}

data class TransactionItem(
    val id: String,
    val type: TransactionType,
    val amount: Double,
    val accountId: String,
    val toAccountId: String? = null,
    val viaLabel: String? = null,
    val category: String,
    val note: String,
    val createdAtIso: String,
    val dateKey: String,
)

enum class LoanDirection(val key: String) {
    LENT("lent"),
    BORROWED("borrowed");

    companion object {
        fun fromKey(key: String?): LoanDirection =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: LENT
    }
}

data class LoanEntry(
    val id: String,
    val personName: String,
    val direction: LoanDirection,
    val amount: Double,
    val note: String,
    val dateKey: String,
    val settled: Boolean,
    val settledAtIso: String? = null,
    val createdAtIso: String,
)

data class SavingsGoal(
    val id: String,
    val name: String,
    val targetAmount: Double,
    val savedAmount: Double,
    val createdAtIso: String,
)

enum class ThemeBrightnessMode(val key: String, val label: String) {
    FOLLOW_SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromKey(key: String?): ThemeBrightnessMode =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: FOLLOW_SYSTEM
    }
}

enum class AppTextScale(val key: String, val label: String, val multiplier: Float) {
    NORMAL("normal", "Normal", 1.0f),
    LARGE("large", "Large", 1.2f),
    EXTRA_LARGE("extra_large", "XL", 1.4f);

    companion object {
        fun fromKey(key: String?): AppTextScale =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: NORMAL
    }
}

enum class ThemePreset(
    val id: String,
    val label: String,
    val seedArgb: Int,
    val isExtra: Boolean = false,
) {
    // 5 core presets (always visible)
    OCEAN("ocean", "Ocean", 0xFF1F6FB2.toInt()),
    AMBER("amber", "Amber", 0xFFB26A00.toInt()),
    BERRY("berry", "Berry", 0xFFB03A5B.toInt()),
    VIOLET("violet", "Violet", 0xFF6A4FB8.toInt()),
    SLATE("slate", "Slate", 0xFF4B5E6B.toInt()),

    // 6 extra presets (shown under "More Colour Options")
    RED("red", "Red", 0xFFC62828.toInt(), isExtra = true),
    GREEN("green", "Green", 0xFF2E7D32.toInt(), isExtra = true),
    TEAL("teal", "Teal", 0xFF00796B.toInt(), isExtra = true),
    INDIGO("indigo", "Indigo", 0xFF3949AB.toInt(), isExtra = true),
    PINK("pink", "Pink", 0xFFC2185B.toInt(), isExtra = true),
    YELLOW("yellow", "Yellow", 0xFFB8860B.toInt(), isExtra = true);

    companion object {
        val corePresets: List<ThemePreset> = entries.filter { !it.isExtra }
        val extraPresets: List<ThemePreset> = entries.filter { it.isExtra }

        fun fromId(id: String?): ThemePreset? =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) }
    }
}

sealed interface ColorSource {
    data object Default : ColorSource
    data class Preset(val preset: ThemePreset) : ColorSource
    data class Custom(val seedArgb: Int) : ColorSource
    data object SystemWallpaper : ColorSource
    data class Photo(val seedArgb: Int) : ColorSource

    fun serialize(): String = when (this) {
        Default -> "default"
        is Preset -> "preset:${preset.id}"
        is Custom -> "custom:$seedArgb"
        SystemWallpaper -> "wallpaper"
        is Photo -> "photo:$seedArgb"
    }

    companion object {
        fun deserialize(wire: String?): ColorSource {
            if (wire.isNullOrBlank() || wire == "default") return Default
            if (wire == "wallpaper") return SystemWallpaper
            if (wire.startsWith("preset:")) {
                val preset = ThemePreset.fromId(wire.removePrefix("preset:"))
                return if (preset != null) Preset(preset) else Default
            }
            if (wire.startsWith("custom:")) {
                val argb = wire.removePrefix("custom:").toIntOrNull()
                return if (argb != null) Custom(argb) else Default
            }
            if (wire.startsWith("photo:")) {
                val argb = wire.removePrefix("photo:").toIntOrNull()
                return if (argb != null) Photo(argb) else Default
            }
            return Default
        }
    }
}

data class ThemeSettings(
    val photoOpacity: Float = 0.22f,
    val photoBlurDp: Float = 4f,
    val audioVolume: Float = 0.45f,
    val audioAutoResume: Boolean = true,
    val soundEffectsEnabled: Boolean = true,
    val brightnessMode: ThemeBrightnessMode = ThemeBrightnessMode.FOLLOW_SYSTEM,
    val colorSource: ColorSource = ColorSource.Default,
    val textScale: AppTextScale = AppTextScale.NORMAL,
    val moreColorOptionsExpanded: Boolean = false,
    val photoPath: String? = null,
    val photoName: String? = null,
    val audioPath: String? = null,
    val audioName: String? = null,
)

data class FinanceSettings(
    val monthlyBudget: Double = 35000.0,
    val monthlySavingsTarget: Double = 8000.0,
    val manualDailyBudget: Double = 900.0,
    val autoDailyBudget: Boolean = true,
    val cardLinkedToAccountId: String = "bank",
    val theme: ThemeSettings = ThemeSettings(),
)

data class GoogleDriveBackupState(
    val isSignedIn: Boolean = false,
    val email: String? = null,
    val displayName: String? = null,
    val photoUrl: String? = null,
    val dailyBackupEnabled: Boolean = true,
    val driveFolderId: String? = null,
    val driveFileId: String? = null,
    val lastBackupEpochMs: Long? = null,
    val lastBackupIso: String? = null,
    val lastBackupSizeBytes: Long? = null,
    val lastError: String? = null,
)

enum class NavTab(val label: String) {
    HOME("Home"),
    LOANS("Loans"),
    PROFILE("Profile"),
}

enum class QuickSource(val title: String, val viaLabel: String?) {
    CASH("Cash Expense", null),
    BKASH("bKash Expense", null),
    CARD("Card Expense", "Card"),
}

val EXPENSE_CATEGORIES = listOf(
    "Food & Tea",
    "Transport",
    "Groceries",
    "Bills & Recharge",
    "Shopping",
    "Health",
    "Education",
    "Family",
    "Other",
)

val DEFAULT_CORE_ACCOUNTS = listOf(
    AccountBucket(id = "bank", name = "Bank", balance = 0.0, isCore = true, kind = AccountKind.BANK),
    AccountBucket(id = "cash", name = "Cash", balance = 0.0, isCore = true, kind = AccountKind.CASH),
    AccountBucket(id = "bkash", name = "bKash", balance = 0.0, isCore = true, kind = AccountKind.BKASH),
)

/**
 * Single source of truth for resolving which bucket the quick "Card" expense button
 * and Home shortcut target. Fixes the duplicate lookup inconsistency from the web app.
 */
fun resolveCardAccount(accounts: List<AccountBucket>, cardLinkedToAccountId: String): AccountBucket? {
    val dedicated = accounts.firstOrNull {
        it.kind == AccountKind.CARD || it.name.equals("Card", ignoreCase = true)
    }
    if (dedicated != null) return dedicated
    return accounts.firstOrNull { it.id == cardLinkedToAccountId }
        ?: accounts.firstOrNull { it.id == "bank" }
        ?: accounts.firstOrNull()
}

fun hasDedicatedCardAccount(accounts: List<AccountBucket>): Boolean =
    accounts.any { it.kind == AccountKind.CARD || it.name.equals("Card", ignoreCase = true) }

fun roundMoney(value: Double): Double =
    if (value.isFinite()) kotlin.math.round(value * 100.0) / 100.0 else 0.0
