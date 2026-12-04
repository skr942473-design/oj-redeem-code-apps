package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import com.example.data.repository.OtpChallengeResult
import com.example.data.repository.RewardRepository
import com.example.data.security.SecurityUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface AuthSessionState {
    data object Loading : AuthSessionState
    data object Unauthenticated : AuthSessionState
    data class Authenticated(val user: UserAccountEntity) : AuthSessionState
}

data class MissionWithProgress(
    val mission: MissionEntity,
    val currentCount: Int,
    val claimed: Boolean
)

data class AchievementWithStatus(
    val achievement: AchievementEntity,
    val unlocked: Boolean
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: RewardRepository
) : ViewModel() {

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private val _otpChallenge = MutableStateFlow<OtpChallengeResult?>(null)
    val otpChallenge: StateFlow<OtpChallengeResult?> = _otpChallenge.asStateFlow()

    private val _isAdminUnlocked = MutableStateFlow(false)
    val isAdminUnlocked: StateFlow<Boolean> = _isAdminUnlocked.asStateFlow()

    val isAdminPasscodeConfigured: StateFlow<Boolean> = repository.isAdminPasscodeConfiguredFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val authState: StateFlow<AuthSessionState> = repository.activeUidFlow
        .flatMapLatest { uid ->
            if (uid.isNullOrBlank()) {
                flowOf(AuthSessionState.Unauthenticated)
            } else {
                repository.observeUser(uid).map { user ->
                    if (user == null) AuthSessionState.Unauthenticated
                    else AuthSessionState.Authenticated(user)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AuthSessionState.Loading)

    private val activeUid: Flow<String> = authState.mapNotNull {
        (it as? AuthSessionState.Authenticated)?.user?.uid
    }.distinctUntilChanged()

    val games: StateFlow<List<GameItemEntity>> = repository.observeActiveGames()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allGamesAdmin: StateFlow<List<GameItemEntity>> = repository.observeAllGames()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val missionsWithProgress: StateFlow<List<MissionWithProgress>> = activeUid
        .flatMapLatest { uid ->
            val today = SecurityUtils.todayDateKey()
            combine(
                repository.observeActiveMissions(),
                repository.observeMissionProgress(uid, today),
                repository.observeUser(uid)
            ) { missions, progressList, user ->
                val map = progressList.associateBy { it.missionId }
                missions.map { mission ->
                    val prog = map[mission.id]
                    val current = when (mission.missionType) {
                        "DAILY_CHECKIN" -> if (user?.lastCheckInDate == today) 1 else 0
                        "REACH_LEVEL" -> user?.level ?: 1
                        else -> prog?.currentCount ?: 0
                    }
                    val claimed = if (mission.missionType == "DAILY_CHECKIN") {
                        user?.lastCheckInDate == today
                    } else {
                        prog?.claimed == true
                    }
                    MissionWithProgress(mission, current, claimed)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val achievements: StateFlow<List<AchievementWithStatus>> = activeUid
        .flatMapLatest { uid ->
            combine(
                repository.observeAchievements(),
                repository.observeUserAchievements(uid)
            ) { all, unlockedList ->
                val unlockedIds = unlockedList.map { it.achievementId }.toSet()
                all.map { AchievementWithStatus(it, it.id in unlockedIds) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<CoinTransactionEntity>> = activeUid
        .flatMapLatest { uid -> repository.observeUserTransactions(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val redemptions: StateFlow<List<RedemptionRequestEntity>> = activeUid
        .flatMapLatest { uid -> repository.observeUserRedemptions(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dailyReport: StateFlow<DailyReportSummary> = activeUid
        .flatMapLatest { uid -> repository.observeDailyReport(uid, SecurityUtils.todayDateKey()) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            DailyReportSummary(dateKey = SecurityUtils.todayDateKey())
        )

    val monthlyReport: StateFlow<MonthlyReportSummary> = repository
        .observeMonthlyReport(SecurityUtils.currentMonthKey())
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            MonthlyReportSummary(monthKey = SecurityUtils.currentMonthKey())
        )

    // Admin Data Streams
    val allUsers: StateFlow<List<UserAccountEntity>> = repository.observeAllUsers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allRedemptionsAdmin: StateFlow<List<RedemptionRequestEntity>> = repository.observeAllRedemptions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allGiftCards: StateFlow<List<GiftCardInventoryEntity>> = repository.observeGiftCards()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMissionsAdmin: StateFlow<List<MissionEntity>> = repository.observeAllMissions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val fraudAlerts: StateFlow<List<AntiFraudAlertEntity>> = repository.observeFraudAlerts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun requestOtp(destination: String) {
        viewModelScope.launch {
            repository.requestOtpChallenge(destination)
                .onSuccess { _otpChallenge.value = it }
                .onFailure { _snackbarMessage.tryEmit(it.message ?: "Unable to request OTP.") }
        }
    }

    fun signInOrRegister(
        name: String,
        email: String,
        phone: String,
        ageConfirmed: Boolean,
        enteredOtp: String
    ) {
        val hash = _otpChallenge.value?.challengeHash
        if (hash.isNullOrBlank()) {
            _snackbarMessage.tryEmit("Request an OTP verification code first.")
            return
        }
        viewModelScope.launch {
            repository.signInOrRegister(name, email, phone, ageConfirmed, enteredOtp, hash)
                .onSuccess {
                    _otpChallenge.value = null
                    _snackbarMessage.tryEmit("Welcome, ${it.displayName}! Account verified.")
                }
                .onFailure { _snackbarMessage.tryEmit(it.message ?: "Sign-in failed.") }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            _isAdminUnlocked.value = false
            repository.signOut()
        }
    }

    fun performDailyCheckIn(uid: String) {
        viewModelScope.launch {
            repository.performDailyCheckIn(uid)
                .onSuccess { coins -> _snackbarMessage.tryEmit("+$coins Coins (₹$coins) added from Daily Check-In!") }
                .onFailure { _snackbarMessage.tryEmit(it.message ?: "Check-in failed.") }
        }
    }

    fun completeGameRound(uid: String, game: GameItemEntity, score: Int, durationMillis: Long, sessionToken: String) {
        viewModelScope.launch {
            repository.completeGameRound(uid, game, score, durationMillis, sessionToken)
                .onSuccess { coins -> _snackbarMessage.tryEmit("Verified! +$coins Coins (₹$coins) earned from ${game.title}.") }
                .onFailure { _snackbarMessage.tryEmit(it.message ?: "Could not verify reward.") }
        }
    }

    fun claimVerifiedCampaign(uid: String, game: GameItemEntity, verificationToken: String) {
        viewModelScope.launch {
            repository.claimVerifiedCampaign(uid, game, verificationToken)
                .onSuccess { coins -> _snackbarMessage.tryEmit("Campaign verified! +$coins Coins added.") }
                .onFailure { _snackbarMessage.tryEmit(it.message ?: "Campaign verification failed.") }
        }
    }

    fun claimMission(uid: String, mission: MissionEntity) {
        viewModelScope.launch {
            repository.claimMissionReward(uid, mission)
                .onSuccess { coins -> _snackbarMessage.tryEmit("Mission claimed! +$coins Coins (₹$coins).") }
                .onFailure { _snackbarMessage.tryEmit(it.message ?: "Mission not ready yet.") }
        }
    }

    fun submitRedemption(
        uid: String,
        plan: RedeemPlan,
        method: RedemptionMethod,
        destination: String,
        accountHolder: String,
        ifsc: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            repository.submitRedemption(uid, plan, method, destination, accountHolder, ifsc)
                .onSuccess {
                    _snackbarMessage.tryEmit("Withdrawal request (${it.coins} Coins / ₹${it.rupeeValue}) submitted as Pending.")
                    onSuccess()
                }
                .onFailure { _snackbarMessage.tryEmit(it.message ?: "Redemption failed.") }
        }
    }

    // Admin actions
    fun claimAndUnlockAdmin(passcode: String) {
        viewModelScope.launch {
            repository.claimAdminPasscode(passcode)
                .onSuccess {
                    _isAdminUnlocked.value = true
                    _snackbarMessage.tryEmit("Admin console passcode configured and unlocked.")
                }
                .onFailure { _snackbarMessage.tryEmit(it.message ?: "Unable to set passcode.") }
        }
    }

    fun unlockAdmin(passcode: String) {
        viewModelScope.launch {
            repository.verifyAdminPasscode(passcode)
                .onSuccess { valid ->
                    if (valid) {
                        _isAdminUnlocked.value = true
                    } else {
                        _snackbarMessage.tryEmit("Incorrect admin passcode.")
                    }
                }
                .onFailure { _snackbarMessage.tryEmit(it.message ?: "Verification error.") }
        }
    }

    fun lockAdmin() {
        _isAdminUnlocked.value = false
    }

    fun adminProcessWithdrawal(requestId: String, status: RedemptionStatus, providerRef: String, note: String) {
        viewModelScope.launch {
            repository.adminProcessWithdrawal(requestId, status, providerRef, note)
                .onSuccess { _snackbarMessage.tryEmit("Withdrawal updated to ${status.label}.") }
                .onFailure { _snackbarMessage.tryEmit(it.message ?: "Unable to update withdrawal.") }
        }
    }

    fun adminAddGiftCard(denominationCoins: Long, giftCode: String) {
        viewModelScope.launch {
            repository.adminAddGiftCard(denominationCoins, giftCode)
                .onSuccess { _snackbarMessage.tryEmit("Added ₹$denominationCoins Google Play gift code to inventory.") }
                .onFailure { _snackbarMessage.tryEmit(it.message ?: "Invalid gift card.") }
        }
    }

    fun adminSaveGame(
        title: String,
        category: GameCategory,
        description: String,
        rewardCoins: Long,
        xpReward: Int,
        minLevel: Int,
        storeUrl: String
    ) {
        viewModelScope.launch {
            repository.adminSaveGame(title, category, description, rewardCoins, xpReward, minLevel, storeUrl)
                .onSuccess { _snackbarMessage.tryEmit("Added game/campaign '$title'.") }
                .onFailure { _snackbarMessage.tryEmit(it.message ?: "Could not save game.") }
        }
    }

    fun adminDeleteGame(gameId: String) {
        viewModelScope.launch {
            repository.adminDeleteGame(gameId)
                .onSuccess { _snackbarMessage.tryEmit("Game removed.") }
        }
    }

    fun adminCreateMission(
        title: String,
        description: String,
        missionType: String,
        targetCount: Int,
        rewardCoins: Long,
        dailyChallenge: Boolean
    ) {
        viewModelScope.launch {
            repository.adminCreateMission(title, description, missionType, targetCount, rewardCoins, dailyChallenge)
                .onSuccess { _snackbarMessage.tryEmit("Created '${title}'.") }
                .onFailure { _snackbarMessage.tryEmit(it.message ?: "Could not create mission.") }
        }
    }

    fun adminDeleteMission(missionId: String) {
        viewModelScope.launch {
            repository.adminDeleteMission(missionId)
                .onSuccess { _snackbarMessage.tryEmit("Mission removed.") }
        }
    }

    fun adminToggleUserFreeze(uid: String, freeze: Boolean) {
        viewModelScope.launch {
            repository.adminToggleUserFreeze(uid, freeze)
                .onSuccess {
                    _snackbarMessage.tryEmit(if (freeze) "User account frozen." else "User account unfrozen.")
                }
        }
    }

    fun adminAdjustCoins(uid: String, coins: Long, reason: String) {
        viewModelScope.launch {
            repository.adminAdjustUserCoins(uid, coins, reason)
                .onSuccess { _snackbarMessage.tryEmit("Added +$coins bonus coins.") }
                .onFailure { _snackbarMessage.tryEmit(it.message ?: "Adjustment failed.") }
        }
    }

    fun adminResolveFraudAlert(alertId: Long) {
        viewModelScope.launch {
            repository.adminResolveFraudAlert(alertId)
                .onSuccess { _snackbarMessage.tryEmit("Security alert marked resolved.") }
        }
    }

    class Factory(private val repository: RewardRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository) as T
        }
    }
}
