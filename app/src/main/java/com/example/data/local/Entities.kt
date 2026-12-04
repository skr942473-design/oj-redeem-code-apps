package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class UserRole {
    PLAYER,
    ADMIN
}

enum class GameCategory(val label: String) {
    REFLEX("Reflex"),
    MEMORY("Memory"),
    LOGIC("Logic"),
    CAMPAIGN("Campaigns")
}

enum class TransactionType(val label: String, val isCredit: Boolean) {
    EARN_GAME("Game Reward", true),
    EARN_MISSION("Daily Mission", true),
    EARN_CHALLENGE("Daily Challenge", true),
    EARN_ACHIEVEMENT("Achievement", true),
    EARN_CAMPAIGN("Verified Campaign", true),
    REDEEM_HOLD("Withdrawal Hold", false),
    REDEEM_REFUND("Withdrawal Refund", true),
    ADMIN_ADJUST("Admin Adjustment", true)
}

enum class RedemptionMethod(
    val displayName: String,
    val minCoins: Long,
    val processingTime: String,
    val inputHint: String
) {
    GOOGLE_PLAY(
        displayName = "Google Play Gift Code",
        minCoins = 10L,
        processingTime = "24–48 hrs (Code Delivery)",
        inputHint = "Delivery Email"
    ),
    UPI(
        displayName = "UPI",
        minCoins = 10L,
        processingTime = "24–48 hrs (NPCI Settlement)",
        inputHint = "UPI ID (e.g. player@okaxis)"
    ),
    PAYTM(
        displayName = "Paytm",
        minCoins = 10L,
        processingTime = "24–48 hrs (Wallet Transfer)",
        inputHint = "10-digit Paytm Number"
    ),
    BANK_TRANSFER(
        displayName = "Bank Transfer",
        minCoins = 100L,
        processingTime = "24–48 hrs (IMPS / NEFT)",
        inputHint = "Bank Account Number"
    )
}

enum class RedemptionStatus(val label: String) {
    PENDING("Pending"),
    PROCESSING("Processing"),
    SUCCESS("Successful"),
    FAILED("Failed"),
    REJECTED("Rejected")
}

data class RedeemPlan(
    val coins: Long,
    val rupees: Long
)

object RedeemCatalog {
    val plans = listOf(
        RedeemPlan(10L, 10L),
        RedeemPlan(20L, 20L),
        RedeemPlan(50L, 50L),
        RedeemPlan(100L, 100L),
        RedeemPlan(200L, 200L),
        RedeemPlan(500L, 500L),
        RedeemPlan(1_000L, 1_000L),
        RedeemPlan(5_000L, 5_000L),
        RedeemPlan(10_000L, 10_000L)
    )
}

@Entity(tableName = "user_accounts")
data class UserAccountEntity(
    @PrimaryKey val uid: String,
    val displayName: String,
    val email: String,
    val phone: String,
    val role: String = UserRole.PLAYER.name,
    val level: Int = 1,
    val xp: Int = 0,
    val coinBalance: Long = 0L,
    val pendingCoins: Long = 0L,
    val lifetimeEarned: Long = 0L,
    val lifetimeRedeemed: Long = 0L,
    val gamesPlayedCount: Int = 0,
    val streakDays: Int = 0,
    val lastCheckInDate: String = "",
    val frozen: Boolean = false,
    val ageVerified: Boolean = true,
    val otpVerified: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "games")
data class GameItemEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val description: String,
    val rewardCoins: Long,
    val xpReward: Int,
    val minLevel: Int = 1,
    val maxDailyClaims: Int = 5,
    val playableInApp: Boolean = true,
    val campaignPackageName: String = "",
    val campaignStoreUrl: String = "",
    val active: Boolean = true
)

@Entity(tableName = "missions")
data class MissionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val missionType: String,
    val targetCount: Int,
    val rewardCoins: Long,
    val xpReward: Int,
    val dailyChallenge: Boolean = false,
    val active: Boolean = true
)

@Entity(
    tableName = "mission_progress",
    indices = [Index(value = ["userId", "missionId", "dateKey"], unique = true)]
)
data class MissionProgressEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val missionId: String,
    val dateKey: String,
    val currentCount: Int = 0,
    val claimed: Boolean = false,
    val claimedAtMillis: Long? = null
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val metricType: String,
    val requiredValue: Int,
    val rewardCoins: Long
)

@Entity(
    tableName = "user_achievements",
    indices = [Index(value = ["userId", "achievementId"], unique = true)]
)
data class UserAchievementEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val achievementId: String,
    val unlockedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "coin_transactions",
    indices = [
        Index(value = ["referenceKey"], unique = true),
        Index(value = ["userId", "dateKey"])
    ]
)
data class CoinTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: String,
    val type: String,
    val amount: Long,
    val balanceAfter: Long,
    val referenceKey: String,
    val description: String,
    val dateKey: String,
    val monthKey: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "redemption_requests",
    indices = [Index(value = ["userId", "createdAtMillis"])]
)
data class RedemptionRequestEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val userName: String,
    val method: String,
    val coins: Long,
    val rupeeValue: Long,
    val destinationMasked: String,
    val accountHolderName: String = "",
    val ifscCode: String = "",
    val status: String = RedemptionStatus.PENDING.name,
    val assignedGiftCode: String = "",
    val providerReferenceId: String = "",
    val adminNote: String = "",
    val dateKey: String,
    val monthKey: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "gift_card_inventory")
data class GiftCardInventoryEntity(
    @PrimaryKey val id: String,
    val denominationCoins: Long,
    val giftCode: String,
    val status: String = "AVAILABLE",
    val assignedToUserId: String = "",
    val assignedRequestId: String = "",
    val addedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "anti_fraud_alerts")
data class AntiFraudAlertEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: String,
    val userName: String,
    val severity: String,
    val reason: String,
    val details: String,
    val resolved: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class DailyReportSummary(
    val dateKey: String,
    val totalCoinsEarned: Long = 0L,
    val gameCoinsEarned: Long = 0L,
    val missionCoinsEarned: Long = 0L,
    val totalCoinsRedeemed: Long = 0L,
    val pendingWithdrawalCoins: Long = 0L,
    val pendingWithdrawalCount: Int = 0,
    val completedTasksCount: Int = 0,
    val currentLevel: Int = 1,
    val currentXp: Int = 0
)

data class MonthlyReportSummary(
    val monthKey: String,
    val totalCoinsEarned: Long = 0L,
    val totalCoinsRedeemed: Long = 0L,
    val successfulPayoutsCount: Int = 0,
    val pendingPayoutsCount: Int = 0,
    val rejectedOrFailedCount: Int = 0
)
