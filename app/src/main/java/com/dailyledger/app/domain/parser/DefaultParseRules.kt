package com.dailyledger.app.domain.parser

import com.dailyledger.app.domain.model.SourceChannel
import com.dailyledger.app.domain.model.TransactionType

data class ParseRuleSpec(
    val id: String,
    val name: String,
    val channel: SourceChannel,
    val packageOrSenderKeyword: String,
    val type: TransactionType,
    val regex: String,
    val amountGroup: Int = 1,
    val merchantGroup: Int? = null,
    val cardTailGroup: Int? = null,
    val defaultAccount: String = ""
)

object DefaultParseRules {

    const val PKG_WECHAT = "com.tencent.mm"
    const val PKG_ALIPAY = "com.eg.android.AlipayGphone"
    const val PKG_UNIONPAY = "com.unionpay"

    val rules: List<ParseRuleSpec> = listOf(
        // ==================== 微信支付 ====================
        ParseRuleSpec(
            id = "wechat_pay_merchant_after",
            name = "微信支付-收款方在后",
            channel = SourceChannel.WECHAT,
            packageOrSenderKeyword = PKG_WECHAT,
            type = TransactionType.EXPENSE,
            regex = """(?:微信支付|零钱通)?.*?(?:已支付|付款|支付成功|消费)[：:\s¥￥]*([\d,]+(?:\.\d{1,2})?)元?.*?(?:收款方|商户)[：:\s]*([^\s，。,；;]+)""",
            amountGroup = 1,
            merchantGroup = 2,
            defaultAccount = "微信零钱"
        ),
        ParseRuleSpec(
            id = "wechat_pay_merchant_before",
            name = "微信支付-向商户付款",
            channel = SourceChannel.WECHAT,
            packageOrSenderKeyword = PKG_WECHAT,
            type = TransactionType.EXPENSE,
            regex = """(?:已)?向([^\s，。,；;]+?)(?:付款|支付|转账)[¥￥\s]*([\d,]+(?:\.\d{1,2})?)元?""",
            amountGroup = 2,
            merchantGroup = 1,
            defaultAccount = "微信零钱"
        ),
        ParseRuleSpec(
            id = "wechat_pay_simple",
            name = "微信支付-通用支出",
            channel = SourceChannel.WECHAT,
            packageOrSenderKeyword = PKG_WECHAT,
            type = TransactionType.EXPENSE,
            regex = """(?:微信支付|微信零钱).*?(?:已支付|付款|支出|扣款)[：:\s¥￥]*([\d,]+(?:\.\d{1,2})?)元?""",
            amountGroup = 1,
            defaultAccount = "微信零钱"
        ),
        ParseRuleSpec(
            id = "wechat_income",
            name = "微信支付-收款入账",
            channel = SourceChannel.WECHAT,
            packageOrSenderKeyword = PKG_WECHAT,
            type = TransactionType.INCOME,
            regex = """(?:微信支付|收款通知).*?(?:收款|到账|入账)[：:\s¥￥]*([\d,]+(?:\.\d{1,2})?)元?""",
            amountGroup = 1,
            defaultAccount = "微信零钱"
        ),

        // ==================== 支付宝 ====================
        ParseRuleSpec(
            id = "alipay_merchant_before",
            name = "支付宝-向商户付款",
            channel = SourceChannel.ALIPAY,
            packageOrSenderKeyword = PKG_ALIPAY,
            type = TransactionType.EXPENSE,
            regex = """(?:已成功)?向([^\s，。,；;]+?)(?:付款|支付)[¥￥\s]*([\d,]+(?:\.\d{1,2})?)元?""",
            amountGroup = 2,
            merchantGroup = 1,
            defaultAccount = "支付宝"
        ),
        ParseRuleSpec(
            id = "alipay_expense_bill",
            name = "支付宝-一笔支出",
            channel = SourceChannel.ALIPAY,
            packageOrSenderKeyword = PKG_ALIPAY,
            type = TransactionType.EXPENSE,
            regex = """(?:一笔|付款|支出|消费)[：:\s¥￥]*([\d,]+(?:\.\d{1,2})?)元?(?:的支出|的消费|的付款)?""",
            amountGroup = 1,
            defaultAccount = "支付宝"
        ),
        ParseRuleSpec(
            id = "alipay_income",
            name = "支付宝-收款入账",
            channel = SourceChannel.ALIPAY,
            packageOrSenderKeyword = PKG_ALIPAY,
            type = TransactionType.INCOME,
            regex = """(?:收款|到账|转入)[：:\s¥￥]*([\d,]+(?:\.\d{1,2})?)元?""",
            amountGroup = 1,
            defaultAccount = "支付宝"
        ),

        // ==================== 银行动账短信 ====================
        ParseRuleSpec(
            id = "bank_icbc_expense",
            name = "工商银行-支出短信",
            channel = SourceChannel.BANK_SMS,
            packageOrSenderKeyword = "工商银行",
            type = TransactionType.EXPENSE,
            regex = """尾号(\d{4}).*?(?:支出|消费|扣款)(?:\(([^)]+)\))?[^\d]*([\d,]+(?:\.\d{1,2})?)元""",
            amountGroup = 3,
            merchantGroup = 2,
            cardTailGroup = 1,
            defaultAccount = "工商银行"
        ),
        ParseRuleSpec(
            id = "bank_cmb_expense",
            name = "招商银行-支出短信",
            channel = SourceChannel.BANK_SMS,
            packageOrSenderKeyword = "招商银行",
            type = TransactionType.EXPENSE,
            regex = """(?:尾号|账户)(\d{4}).*?(?:消费|支出|转出|扣款|支付)(?:人民币|RMB|¥|￥)?\s*([\d,]+(?:\.\d{1,2})?)元?""",
            amountGroup = 2,
            cardTailGroup = 1,
            defaultAccount = "招商银行"
        ),
        ParseRuleSpec(
            id = "bank_ccb_expense",
            name = "建设银行-支出短信",
            channel = SourceChannel.BANK_SMS,
            packageOrSenderKeyword = "建设银行",
            type = TransactionType.EXPENSE,
            regex = """尾号(\d{4}).*?(?:消费|支出|扣款|转出)(?:人民币|RMB|¥|￥)?\s*([\d,]+(?:\.\d{1,2})?)元?""",
            amountGroup = 2,
            cardTailGroup = 1,
            defaultAccount = "建设银行"
        ),
        ParseRuleSpec(
            id = "bank_abc_expense",
            name = "农业银行-支出短信",
            channel = SourceChannel.BANK_SMS,
            packageOrSenderKeyword = "农业银行",
            type = TransactionType.EXPENSE,
            regex = """尾号(\d{4}).*?(?:消费|支出|扣款|转出).*?(?:金额|人民币|RMB|¥|￥)?\s*-?([\d,]+(?:\.\d{1,2})?)元?""",
            amountGroup = 2,
            cardTailGroup = 1,
            defaultAccount = "农业银行"
        ),
        ParseRuleSpec(
            id = "bank_generic_expense",
            name = "通用银行-消费/支出短信",
            channel = SourceChannel.BANK_SMS,
            packageOrSenderKeyword = "银行",
            type = TransactionType.EXPENSE,
            regex = """【([^】]*银行)】.*?(?:尾号|账户)?(\d{4})?.*?(?:消费|支出|扣款|转出|付款|刷卡)(?:人民币|RMB|CNY|¥|￥)?\s*-?([\d,]+(?:\.\d{1,2})?)元?""",
            amountGroup = 3,
            cardTailGroup = 2,
            defaultAccount = "银行卡"
        ),
        ParseRuleSpec(
            id = "bank_generic_income",
            name = "通用银行-收入/入账短信",
            channel = SourceChannel.BANK_SMS,
            packageOrSenderKeyword = "银行",
            type = TransactionType.INCOME,
            regex = """【([^】]*银行)】.*?(?:尾号|账户)?(\d{4})?.*?(?:收入|入账|存入|转入|到账)(?:人民币|RMB|CNY|¥|￥)?\s*\+?([\d,]+(?:\.\d{1,2})?)元?""",
            amountGroup = 3,
            cardTailGroup = 2,
            defaultAccount = "银行卡"
        )
    )
}
