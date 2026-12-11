package com.dailyledger.app.domain.model

enum class SourceChannel(val label: String) {
    WECHAT("微信"),
    ALIPAY("支付宝"),
    BANK_SMS("银行短信"),
    BANK_APP("银行通知"),
    MANUAL("手动记账")
}
