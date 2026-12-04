package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        UserAccountEntity::class,
        GameItemEntity::class,
        MissionEntity::class,
        MissionProgressEntity::class,
        AchievementEntity::class,
        UserAchievementEntity::class,
        CoinTransactionEntity::class,
        RedemptionRequestEntity::class,
        GiftCardInventoryEntity::class,
        AntiFraudAlertEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class OjDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun gameDao(): GameDao
    abstract fun missionDao(): MissionDao
    abstract fun achievementDao(): AchievementDao
    abstract fun ledgerDao(): LedgerDao
    abstract fun redemptionDao(): RedemptionDao
    abstract fun giftCardDao(): GiftCardDao
    abstract fun fraudAlertDao(): FraudAlertDao
    abstract fun rewardsTransactionDao(): RewardsTransactionDao

    companion object {
        @Volatile
        private var INSTANCE: OjDatabase? = null

        fun getInstance(context: Context): OjDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): OjDatabase {
            return Room.databaseBuilder(
                context,
                OjDatabase::class.java,
                "oj_redeem_code.db"
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedInitialCatalog(getInstance(context))
                        }
                    }
                })
                .build()
        }

        suspend fun seedInitialCatalog(db: OjDatabase) {
            db.gameDao().insertAll(
                listOf(
                    GameItemEntity(
                        id = "game_cyber_reflex",
                        title = "Neon Cyber Reflex",
                        category = GameCategory.REFLEX.name,
                        description = "Tap glowing energy nodes before they decay. Higher accuracy & streaks unlock bonus coins.",
                        rewardCoins = 8L,
                        xpReward = 35,
                        minLevel = 1,
                        maxDailyClaims = 5,
                        playableInApp = true
                    ),
                    GameItemEntity(
                        id = "game_quantum_memory",
                        title = "Quantum Memory Matrix",
                        category = GameCategory.MEMORY.name,
                        description = "Recall expanding neon tile patterns across escalating security grid levels.",
                        rewardCoins = 10L,
                        xpReward = 45,
                        minLevel = 1,
                        maxDailyClaims = 5,
                        playableInApp = true
                    ),
                    GameItemEntity(
                        id = "game_code_breaker",
                        title = "Code Breaker Blitz",
                        category = GameCategory.LOGIC.name,
                        description = "Solve rapid-fire cyber math ciphers against the countdown clock to unlock rewards.",
                        rewardCoins = 12L,
                        xpReward = 50,
                        minLevel = 1,
                        maxDailyClaims = 5,
                        playableInApp = true
                    ),
                    GameItemEntity(
                        id = "campaign_play_quest",
                        title = "Cyber Drift Racing",
                        category = GameCategory.CAMPAIGN.name,
                        description = "Verified Play Store campaign: Install & reach Track 2, then submit your verified session code.",
                        rewardCoins = 25L,
                        xpReward = 80,
                        minLevel = 1,
                        maxDailyClaims = 1,
                        playableInApp = false,
                        campaignPackageName = "com.example.cyberdrift",
                        campaignStoreUrl = "https://play.google.com/store/apps"
                    ),
                    GameItemEntity(
                        id = "campaign_tower_guard",
                        title = "Starlight Tactics",
                        category = GameCategory.CAMPAIGN.name,
                        description = "Verified partner campaign: Complete Tutorial Stage & verify completion to earn coins.",
                        rewardCoins = 30L,
                        xpReward = 90,
                        minLevel = 2,
                        maxDailyClaims = 1,
                        playableInApp = false,
                        campaignPackageName = "com.example.starlight",
                        campaignStoreUrl = "https://play.google.com/store/apps"
                    )
                )
            )

            db.missionDao().insertAllMissions(
                listOf(
                    MissionEntity(
                        id = "mission_checkin",
                        title = "Daily Arena Check-In",
                        description = "Open OJ Redeem Code and verify your daily streak presence.",
                        missionType = "DAILY_CHECKIN",
                        targetCount = 1,
                        rewardCoins = 5L,
                        xpReward = 25,
                        dailyChallenge = false
                    ),
                    MissionEntity(
                        id = "mission_play_2",
                        title = "Play 2 Skill Rounds",
                        description = "Complete 2 verified rounds in Reflex, Memory, or Code Breaker.",
                        missionType = "PLAY_ROUNDS",
                        targetCount = 2,
                        rewardCoins = 15L,
                        xpReward = 60,
                        dailyChallenge = false
                    ),
                    MissionEntity(
                        id = "mission_level_2",
                        title = "Level Up Specialist",
                        description = "Reach Level 2 or higher through verified gameplay XP.",
                        missionType = "REACH_LEVEL",
                        targetCount = 2,
                        rewardCoins = 20L,
                        xpReward = 50,
                        dailyChallenge = false
                    ),
                    MissionEntity(
                        id = "challenge_daily_blitz",
                        title = "Daily Pro Challenge: 3 Victories",
                        description = "Win 3 skill-game rounds today to unlock the Daily Challenge jackpot.",
                        missionType = "PLAY_ROUNDS",
                        targetCount = 3,
                        rewardCoins = 25L,
                        xpReward = 100,
                        dailyChallenge = true
                    )
                )
            )

            db.achievementDao().insertAll(
                listOf(
                    AchievementEntity(
                        id = "ach_first_win",
                        title = "First Blood",
                        description = "Complete your first verified skill game round.",
                        metricType = "GAMES_PLAYED",
                        requiredValue = 1,
                        rewardCoins = 10L
                    ),
                    AchievementEntity(
                        id = "ach_veteran_5",
                        title = "Arena Veteran",
                        description = "Complete 5 verified skill game rounds.",
                        metricType = "GAMES_PLAYED",
                        requiredValue = 5,
                        rewardCoins = 25L
                    ),
                    AchievementEntity(
                        id = "ach_level_3",
                        title = "Cyber Commander",
                        description = "Reach Gameplay Level 3.",
                        metricType = "LEVEL_REACHED",
                        requiredValue = 3,
                        rewardCoins = 30L
                    ),
                    AchievementEntity(
                        id = "ach_century",
                        title = "Century Earner",
                        description = "Earn 100 lifetime reward coins.",
                        metricType = "TOTAL_COINS",
                        requiredValue = 100,
                        rewardCoins = 20L
                    )
                )
            )
        }
    }
}
