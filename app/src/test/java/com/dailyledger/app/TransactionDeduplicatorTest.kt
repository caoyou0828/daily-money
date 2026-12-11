package com.dailyledger.app

import com.dailyledger.app.domain.dedup.DeduplicationResult
import com.dailyledger.app.domain.dedup.ExistingTransactionSnapshot
import com.dailyledger.app.domain.dedup.TransactionDeduplicator
import com.dailyledger.app.domain.model.ParsedTransaction
import com.dailyledger.app.domain.model.SourceChannel
import com.dailyledger.app.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionDeduplicatorTest {

    private val deduplicator = TransactionDeduplicator(timeWindowMillis = 60_000L)

    @Test
    fun mergeWeChatNotificationAndBankSmsWithin60Seconds() {
        val baseTime = 1_700_000_000_000L
        val existing = listOf(
            ExistingTransactionSnapshot(
                id = 10L,
                amountCents = 3500L,
                type = TransactionType.EXPENSE.name,
                merchant = "星巴克",
                sourceChannel = SourceChannel.WECHAT.name,
                accountName = "微信零钱",
                timestamp = baseTime
            )
        )

        val incomingBankSms = ParsedTransaction(
            amountCents = 3500L,
            type = TransactionType.EXPENSE,
            merchant = "银行卡交易",
            sourceChannel = SourceChannel.BANK_SMS,
            accountName = "招商银行(8888)",
            rawText = "【招商银行】您尾号8888的储蓄卡消费人民币35.00元",
            timestamp = baseTime + 15_000L
        )

        val result = deduplicator.evaluate(incomingBankSms, existing)
        assertTrue(result is DeduplicationResult.MergeWithExisting)
        val merged = result as DeduplicationResult.MergeWithExisting
        assertEquals(10L, merged.existingId)
        assertEquals("星巴克", merged.mergedMerchant)
        assertEquals("微信 · 招商银行(8888)", merged.mergedAccountName)
    }

    @Test
    fun insertNewWhenOutsideTimeWindow() {
        val baseTime = 1_700_000_000_000L
        val existing = listOf(
            ExistingTransactionSnapshot(
                id = 10L,
                amountCents = 3500L,
                type = TransactionType.EXPENSE.name,
                merchant = "星巴克",
                sourceChannel = SourceChannel.WECHAT.name,
                accountName = "微信零钱",
                timestamp = baseTime
            )
        )

        val incomingLater = ParsedTransaction(
            amountCents = 3500L,
            type = TransactionType.EXPENSE,
            merchant = "星巴克",
            sourceChannel = SourceChannel.WECHAT,
            accountName = "微信零钱",
            rawText = "微信支付：你已支付35.00元，收款方：星巴克",
            timestamp = baseTime + 120_000L
        )

        val result = deduplicator.evaluate(incomingLater, existing)
        assertTrue(result is DeduplicationResult.InsertNew)
    }
}
