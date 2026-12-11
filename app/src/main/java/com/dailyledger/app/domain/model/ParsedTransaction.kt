package com.dailyledger.app.domain.model

data class ParsedTransaction(
    val amountCents: Long,
    val type: TransactionType,
    val merchant: String,
    val sourceChannel: SourceChannel,
    val accountName: String,
    val rawText: String,
    val timestamp: Long = System.currentTimeMillis()
)
