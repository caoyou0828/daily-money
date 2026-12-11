package com.dailyledger.app.domain.parser

import com.dailyledger.app.domain.model.ParsedTransaction
import com.dailyledger.app.domain.model.SourceChannel
import java.math.BigDecimal
import java.math.RoundingMode

class BillParserEngine(
    private val rules: List<ParseRuleSpec> = DefaultParseRules.rules
) {

    fun parseNotification(
        packageName: String,
        title: String,
        content: String,
        timestamp: Long = System.currentTimeMillis()
    ): ParsedTransaction? {
        val fullText = buildString {
            if (title.isNotBlank()) {
                append(title.trim())
                append(" ")
            }
            append(content.trim())
        }.trim()

        if (fullText.isBlank()) return null

        val candidateRules = rules.filter { rule ->
            (rule.channel == SourceChannel.WECHAT ||
                rule.channel == SourceChannel.ALIPAY ||
                rule.channel == SourceChannel.BANK_APP) &&
                (rule.packageOrSenderKeyword == packageName || rule.packageOrSenderKeyword.isBlank())
        }

        return matchFirst(candidateRules, fullText, timestamp)
    }

    fun parseSms(
        sender: String,
        body: String,
        timestamp: Long = System.currentTimeMillis()
    ): ParsedTransaction? {
        val cleaned = body.trim()
        if (cleaned.isBlank()) return null

        // 过滤明显非动账类短信（验证码、营销推广等）
        if (cleaned.contains("验证码") || cleaned.contains("动态码") || cleaned.contains("校验码")) {
            return null
        }

        val candidateRules = rules.filter { rule ->
            rule.channel == SourceChannel.BANK_SMS &&
                (cleaned.contains(rule.packageOrSenderKeyword) ||
                    sender.contains(rule.packageOrSenderKeyword) ||
                    rule.packageOrSenderKeyword.isBlank())
        }

        return matchFirst(candidateRules, cleaned, timestamp)
    }

    /**
     * 通用测试解析入口：供“规则实验室”测试任意粘贴的通知或短信文本。
     */
    fun parseAnyText(
        rawText: String,
        timestamp: Long = System.currentTimeMillis()
    ): ParsedTransaction? {
        val text = rawText.trim()
        if (text.isBlank()) return null

        // 先尝试按文本关键词匹配对应渠道
        return when {
            text.contains("微信") -> parseNotification(DefaultParseRules.PKG_WECHAT, "", text, timestamp)
            text.contains("支付宝") -> parseNotification(DefaultParseRules.PKG_ALIPAY, "", text, timestamp)
            text.contains("银行") -> parseSms("", text, timestamp)
            else -> matchFirst(rules, text, timestamp)
        }
    }

    private fun matchFirst(
        candidateRules: List<ParseRuleSpec>,
        text: String,
        timestamp: Long
    ): ParsedTransaction? {
        for (rule in candidateRules) {
            val match = Regex(rule.regex).find(text) ?: continue
            val rawAmount = match.groups[rule.amountGroup]?.value ?: continue
            val amountCents = parseAmountToCents(rawAmount) ?: continue
            if (amountCents <= 0L) continue

            val merchant = rule.merchantGroup
                ?.let { idx -> match.groups[idx]?.value?.trim() }
                ?.takeIf { it.isNotBlank() }
                ?: extractFallbackMerchant(text, rule.channel)

            val bankNameInBrackets = Regex("""【([^】]*银行)】""").find(text)?.groupValues?.get(1)
            val baseAccount = bankNameInBrackets ?: rule.defaultAccount.ifBlank { rule.channel.label }
            val cardTail = rule.cardTailGroup
                ?.let { idx -> match.groups[idx]?.value?.trim() }
                ?.takeIf { it.isNotBlank() }

            val accountName = if (cardTail != null) "$baseAccount($cardTail)" else baseAccount

            return ParsedTransaction(
                amountCents = amountCents,
                type = rule.type,
                merchant = merchant,
                sourceChannel = rule.channel,
                accountName = accountName,
                rawText = text,
                timestamp = timestamp
            )
        }
        return null
    }

    private fun extractFallbackMerchant(text: String, channel: SourceChannel): String {
        val bracketed = Regex("""[（(]([^)）]{2,20})[)）]""").find(text)?.groupValues?.get(1)
        if (!bracketed.isNullOrBlank() && !bracketed.contains("尾号")) {
            return bracketed.trim()
        }
        return when (channel) {
            SourceChannel.WECHAT -> "微信消费"
            SourceChannel.ALIPAY -> "支付宝消费"
            SourceChannel.BANK_SMS, SourceChannel.BANK_APP -> "银行卡交易"
            SourceChannel.MANUAL -> "日常消费"
        }
    }

    companion object {
        fun parseAmountToCents(raw: String): Long? {
            return try {
                val normalized = raw.replace(",", "").trim()
                BigDecimal(normalized)
                    .multiply(BigDecimal(100))
                    .setScale(0, RoundingMode.HALF_UP)
                    .longValueExact()
            } catch (_: Exception) {
                null
            }
        }
    }
}
