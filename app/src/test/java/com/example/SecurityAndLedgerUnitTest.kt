package com.example

import com.example.data.local.RedeemCatalog
import com.example.data.local.RedemptionMethod
import com.example.data.security.SecurityUtils
import org.junit.Assert.*
import org.junit.Test

class SecurityAndLedgerUnitTest {

    @Test
    fun `redeem catalog includes all plans from 10 to 10000`() {
        val expected = listOf(10L, 20L, 50L, 100L, 200L, 500L, 1000L, 5000L, 10000L)
        assertEquals(expected, RedeemCatalog.plans.map { it.coins })
        assertTrue(RedeemCatalog.plans.all { it.coins == it.rupees })
    }

    @Test
    fun `validators enforce UPI IFSC phone email and mask sensitive data`() {
        assertTrue(SecurityUtils.isValidUpiId("gamer.one@okaxis"))
        assertFalse(SecurityUtils.isValidUpiId("invalid_upi"))

        assertTrue(SecurityUtils.isValidIfsc("HDFC0001234"))
        assertFalse(SecurityUtils.isValidIfsc("HDFC1234567"))

        assertTrue(SecurityUtils.isValidPhone("9876543210"))
        assertFalse(SecurityUtils.isValidPhone("12345"))

        assertEquals("XXXX-7890", SecurityUtils.maskAccountNumber("1234567890"))
        assertEquals("******3210", SecurityUtils.maskPhone("9876543210"))
    }

    @Test
    fun `otp challenge hash verifies exact code only`() {
        val (code, hash) = SecurityUtils.generateOtpChallenge()
        assertTrue(SecurityUtils.verifyOtpHash(code, hash))
        assertFalse(SecurityUtils.verifyOtpHash("000000", hash))
    }

    @Test
    fun `gameplay telemetry rejects instant and impossible scores`() {
        val (tooFast, _) = SecurityUtils.validateGameplayTelemetry(durationMillis = 500L, score = 10)
        assertFalse(tooFast)

        val (abnormalScore, _) = SecurityUtils.validateGameplayTelemetry(durationMillis = 5000L, score = 500)
        assertFalse(abnormalScore)

        val (valid, _) = SecurityUtils.validateGameplayTelemetry(durationMillis = 10_000L, score = 20)
        assertTrue(valid)
    }

    @Test
    fun `bank transfer enforces 100 coin minimum`() {
        assertEquals(100L, RedemptionMethod.BANK_TRANSFER.minCoins)
        assertEquals(10L, RedemptionMethod.UPI.minCoins)
        assertEquals(10L, RedemptionMethod.PAYTM.minCoins)
        assertEquals(10L, RedemptionMethod.GOOGLE_PLAY.minCoins)
    }
}
