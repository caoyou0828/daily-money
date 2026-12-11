package com.dailyledger.app

import com.dailyledger.app.domain.model.SourceChannel
import com.dailyledger.app.domain.model.TransactionType
import com.dailyledger.app.domain.parser.BillParserEngine
import com.dailyledger.app.domain.parser.CategoryClassifier
import com.dailyledger.app.domain.parser.DefaultParseRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class BillParserEngineTest {

    private val engine = BillParserEngine()

    @Test
    fun parseWeChatPaymentNotification() {
        val result = engine.parseNotification(
            packageName = DefaultParseRules.PKG_WECHAT,
            title = "微信支付",
            content = "你已支付28.50元，收款方：瑞幸咖啡"
        )
        assertNotNull(result)
        assertEquals(2850L, result!!.amountCents)
        assertEquals(TransactionType.EXPENSE, result.type)
        assertEquals("瑞幸咖啡", result.merchant)
        assertEquals(SourceChannel.WECHAT, result.sourceChannel)
        assertEquals("餐饮", CategoryClassifier.inferCategoryName(result.merchant, result.rawText))
    }

    @Test
    fun parseAlipayMerchantPaymentNotification() {
        val result = engine.parseNotification(
            packageName = DefaultParseRules.PKG_ALIPAY,
            title = "支付宝通知",
            content = "你已成功向美团外卖付款42.80元"
        )
        assertNotNull(result)
        assertEquals(4280L, result!!.amountCents)
        assertEquals("美团外卖", result.merchant)
        assertEquals(SourceChannel.ALIPAY, result.sourceChannel)
        assertEquals("餐饮", CategoryClassifier.inferCategoryName(result.merchant, result.rawText))
    }

    @Test
    fun parseCmbBankSmsExpense() {
        val result = engine.parseSms(
            sender = "95555",
            body = "【招商银行】您尾号8888的储蓄卡消费人民币1,250.50元，余额9999.00元。"
        )
        assertNotNull(result)
        assertEquals(125050L, result!!.amountCents)
        assertEquals(TransactionType.EXPENSE, result.type)
        assertEquals("招商银行(8888)", result.accountName)
        assertEquals(SourceChannel.BANK_SMS, result.sourceChannel)
    }

    @Test
    fun parseIcbcBankSmsWithMerchant() {
        val result = engine.parseSms(
            sender = "95588",
            body = "【工商银行】您尾号1234卡12月11日14:30快捷支付支出(支付宝-滴滴出行)36.00元"
        )
        assertNotNull(result)
        assertEquals(3600L, result!!.amountCents)
        assertEquals("工商银行(1234)", result.accountName)
        assertEquals("交通", CategoryClassifier.inferCategoryName(result.merchant, result.rawText))
    }

    @Test
    fun ignoreBankVerificationCodeSms() {
        val result = engine.parseSms(
            sender = "95555",
            body = "【招商银行】验证码 654321，您正在进行消费人民币100.00元验证，请勿泄露。"
        )
        assertNull(result)
    }
}
