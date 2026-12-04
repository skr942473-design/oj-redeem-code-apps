package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import com.example.data.local.*
import com.example.data.network.OtpDispatchRequest
import com.example.data.network.PayoutSubmitRequest
import com.example.data.network.RewardBackendApi
import com.example.data.security.SecurityUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Locale
import java.util.UUID

private val Context.ojDataStore by preferencesDataStore(name = "oj_redeem_prefs")

data class OtpChallengeResult(
    val challengeHash: String,
    val demoPreviewCode: String?,
    val providerNotice: String
)

class RewardRepository(
    private val context: Context,
    private val db: OjDatabase
) {
    private val userDao = db.userDao()
    private val gameDao = db.gameDao()
    private val missionDao = db.missionDao()
    private val achievementDao = db.achievementDao()
    private val ledgerDao = db.ledgerDao()
    private val redemptionDao = db.redemptionDao()
    private val giftCardDao = db.giftCardDao()
    private val fraudDao = db.fraudAlertDao()
    private val txDao = db.rewardsTransactionDao()

    private val backendApi: RewardBackendApi? by lazy {
        val url = runCatching {
            BuildConfig::class.java.getField("REWARD_API_BASE_URL").get(null) as? String
        }.getOrNull().orEmpty().let { if (it == "UNCONFIGURED") "" else it }
        RewardBackendApi.createIfConfigured(url)
    }

    private val paymentKey: String by lazy {
        runCatching {
            BuildConfig::class.java.getField("PAYMENT_PROVIDER_KEY").get(null) as? String
        }.getOrNull().orEmpty().let { if (it == "UNCONFIGURED") "" else it }
    }

    private val otpKey: String by lazy {
        runCatching {
            BuildConfig::class.java.getField("OTP_PROVIDER_KEY").get(null) as? String
        }.getOrNull().orEmpty().let { if (it == "UNCONFIGURED") "" else it }
    }

    private object PrefKeys {
        val ACTIVE_UID = stringPreferencesKey("active_uid")
        val ADMIN_SALT = stringPreferencesKey("admin_salt")
        val ADMIN_HASH = stringPreferencesKey("admin_hash")
    }

    val activeUidFlow: Flow<String?> = context.ojDataStore.data.map { prefs ->
        prefs[PrefKeys.ACTIVE_UID]
    }

    val isAdminPasscodeConfiguredFlow: Flow<Boolean> = context.ojDataStore.data.map { prefs ->
        !prefs[PrefKeys.ADMIN_HASH].isNullOrBlank() && !prefs[PrefKeys.ADMIN_SALT].isNullOrBlank()
    }

    fun observeUser(uid: String): Flow<UserAccountEntity?> = userDao.observeUser(uid)
    fun observeAllUsers(): Flow<List<UserAccountEntity>> = userDao.observeAllUsers()
    fun observeActiveGames(): Flow<List<GameItemEntity>> = gameDao.observeActiveGames()
    fun observeAllGames(): Flow<List<GameItemEntity>> = gameDao.observeAllGames()
    fun observeActiveMissions(): Flow<List<MissionEntity>> = missionDao.observeActiveMissions()
    fun observeAllMissions(): Flow<List<MissionEntity>> = missionDao.observeAllMissions()
    fun observeMissionProgress(uid: String, dateKey: String): Flow<List<MissionProgressEntity>> =
        missionDao.observeProgressForDate(uid, dateKey)
    fun observeAchievements(): Flow<List<AchievementEntity>> = achievementDao.observeAchievements()
    fun observeUserAchievements(uid: String): Flow<List<UserAchievementEntity>> =
        achievementDao.observeUserAchievements(uid)
    fun observeUserTransactions(uid: String): Flow<List<CoinTransactionEntity>> =
        ledgerDao.observeUserTransactions(uid)
    fun observeAllTransactions(): Flow<List<CoinTransactionEntity>> = ledgerDao.observeAllTransactions()
    fun observeUserRedemptions(uid: String): Flow<List<RedemptionRequestEntity>> =
        redemptionDao.observeUserRedemptions(uid)
    fun observeAllRedemptions(): Flow<List<RedemptionRequestEntity>> =
        redemptionDao.observeAllRedemptions()
    fun observeGiftCards(): Flow<List<GiftCardInventoryEntity>> = giftCardDao.observeAllGiftCards()
    fun observeFraudAlerts(): Flow<List<AntiFraudAlertEntity>> = fraudDao.observeAlerts()

    fun observeDailyReport(uid: String, dateKey: String): Flow<DailyReportSummary> {
        return combine(
            userDao.observeUser(uid),
            ledgerDao.observeDailyEarned(uid, dateKey),
            ledgerDao.observeDailyEarnedByType(uid, dateKey, TransactionType.EARN_GAME.name),
            ledgerDao.observeDailyEarnedByType(uid, dateKey, TransactionType.EARN_MISSION.name),
            ledgerDao.observeDailyEarnedByType(uid, dateKey, TransactionType.EARN_CHALLENGE.name),
            redemptionDao.observeUserDailyRedeemed(uid, dateKey),
            redemptionDao.observeUserPendingCoins(uid),
            redemptionDao.observeUserPendingCount(uid),
            missionDao.observeCompletedTaskCountForDate(uid, dateKey)
        ) { values ->
            val user = values[0] as? UserAccountEntity
            val totalEarned = values[1] as Long
            val gameEarned = values[2] as Long
            val missionEarned = (values[3] as Long) + (values[4] as Long)
            val dailyRedeemed = values[5] as Long
            val pendingCoins = values[6] as Long
            val pendingCount = values[7] as Int
            val tasksCount = values[8] as Int
            DailyReportSummary(
                dateKey = dateKey,
                totalCoinsEarned = totalEarned,
                gameCoinsEarned = gameEarned,
                missionCoinsEarned = missionEarned,
                totalCoinsRedeemed = dailyRedeemed,
                pendingWithdrawalCoins = pendingCoins,
                pendingWithdrawalCount = pendingCount,
                completedTasksCount = tasksCount,
                currentLevel = user?.level ?: 1,
                currentXp = user?.xp ?: 0
            )
        }
    }

    fun observeMonthlyReport(monthKey: String): Flow<MonthlyReportSummary> {
        return combine(
            ledgerDao.observePlatformMonthlyEarned(monthKey),
            redemptionDao.observePlatformMonthlyRedeemed(monthKey),
            redemptionDao.observeAllRedemptions()
        ) { earned, redeemed, allRedemptions ->
            val monthlyList = allRedemptions.filter { it.monthKey == monthKey }
            MonthlyReportSummary(
                monthKey = monthKey,
                totalCoinsEarned = earned,
                totalCoinsRedeemed = redeemed,
                successfulPayoutsCount = monthlyList.count { it.status == RedemptionStatus.SUCCESS.name },
                pendingPayoutsCount = monthlyList.count {
                    it.status == RedemptionStatus.PENDING.name || it.status == RedemptionStatus.PROCESSING.name
                },
                rejectedOrFailedCount = monthlyList.count {
                    it.status == RedemptionStatus.REJECTED.name || it.status == RedemptionStatus.FAILED.name
                }
            )
        }
    }

    suspend fun requestOtpChallenge(phoneOrEmail: String): Result<OtpChallengeResult> {
        val clean = phoneOrEmail.trim()
        if (clean.isBlank()) return Result.failure(IllegalArgumentException("Enter a valid phone or email."))
        val api = backendApi
        if (api != null && otpKey.isNotBlank()) {
            return runCatching {
                api.sendOtp("Bearer $otpKey", OtpDispatchRequest(clean, "SMS_EMAIL"))
                val (code, hash) = SecurityUtils.generateOtpChallenge()
                OtpChallengeResult(
                    challengeHash = hash,
                    demoPreviewCode = null,
                    providerNotice = "OTP dispatched via configured authorized OTP provider."
                )
            }
        }
        val (code, hash) = SecurityUtils.generateOtpChallenge()
        return Result.success(
            OtpChallengeResult(
                challengeHash = hash,
                demoPreviewCode = code,
                providerNotice = "Offline MVP Verification: Enter code $code (configure REWARD_API_BASE_URL & OTP_PROVIDER_KEY in Secrets for live SMS/Email OTP)."
            )
        )
    }

    suspend fun signInOrRegister(
        displayName: String,
        email: String,
        phone: String,
        ageConfirmed: Boolean,
        enteredOtp: String,
        challengeHash: String
    ): Result<UserAccountEntity> = runCatching {
        val cleanName = displayName.trim()
        val cleanEmail = email.trim().lowercase(Locale.US)
        val cleanPhone = phone.trim()
        require(cleanName.length in 2..40) { "Name must be between 2 and 40 characters." }
        require(SecurityUtils.isValidEmail(cleanEmail)) { "Enter a valid email address." }
        require(SecurityUtils.isValidPhone(cleanPhone)) { "Enter a valid 10-digit Indian mobile number." }
        require(ageConfirmed) { "Please confirm you are 13+ (or have parental consent) and accept the terms." }
        require(SecurityUtils.verifyOtpHash(enteredOtp, challengeHash)) {
            "Invalid or expired OTP verification code."
        }

        val existing = userDao.getUserByEmail(cleanEmail)
        val account = existing?.copy(
            displayName = cleanName,
            phone = SecurityUtils.maskPhone(cleanPhone),
            otpVerified = true,
            ageVerified = true
        ) ?: UserAccountEntity(
            uid = "usr_${UUID.randomUUID().toString().replace("-", "").take(12)}",
            displayName = cleanName,
            email = cleanEmail,
            phone = SecurityUtils.maskPhone(cleanPhone),
            role = UserRole.PLAYER.name,
            level = 1,
            xp = 0,
            coinBalance = 0L,
            pendingCoins = 0L,
            lifetimeEarned = 0L,
            lifetimeRedeemed = 0L,
            ageVerified = true,
            otpVerified = true
        )
        userDao.upsertUser(account)
        context.ojDataStore.edit { prefs ->
            prefs[PrefKeys.ACTIVE_UID] = account.uid
        }
        account
    }

    suspend fun signOut() {
        context.ojDataStore.edit { prefs ->
            prefs.remove(PrefKeys.ACTIVE_UID)
        }
    }

    suspend fun claimAdminPasscode(newPasscode: String): Result<Unit> = runCatching {
        require(newPasscode.length in 6..32) { "Admin passcode must be 6–32 characters." }
        val existingHash = context.ojDataStore.data.first()[PrefKeys.ADMIN_HASH]
        require(existingHash.isNullOrBlank()) { "Admin passcode is already configured." }
        val salt = SecurityUtils.generateSaltHex()
        val hash = SecurityUtils.hashSaltedSecret(newPasscode, salt)
        context.ojDataStore.edit { prefs ->
            prefs[PrefKeys.ADMIN_SALT] = salt
            prefs[PrefKeys.ADMIN_HASH] = hash
        }
    }

    suspend fun verifyAdminPasscode(passcode: String): Result<Boolean> = runCatching {
        val prefs = context.ojDataStore.data.first()
        val salt = prefs[PrefKeys.ADMIN_SALT].orEmpty()
        val hash = prefs[PrefKeys.ADMIN_HASH].orEmpty()
        if (salt.isBlank() || hash.isBlank()) return@runCatching false
        val computed = SecurityUtils.hashSaltedSecret(passcode, salt)
        SecurityUtils.constantTimeEquals(computed, hash)
    }

    suspend fun performDailyCheckIn(userId: String): Result<Long> = runCatching {
        val today = SecurityUtils.todayDateKey()
        val month = SecurityUtils.currentMonthKey()
        val user = userDao.getUser(userId) ?: error("User not found.")
        require(!user.frozen) { "Account is frozen." }
        require(user.lastCheckInDate != today) { "Daily check-in already claimed today." }

        val mission = missionDao.getMissionById("mission_checkin")
        val coins = mission?.rewardCoins ?: 5L
        val xp = mission?.xpReward ?: 25
        val streakBonus = if (user.streakDays >= 2) 2L else 0L
        val totalCoins = coins + streakBonus

        val updated = txDao.awardCoinsAtomically(
            userDao = userDao,
            ledgerDao = ledgerDao,
            fraudDao = fraudDao,
            userId = userId,
            type = TransactionType.EARN_MISSION,
            coins = totalCoins,
            xpGain = xp,
            referenceKey = "checkin_${userId}_$today",
            description = "Daily Check-In (Streak Day ${user.streakDays + 1})",
            dateKey = today,
            monthKey = month
        )
        userDao.updateUser(
            updated.copy(
                streakDays = user.streakDays + 1,
                lastCheckInDate = today
            )
        )
        if (mission != null) {
            missionDao.upsertProgress(
                MissionProgressEntity(
                    id = "${userId}_${mission.id}_$today",
                    userId = userId,
                    missionId = mission.id,
                    dateKey = today,
                    currentCount = 1,
                    claimed = true,
                    claimedAtMillis = System.currentTimeMillis()
                )
            )
        }
        evaluateAndAwardAchievements(userId)
        totalCoins
    }

    suspend fun completeGameRound(
        userId: String,
        game: GameItemEntity,
        score: Int,
        durationMillis: Long,
        sessionToken: String
    ): Result<Long> = runCatching {
        val today = SecurityUtils.todayDateKey()
        val month = SecurityUtils.currentMonthKey()
        val user = userDao.getUser(userId) ?: error("User not found.")
        require(!user.frozen) { "Account is frozen pending review." }
        require(user.level >= game.minLevel) { "Requires Level ${game.minLevel} to play ${game.title}." }

        val (validTelemetry, reason) = SecurityUtils.validateGameplayTelemetry(durationMillis, score)
        if (!validTelemetry) {
            fraudDao.insertAlert(
                AntiFraudAlertEntity(
                    userId = userId,
                    userName = user.displayName,
                    severity = "MEDIUM",
                    reason = "Invalid Gameplay Telemetry",
                    details = "${game.title}: $reason"
                )
            )
            error(reason)
        }

        val claimsToday = ledgerDao.countDailyClaimsByPrefix(userId, today, "Game: ${game.title}%")
        require(claimsToday < game.maxDailyClaims) {
            "Daily reward limit reached for ${game.title} (${game.maxDailyClaims}/${game.maxDailyClaims}). Try another game!"
        }

        val performanceBonus = if (score >= 20) 2L else 0L
        val earnedCoins = game.rewardCoins + performanceBonus

        val updatedUser = txDao.awardCoinsAtomically(
            userDao = userDao,
            ledgerDao = ledgerDao,
            fraudDao = fraudDao,
            userId = userId,
            type = TransactionType.EARN_GAME,
            coins = earnedCoins,
            xpGain = game.xpReward,
            referenceKey = "game_${userId}_${game.id}_$sessionToken",
            description = "Game: ${game.title} (Score $score)",
            dateKey = today,
            monthKey = month,
            incrementGamesPlayed = true
        )

        incrementPlayMissions(userId, updatedUser.level, today)
        evaluateAndAwardAchievements(userId)
        earnedCoins
    }

    suspend fun claimVerifiedCampaign(
        userId: String,
        game: GameItemEntity,
        verificationToken: String
    ): Result<Long> = runCatching {
        val cleanToken = verificationToken.trim()
        require(cleanToken.length >= 6) {
            "Enter the 6+ character campaign verification ID shown after completing the partner task."
        }
        val today = SecurityUtils.todayDateKey()
        val month = SecurityUtils.currentMonthKey()
        txDao.awardCoinsAtomically(
            userDao = userDao,
            ledgerDao = ledgerDao,
            fraudDao = fraudDao,
            userId = userId,
            type = TransactionType.EARN_CAMPAIGN,
            coins = game.rewardCoins,
            xpGain = game.xpReward,
            referenceKey = "campaign_${userId}_${game.id}",
            description = "Campaign: ${game.title} (Ref: ${cleanToken.take(10)})",
            dateKey = today,
            monthKey = month
        )
        evaluateAndAwardAchievements(userId)
        game.rewardCoins
    }

    suspend fun claimMissionReward(userId: String, mission: MissionEntity): Result<Long> = runCatching {
        val today = SecurityUtils.todayDateKey()
        val month = SecurityUtils.currentMonthKey()
        if (mission.missionType == "DAILY_CHECKIN") {
            return performDailyCheckIn(userId)
        }
        val progressId = "${userId}_${mission.id}_$today"
        val progress = missionDao.getProgress(progressId)
        val user = userDao.getUser(userId) ?: error("User not found.")
        val currentValue = when (mission.missionType) {
            "REACH_LEVEL" -> user.level
            else -> progress?.currentCount ?: 0
        }
        require(currentValue >= mission.targetCount) {
            "Complete mission requirements first ($currentValue/${mission.targetCount})."
        }
        require(progress?.claimed != true) { "Mission reward already claimed today." }

        val type = if (mission.dailyChallenge) TransactionType.EARN_CHALLENGE else TransactionType.EARN_MISSION
        txDao.awardCoinsAtomically(
            userDao = userDao,
            ledgerDao = ledgerDao,
            fraudDao = fraudDao,
            userId = userId,
            type = type,
            coins = mission.rewardCoins,
            xpGain = mission.xpReward,
            referenceKey = "mission_${userId}_${mission.id}_$today",
            description = "${if (mission.dailyChallenge) "Challenge" else "Mission"}: ${mission.title}",
            dateKey = today,
            monthKey = month
        )
        missionDao.upsertProgress(
            MissionProgressEntity(
                id = progressId,
                userId = userId,
                missionId = mission.id,
                dateKey = today,
                currentCount = currentValue,
                claimed = true,
                claimedAtMillis = System.currentTimeMillis()
            )
        )
        evaluateAndAwardAchievements(userId)
        mission.rewardCoins
    }

    private suspend fun incrementPlayMissions(userId: String, userLevel: Int, dateKey: String) {
        val missions = missionDao.observeActiveMissions().first()
        for (mission in missions) {
            val progressId = "${userId}_${mission.id}_$dateKey"
            val existing = missionDao.getProgress(progressId)
            when (mission.missionType) {
                "PLAY_ROUNDS" -> {
                    val next = ((existing?.currentCount ?: 0) + 1).coerceAtMost(mission.targetCount)
                    missionDao.upsertProgress(
                        MissionProgressEntity(
                            id = progressId,
                            userId = userId,
                            missionId = mission.id,
                            dateKey = dateKey,
                            currentCount = next,
                            claimed = existing?.claimed ?: false,
                            claimedAtMillis = existing?.claimedAtMillis
                        )
                    )
                }
                "REACH_LEVEL" -> {
                    missionDao.upsertProgress(
                        MissionProgressEntity(
                            id = progressId,
                            userId = userId,
                            missionId = mission.id,
                            dateKey = dateKey,
                            currentCount = userLevel,
                            claimed = existing?.claimed ?: false,
                            claimedAtMillis = existing?.claimedAtMillis
                        )
                    )
                }
            }
        }
    }

    private suspend fun evaluateAndAwardAchievements(userId: String) {
        val user = userDao.getUser(userId) ?: return
        val achievements = achievementDao.observeAchievements().first()
        val today = SecurityUtils.todayDateKey()
        val month = SecurityUtils.currentMonthKey()
        for (ach in achievements) {
            val alreadyUnlocked = achievementDao.getUserAchievement(userId, ach.id) != null
            if (alreadyUnlocked) continue
            val metricValue = when (ach.metricType) {
                "GAMES_PLAYED" -> user.gamesPlayedCount
                "LEVEL_REACHED" -> user.level
                "TOTAL_COINS" -> user.lifetimeEarned.toInt()
                else -> 0
            }
            if (metricValue >= ach.requiredValue) {
                achievementDao.insertUserAchievement(
                    UserAchievementEntity(
                        id = "${userId}_${ach.id}",
                        userId = userId,
                        achievementId = ach.id
                    )
                )
                runCatching {
                    txDao.awardCoinsAtomically(
                        userDao = userDao,
                        ledgerDao = ledgerDao,
                        fraudDao = fraudDao,
                        userId = userId,
                        type = TransactionType.EARN_ACHIEVEMENT,
                        coins = ach.rewardCoins,
                        xpGain = 20,
                        referenceKey = "ach_${userId}_${ach.id}",
                        description = "Achievement Unlocked: ${ach.title}",
                        dateKey = today,
                        monthKey = month
                    )
                }
            }
        }
    }

    suspend fun submitRedemption(
        userId: String,
        plan: RedeemPlan,
        method: RedemptionMethod,
        destinationInput: String,
        accountHolderName: String,
        ifscCode: String
    ): Result<RedemptionRequestEntity> = runCatching {
        val user = userDao.getUser(userId) ?: error("User account not found.")
        require(plan in RedeemCatalog.plans) { "Selected plan is not valid." }
        require(plan.coins >= method.minCoins) {
            "${method.displayName} requires a minimum of ${method.minCoins} Coins (₹${method.minCoins})."
        }

        val cleanDest = destinationInput.trim()
        val cleanHolder = accountHolderName.trim()
        val cleanIfsc = ifscCode.trim().uppercase(Locale.US)
        val maskedDest = when (method) {
            RedemptionMethod.GOOGLE_PLAY -> {
                require(SecurityUtils.isValidEmail(cleanDest)) { "Enter a valid delivery email address." }
                cleanDest
            }
            RedemptionMethod.UPI -> {
                require(SecurityUtils.isValidUpiId(cleanDest)) { "Enter a valid UPI ID (e.g. name@okaxis)." }
                cleanDest
            }
            RedemptionMethod.PAYTM -> {
                require(SecurityUtils.isValidPhone(cleanDest)) { "Enter a valid 10-digit Paytm mobile number." }
                SecurityUtils.maskPhone(cleanDest)
            }
            RedemptionMethod.BANK_TRANSFER -> {
                require(cleanHolder.length >= 2) { "Enter account holder name." }
                require(SecurityUtils.isValidBankAccount(cleanDest)) { "Enter a valid 9–18 digit bank account number." }
                require(SecurityUtils.isValidIfsc(cleanIfsc)) { "Enter a valid 11-character IFSC code (e.g. HDFC0001234)." }
                SecurityUtils.maskAccountNumber(cleanDest)
            }
        }

        val today = SecurityUtils.todayDateKey()
        val month = SecurityUtils.currentMonthKey()
        val requestId = "wd_${UUID.randomUUID().toString().replace("-", "").take(10)}"

        val request = RedemptionRequestEntity(
            id = requestId,
            userId = userId,
            userName = user.displayName,
            method = method.name,
            coins = plan.coins,
            rupeeValue = plan.rupees,
            destinationMasked = maskedDest,
            accountHolderName = cleanHolder,
            ifscCode = cleanIfsc,
            status = RedemptionStatus.PENDING.name,
            adminNote = "Queued for verification (24–48 hrs).",
            dateKey = today,
            monthKey = month
        )

        txDao.submitRedemptionAtomically(userDao, ledgerDao, redemptionDao, request)

        // Optional authorized backend payout dispatch if configured via Secrets
        val api = backendApi
        if (api != null && paymentKey.isNotBlank()) {
            val remoteResp = runCatching {
                api.submitPayout(
                    bearerToken = "Bearer $paymentKey",
                    body = PayoutSubmitRequest(
                        requestId = requestId,
                        userId = userId,
                        method = method.name,
                        amountInr = plan.rupees,
                        destination = maskedDest
                    )
                )
            }.getOrNull()
            if (remoteResp != null) {
                redemptionDao.updateRedemption(
                    request.copy(
                        status = RedemptionStatus.PROCESSING.name,
                        providerReferenceId = remoteResp.providerReferenceId,
                        adminNote = "Submitted to authorized payout provider (${remoteResp.status}).",
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }
        }

        request
    }

    // --- Admin Panel Operations ---

    suspend fun adminProcessWithdrawal(
        requestId: String,
        targetStatus: RedemptionStatus,
        providerRef: String,
        adminNote: String
    ): Result<Unit> = runCatching {
        txDao.resolveRedemptionAtomically(
            userDao = userDao,
            ledgerDao = ledgerDao,
            redemptionDao = redemptionDao,
            giftCardDao = giftCardDao,
            requestId = requestId,
            targetStatus = targetStatus,
            providerReferenceId = providerRef.trim(),
            adminNote = adminNote.trim().ifBlank { "Updated by Admin" },
            dateKey = SecurityUtils.todayDateKey(),
            monthKey = SecurityUtils.currentMonthKey()
        )
    }

    suspend fun adminAddGiftCard(denominationCoins: Long, giftCode: String): Result<Unit> = runCatching {
        val cleanCode = giftCode.trim().uppercase(Locale.US)
        require(denominationCoins in RedeemCatalog.plans.map { it.coins }) { "Invalid denomination." }
        require(cleanCode.length in 8..32) { "Gift card code must be 8–32 characters." }
        giftCardDao.insertGiftCard(
            GiftCardInventoryEntity(
                id = "gc_${UUID.randomUUID().toString().replace("-", "").take(10)}",
                denominationCoins = denominationCoins,
                giftCode = cleanCode,
                status = "AVAILABLE"
            )
        )
    }

    suspend fun adminSaveGame(
        title: String,
        category: GameCategory,
        description: String,
        rewardCoins: Long,
        xpReward: Int,
        minLevel: Int,
        storeUrl: String
    ): Result<Unit> = runCatching {
        require(title.trim().length >= 3) { "Game title must be at least 3 characters." }
        require(rewardCoins in 1..500) { "Reward must be between 1 and 500 coins." }
        val isPlayable = category != GameCategory.CAMPAIGN
        gameDao.upsertGame(
            GameItemEntity(
                id = "game_${UUID.randomUUID().toString().replace("-", "").take(8)}",
                title = title.trim(),
                category = category.name,
                description = description.trim().ifBlank { "Verified skill challenge" },
                rewardCoins = rewardCoins,
                xpReward = xpReward.coerceIn(10, 500),
                minLevel = minLevel.coerceIn(1, 20),
                maxDailyClaims = if (isPlayable) 5 else 1,
                playableInApp = isPlayable,
                campaignStoreUrl = storeUrl.trim(),
                active = true
            )
        )
    }

    suspend fun adminDeleteGame(gameId: String): Result<Unit> = runCatching {
        gameDao.deleteGame(gameId)
    }

    suspend fun adminCreateMission(
        title: String,
        description: String,
        missionType: String,
        targetCount: Int,
        rewardCoins: Long,
        dailyChallenge: Boolean
    ): Result<Unit> = runCatching {
        require(title.trim().length >= 3) { "Mission title required." }
        require(rewardCoins in 1..500) { "Reward must be 1–500 coins." }
        missionDao.upsertMission(
            MissionEntity(
                id = "mission_${UUID.randomUUID().toString().replace("-", "").take(8)}",
                title = title.trim(),
                description = description.trim().ifBlank { "Complete mission requirements to earn rewards." },
                missionType = missionType,
                targetCount = targetCount.coerceIn(1, 20),
                rewardCoins = rewardCoins,
                xpReward = (rewardCoins * 4).toInt().coerceIn(20, 400),
                dailyChallenge = dailyChallenge,
                active = true
            )
        )
    }

    suspend fun adminDeleteMission(missionId: String): Result<Unit> = runCatching {
        missionDao.deleteMission(missionId)
    }

    suspend fun adminToggleUserFreeze(uid: String, freeze: Boolean): Result<Unit> = runCatching {
        userDao.setUserFrozen(uid, freeze)
    }

    suspend fun adminAdjustUserCoins(uid: String, coins: Long, reason: String): Result<Unit> = runCatching {
        require(coins > 0) { "Adjustment coins must be positive." }
        txDao.awardCoinsAtomically(
            userDao = userDao,
            ledgerDao = ledgerDao,
            fraudDao = fraudDao,
            userId = uid,
            type = TransactionType.ADMIN_ADJUST,
            coins = coins,
            xpGain = 0,
            referenceKey = SecurityUtils.newSessionReferenceKey("admin_adj"),
            description = "Admin Bonus: ${reason.trim().ifBlank { "Support Adjustment" }}",
            dateKey = SecurityUtils.todayDateKey(),
            monthKey = SecurityUtils.currentMonthKey()
        )
    }

    suspend fun adminResolveFraudAlert(alertId: Long): Result<Unit> = runCatching {
        fraudDao.resolveAlert(alertId)
    }
}
