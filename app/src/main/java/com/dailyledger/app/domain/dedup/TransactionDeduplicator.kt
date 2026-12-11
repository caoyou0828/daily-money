package com.dailyledger.app.domain.dedup

import com.dailyledger.app.domain.model.ParsedTransaction
import com.dailyledger.app.domain.model.SourceChannel
import kotlin.math.abs

data class ExistingTransactionSnapshot(
    val id: Long,
    val amountCents: Long,
    val type: String,
    val merchant: String,
    val sourceChannel: String,
    val accountName: String,
    val timestamp: Long
)

sealed class DeduplicationResult {
    data object InsertNew : DeduplicationResult()
    data class MergeWithExisting(
        val existingId: Long,
        val mergedMerchant: String,
        val mergedAccountName: String
    ) : DeduplicationResult()
}

/**
 * 跨渠道智能去重器：
 * 解决“用微信/支付宝绑定银行卡付款，同时触发 App 通知 + 银行短信”导致的重复记账问题。
 */
class TransactionDeduplicator(
    private val timeWindowMillis: Long = 60_000L
) {
    fun evaluate(
        incoming: ParsedTransaction,
        recentTransactions: List<ExistingTransactionSnapshot>
    ): DeduplicationResult {
        val matched = recentTransactions.firstOrNull { existing ->
            existing.amountCents == incoming.amountCents &&
                existing.type == incoming.type.name &&
                abs(existing.timestamp - incoming.timestamp) <= timeWindowMillis
        } ?: return DeduplicationResult.InsertNew

        // 融合策略：优先保留更具体的商户名（通常来自微信/支付宝），并拼接银行卡账户信息
        val genericMerchants = setOf("微信消费", "支付宝消费", "银行卡交易", "日常消费")
        val mergedMerchant = when {
            matched.merchant !in genericMerchants -> matched.merchant
            incoming.merchant !in genericMerchants -> incoming.merchant
            else -> matched.merchant
        }

        val mergedAccount = mergeAccountNames(
            existingAccount = matched.accountName,
            incomingAccount = incoming.accountName,
            existingChannel = matched.sourceChannel,
            incomingChannel = incoming.sourceChannel
        )

        return DeduplicationResult.MergeWithExisting(
            existingId = matched.id,
            mergedMerchant = mergedMerchant,
            mergedAccountName = mergedAccount
        )
    }

    private fun mergeAccountNames(
        existingAccount: String,
        incomingAccount: String,
        existingChannel: String,
        incomingChannel: SourceChannel
    ): String {
        if (existingAccount == incomingAccount) return existingAccount
        if (existingAccount.contains(incomingAccount)) return existingAccount
        if (incomingAccount.contains(existingAccount)) return incomingAccount

        // 例如：微信零钱 + 招商银行(8888) -> 微信 · 招商银行(8888)
        return when {
            existingChannel == SourceChannel.WECHAT.name && incomingChannel == SourceChannel.BANK_SMS ->
                "微信 · $incomingAccount"
            existingChannel == SourceChannel.ALIPAY.name && incomingChannel == SourceChannel.BANK_SMS ->
                "支付宝 · $incomingAccount"
            existingChannel == SourceChannel.BANK_SMS.name && incomingChannel == SourceChannel.WECHAT ->
                "微信 · $existingAccount"
            existingChannel == SourceChannel.BANK_SMS.name && incomingChannel == SourceChannel.ALIPAY ->
                "支付宝 · $existingAccount"
            else -> existingAccount
        }
    }
}
