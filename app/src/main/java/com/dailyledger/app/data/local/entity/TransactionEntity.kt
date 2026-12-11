package com.dailyledger.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val amountCents: Long,
    val type: String, // EXPENSE / INCOME / TRANSFER
    val categoryId: Long,
    val merchant: String,
    val sourceChannel: String, // WECHAT / ALIPAY / BANK_SMS / BANK_APP / MANUAL
    val accountName: String,
    val rawText: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val excludedFromStats: Boolean = false,
    val note: String = ""
)
