package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM user_accounts WHERE uid = :uid LIMIT 1")
    fun observeUser(uid: String): Flow<UserAccountEntity?>

    @Query("SELECT * FROM user_accounts WHERE uid = :uid LIMIT 1")
    suspend fun getUser(uid: String): UserAccountEntity?

    @Query("SELECT * FROM user_accounts WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): UserAccountEntity?

    @Query("SELECT * FROM user_accounts ORDER BY createdAtMillis DESC")
    fun observeAllUsers(): Flow<List<UserAccountEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: UserAccountEntity)

    @Update
    suspend fun updateUser(user: UserAccountEntity)

    @Query("UPDATE user_accounts SET frozen = :frozen WHERE uid = :uid")
    suspend fun setUserFrozen(uid: String, frozen: Boolean)
}

@Dao
interface GameDao {
    @Query("SELECT * FROM games WHERE active = 1 ORDER BY minLevel ASC, rewardCoins DESC")
    fun observeActiveGames(): Flow<List<GameItemEntity>>

    @Query("SELECT * FROM games ORDER BY minLevel ASC, title ASC")
    fun observeAllGames(): Flow<List<GameItemEntity>>

    @Query("SELECT * FROM games WHERE id = :id LIMIT 1")
    suspend fun getGameById(id: String): GameItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGame(game: GameItemEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(games: List<GameItemEntity>)

    @Query("DELETE FROM games WHERE id = :id")
    suspend fun deleteGame(id: String)
}

@Dao
interface MissionDao {
    @Query("SELECT * FROM missions WHERE active = 1 ORDER BY dailyChallenge DESC, rewardCoins DESC")
    fun observeActiveMissions(): Flow<List<MissionEntity>>

    @Query("SELECT * FROM missions ORDER BY dailyChallenge DESC, title ASC")
    fun observeAllMissions(): Flow<List<MissionEntity>>

    @Query("SELECT * FROM missions WHERE id = :id LIMIT 1")
    suspend fun getMissionById(id: String): MissionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMission(mission: MissionEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllMissions(missions: List<MissionEntity>)

    @Query("DELETE FROM missions WHERE id = :id")
    suspend fun deleteMission(id: String)

    @Query("SELECT * FROM mission_progress WHERE userId = :userId AND dateKey = :dateKey")
    fun observeProgressForDate(userId: String, dateKey: String): Flow<List<MissionProgressEntity>>

    @Query("SELECT * FROM mission_progress WHERE id = :id LIMIT 1")
    suspend fun getProgress(id: String): MissionProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: MissionProgressEntity)

    @Query("SELECT COUNT(*) FROM mission_progress WHERE userId = :userId AND dateKey = :dateKey AND claimed = 1")
    fun observeCompletedTaskCountForDate(userId: String, dateKey: String): Flow<Int>
}

@Dao
interface AchievementDao {
    @Query("SELECT * FROM achievements ORDER BY rewardCoins ASC")
    fun observeAchievements(): Flow<List<AchievementEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(achievements: List<AchievementEntity>)

    @Query("SELECT * FROM user_achievements WHERE userId = :userId")
    fun observeUserAchievements(userId: String): Flow<List<UserAchievementEntity>>

    @Query("SELECT * FROM user_achievements WHERE userId = :userId AND achievementId = :achievementId LIMIT 1")
    suspend fun getUserAchievement(userId: String, achievementId: String): UserAchievementEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUserAchievement(entry: UserAchievementEntity)
}

@Dao
interface LedgerDao {
    @Query("SELECT * FROM coin_transactions WHERE userId = :userId ORDER BY timestampMillis DESC LIMIT 100")
    fun observeUserTransactions(userId: String): Flow<List<CoinTransactionEntity>>

    @Query("SELECT * FROM coin_transactions ORDER BY timestampMillis DESC LIMIT 150")
    fun observeAllTransactions(): Flow<List<CoinTransactionEntity>>

    @Query("SELECT * FROM coin_transactions WHERE referenceKey = :referenceKey LIMIT 1")
    suspend fun getByReferenceKey(referenceKey: String): CoinTransactionEntity?

    @Query("SELECT COUNT(*) FROM coin_transactions WHERE userId = :userId AND dateKey = :dateKey AND description LIKE :prefix")
    suspend fun countDailyClaimsByPrefix(userId: String, dateKey: String, prefix: String): Int

    @Query("SELECT COALESCE(SUM(amount), 0) FROM coin_transactions WHERE userId = :userId AND dateKey = :dateKey AND amount > 0")
    fun observeDailyEarned(userId: String, dateKey: String): Flow<Long>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM coin_transactions WHERE userId = :userId AND dateKey = :dateKey AND type = :type AND amount > 0")
    fun observeDailyEarnedByType(userId: String, dateKey: String, type: String): Flow<Long>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM coin_transactions WHERE dateKey = :dateKey AND amount > 0")
    fun observePlatformDailyEarned(dateKey: String): Flow<Long>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM coin_transactions WHERE monthKey = :monthKey AND amount > 0")
    fun observePlatformMonthlyEarned(monthKey: String): Flow<Long>

    @Query("SELECT * FROM coin_transactions WHERE userId = :userId AND timestampMillis >= :sinceMillis ORDER BY timestampMillis DESC")
    suspend fun getRecentTransactionsSince(userId: String, sinceMillis: Long): List<CoinTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTransaction(tx: CoinTransactionEntity)
}

@Dao
interface RedemptionDao {
    @Query("SELECT * FROM redemption_requests WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeUserRedemptions(userId: String): Flow<List<RedemptionRequestEntity>>

    @Query("SELECT * FROM redemption_requests ORDER BY createdAtMillis DESC")
    fun observeAllRedemptions(): Flow<List<RedemptionRequestEntity>>

    @Query("SELECT * FROM redemption_requests WHERE id = :id LIMIT 1")
    suspend fun getRedemptionById(id: String): RedemptionRequestEntity?

    @Query("SELECT COALESCE(SUM(coins), 0) FROM redemption_requests WHERE userId = :userId AND dateKey = :dateKey AND status IN ('PENDING', 'PROCESSING', 'SUCCESS')")
    fun observeUserDailyRedeemed(userId: String, dateKey: String): Flow<Long>

    @Query("SELECT COALESCE(SUM(coins), 0) FROM redemption_requests WHERE userId = :userId AND status IN ('PENDING', 'PROCESSING')")
    fun observeUserPendingCoins(userId: String): Flow<Long>

    @Query("SELECT COUNT(*) FROM redemption_requests WHERE userId = :userId AND status IN ('PENDING', 'PROCESSING')")
    fun observeUserPendingCount(userId: String): Flow<Int>

    @Query("SELECT COALESCE(SUM(coins), 0) FROM redemption_requests WHERE monthKey = :monthKey AND status = 'SUCCESS'")
    fun observePlatformMonthlyRedeemed(monthKey: String): Flow<Long>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRedemption(request: RedemptionRequestEntity)

    @Update
    suspend fun updateRedemption(request: RedemptionRequestEntity)
}

@Dao
interface GiftCardDao {
    @Query("SELECT * FROM gift_card_inventory ORDER BY denominationCoins ASC, addedAtMillis DESC")
    fun observeAllGiftCards(): Flow<List<GiftCardInventoryEntity>>

    @Query("SELECT * FROM gift_card_inventory WHERE denominationCoins = :denomination AND status = 'AVAILABLE' ORDER BY addedAtMillis ASC LIMIT 1")
    suspend fun getAvailableCardForDenomination(denomination: Long): GiftCardInventoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGiftCard(card: GiftCardInventoryEntity)

    @Update
    suspend fun updateGiftCard(card: GiftCardInventoryEntity)
}

@Dao
interface FraudAlertDao {
    @Query("SELECT * FROM anti_fraud_alerts ORDER BY resolved ASC, createdAtMillis DESC")
    fun observeAlerts(): Flow<List<AntiFraudAlertEntity>>

    @Insert
    suspend fun insertAlert(alert: AntiFraudAlertEntity)

    @Query("UPDATE anti_fraud_alerts SET resolved = 1 WHERE id = :alertId")
    suspend fun resolveAlert(alertId: Long)
}

@Dao
interface RewardsTransactionDao {
    @Transaction
    suspend fun awardCoinsAtomically(
        userDao: UserDao,
        ledgerDao: LedgerDao,
        fraudDao: FraudAlertDao,
        userId: String,
        type: TransactionType,
        coins: Long,
        xpGain: Int,
        referenceKey: String,
        description: String,
        dateKey: String,
        monthKey: String,
        incrementGamesPlayed: Boolean = false
    ): UserAccountEntity {
        require(coins > 0) { "Reward coins must be positive." }
        val user = userDao.getUser(userId) ?: error("User account not found.")
        require(!user.frozen) { "Account is temporarily frozen pending security review." }

        val existing = ledgerDao.getByReferenceKey(referenceKey)
        require(existing == null) { "Duplicate reward claim blocked by anti-fraud ledger." }

        val now = System.currentTimeMillis()
        val recentClaims = ledgerDao.getRecentTransactionsSince(userId, now - 60_000L)
            .count { it.amount > 0 }
        if (recentClaims >= 6) {
            fraudDao.insertAlert(
                AntiFraudAlertEntity(
                    userId = userId,
                    userName = user.displayName,
                    severity = "HIGH",
                    reason = "High-Frequency Reward Velocity",
                    details = "$recentClaims reward claims within 60 seconds (ref: $referenceKey)."
                )
            )
        }

        val totalXp = user.xp + xpGain
        val newLevel = 1 + (totalXp / 100)
        val newBalance = user.coinBalance + coins
        val updatedUser = user.copy(
            level = maxOf(user.level, newLevel),
            xp = totalXp,
            coinBalance = newBalance,
            lifetimeEarned = user.lifetimeEarned + coins,
            gamesPlayedCount = user.gamesPlayedCount + if (incrementGamesPlayed) 1 else 0
        )
        userDao.updateUser(updatedUser)
        ledgerDao.insertTransaction(
            CoinTransactionEntity(
                userId = userId,
                type = type.name,
                amount = coins,
                balanceAfter = newBalance,
                referenceKey = referenceKey,
                description = description,
                dateKey = dateKey,
                monthKey = monthKey,
                timestampMillis = now
            )
        )
        return updatedUser
    }

    @Transaction
    suspend fun submitRedemptionAtomically(
        userDao: UserDao,
        ledgerDao: LedgerDao,
        redemptionDao: RedemptionDao,
        request: RedemptionRequestEntity
    ) {
        val user = userDao.getUser(request.userId) ?: error("User account not found.")
        require(!user.frozen) { "Account is frozen. Withdrawals are suspended." }
        require(request.coins > 0) { "Invalid redemption amount." }
        require(user.coinBalance >= request.coins) {
            "Insufficient coin balance. Available: ${user.coinBalance} Coins."
        }

        val newBalance = user.coinBalance - request.coins
        val updatedUser = user.copy(
            coinBalance = newBalance,
            pendingCoins = user.pendingCoins + request.coins
        )
        userDao.updateUser(updatedUser)
        redemptionDao.insertRedemption(request)
        ledgerDao.insertTransaction(
            CoinTransactionEntity(
                userId = user.uid,
                type = TransactionType.REDEEM_HOLD.name,
                amount = -request.coins,
                balanceAfter = newBalance,
                referenceKey = "redeem_hold_${request.id}",
                description = "Withdrawal request (${request.method}) • ₹${request.rupeeValue}",
                dateKey = request.dateKey,
                monthKey = request.monthKey,
                timestampMillis = request.createdAtMillis
            )
        )
    }

    @Transaction
    suspend fun resolveRedemptionAtomically(
        userDao: UserDao,
        ledgerDao: LedgerDao,
        redemptionDao: RedemptionDao,
        giftCardDao: GiftCardDao,
        requestId: String,
        targetStatus: RedemptionStatus,
        providerReferenceId: String,
        adminNote: String,
        dateKey: String,
        monthKey: String
    ) {
        val existing = redemptionDao.getRedemptionById(requestId)
            ?: error("Withdrawal request not found.")
        val currentStatus = RedemptionStatus.valueOf(existing.status)
        require(currentStatus == RedemptionStatus.PENDING || currentStatus == RedemptionStatus.PROCESSING) {
            "This withdrawal is already finalized (${currentStatus.label})."
        }
        val user = userDao.getUser(existing.userId) ?: error("User account not found.")
        val now = System.currentTimeMillis()

        when (targetStatus) {
            RedemptionStatus.PROCESSING -> {
                redemptionDao.updateRedemption(
                    existing.copy(
                        status = RedemptionStatus.PROCESSING.name,
                        providerReferenceId = providerReferenceId,
                        adminNote = adminNote,
                        updatedAtMillis = now
                    )
                )
            }
            RedemptionStatus.SUCCESS -> {
                var assignedCode = existing.assignedGiftCode
                if (existing.method == RedemptionMethod.GOOGLE_PLAY.name && assignedCode.isBlank()) {
                    val card = giftCardDao.getAvailableCardForDenomination(existing.coins)
                        ?: error("No available ₹${existing.rupeeValue} Google Play Gift Code in inventory. Add one first.")
                    giftCardDao.updateGiftCard(
                        card.copy(
                            status = "ASSIGNED",
                            assignedToUserId = existing.userId,
                            assignedRequestId = existing.id
                        )
                    )
                    assignedCode = card.giftCode
                }
                val newPending = (user.pendingCoins - existing.coins).coerceAtLeast(0L)
                userDao.updateUser(
                    user.copy(
                        pendingCoins = newPending,
                        lifetimeRedeemed = user.lifetimeRedeemed + existing.coins
                    )
                )
                redemptionDao.updateRedemption(
                    existing.copy(
                        status = RedemptionStatus.SUCCESS.name,
                        assignedGiftCode = assignedCode,
                        providerReferenceId = providerReferenceId.ifBlank { "SETTLED-${existing.id.take(8).uppercase()}" },
                        adminNote = adminNote,
                        updatedAtMillis = now
                    )
                )
            }
            RedemptionStatus.FAILED, RedemptionStatus.REJECTED -> {
                val newPending = (user.pendingCoins - existing.coins).coerceAtLeast(0L)
                val refundedBalance = user.coinBalance + existing.coins
                userDao.updateUser(
                    user.copy(
                        coinBalance = refundedBalance,
                        pendingCoins = newPending
                    )
                )
                redemptionDao.updateRedemption(
                    existing.copy(
                        status = targetStatus.name,
                        providerReferenceId = providerReferenceId,
                        adminNote = adminNote,
                        updatedAtMillis = now
                    )
                )
                ledgerDao.insertTransaction(
                    CoinTransactionEntity(
                        userId = user.uid,
                        type = TransactionType.REDEEM_REFUND.name,
                        amount = existing.coins,
                        balanceAfter = refundedBalance,
                        referenceKey = "redeem_refund_${existing.id}",
                        description = "Refund for ${targetStatus.label.lowercase()} withdrawal (${existing.method})",
                        dateKey = dateKey,
                        monthKey = monthKey,
                        timestampMillis = now
                    )
                )
            }
            RedemptionStatus.PENDING -> error("Cannot transition back to PENDING.")
        }
    }
}
