package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.*
import com.example.data.repository.RewardRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RewardFlowsRobolectricTest {

    private lateinit var db: OjDatabase
    private lateinit var repository: RewardRepository

    @Before
    fun setup() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, OjDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        OjDatabase.seedInitialCatalog(db)
        repository = RewardRepository(context, db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `end to end player earn, duplicate block, pending redemption, and admin settlement`() = runTest {
        val otp = repository.requestOtpChallenge("9876543210").getOrThrow()
        val user = repository.signInOrRegister(
            displayName = "ProPlayer",
            email = "pro@example.com",
            phone = "9876543210",
            ageConfirmed = true,
            enteredOtp = otp.demoPreviewCode!!,
            challengeHash = otp.challengeHash
        ).getOrThrow()

        // 1. Daily check-in awards coins once and blocks duplicate same-day check-in
        val checkInCoins = repository.performDailyCheckIn(user.uid).getOrThrow()
        assertTrue(checkInCoins > 0)
        assertTrue(repository.performDailyCheckIn(user.uid).isFailure)

        // 2. Play verified skill game round
        val reflexGame = db.gameDao().getGameById("game_cyber_reflex")!!
        val gameCoins = repository.completeGameRound(
            userId = user.uid,
            game = reflexGame,
            score = 18,
            durationMillis = 10_000L,
            sessionToken = "tok_round_1"
        ).getOrThrow()
        assertEquals(8L, gameCoins)

        // Duplicate sessionToken must be rejected
        assertTrue(
            repository.completeGameRound(
                userId = user.uid,
                game = reflexGame,
                score = 18,
                durationMillis = 10_000L,
                sessionToken = "tok_round_1"
            ).isFailure
        )

        // 3. Submit 10-coin Google Play Gift Code redemption -> must be PENDING (never simulated SUCCESS)
        val afterEarn = db.userDao().getUser(user.uid)!!
        assertTrue(afterEarn.coinBalance >= 10L)
        val plan10 = RedeemCatalog.plans.first { it.coins == 10L }
        val req = repository.submitRedemption(
            userId = user.uid,
            plan = plan10,
            method = RedemptionMethod.GOOGLE_PLAY,
            destinationInput = "pro@example.com",
            accountHolderName = "",
            ifscCode = ""
        ).getOrThrow()
        assertEquals(RedemptionStatus.PENDING.name, req.status)

        val afterHold = db.userDao().getUser(user.uid)!!
        assertEquals(10L, afterHold.pendingCoins)

        // 4. Admin adds gift card to inventory and approves withdrawal
        repository.adminAddGiftCard(10L, "PLAY10ABCD1234").getOrThrow()
        repository.adminProcessWithdrawal(
            requestId = req.id,
            targetStatus = RedemptionStatus.SUCCESS,
            providerRef = "GP-ORDER-001",
            adminNote = "Delivered via inventory"
        ).getOrThrow()

        val finalized = db.redemptionDao().getRedemptionById(req.id)!!
        assertEquals(RedemptionStatus.SUCCESS.name, finalized.status)
        assertEquals("PLAY10ABCD1234", finalized.assignedGiftCode)
        assertEquals(0L, db.userDao().getUser(user.uid)!!.pendingCoins)
        assertEquals(10L, db.userDao().getUser(user.uid)!!.lifetimeRedeemed)
    }

    @Test
    fun `rejected withdrawal refunds held coins back to wallet`() = runTest {
        val otp = repository.requestOtpChallenge("9876543210").getOrThrow()
        val user = repository.signInOrRegister(
            displayName = "RefundTest",
            email = "refund@example.com",
            phone = "9876543210",
            ageConfirmed = true,
            enteredOtp = otp.demoPreviewCode!!,
            challengeHash = otp.challengeHash
        ).getOrThrow()

        repository.adminAdjustUserCoins(user.uid, 50L, "Test balance").getOrThrow()
        val plan20 = RedeemCatalog.plans.first { it.coins == 20L }
        val req = repository.submitRedemption(
            userId = user.uid,
            plan = plan20,
            method = RedemptionMethod.UPI,
            destinationInput = "tester@okaxis",
            accountHolderName = "",
            ifscCode = ""
        ).getOrThrow()

        assertEquals(30L, db.userDao().getUser(user.uid)!!.coinBalance)

        repository.adminProcessWithdrawal(
            requestId = req.id,
            targetStatus = RedemptionStatus.REJECTED,
            providerRef = "",
            adminNote = "Verification failed"
        ).getOrThrow()

        val afterRefund = db.userDao().getUser(user.uid)!!
        assertEquals(50L, afterRefund.coinBalance)
        assertEquals(0L, afterRefund.pendingCoins)
        val txs = db.ledgerDao().observeUserTransactions(user.uid).first()
        assertTrue(txs.any { it.type == TransactionType.REDEEM_REFUND.name && it.amount == 20L })
    }
}
