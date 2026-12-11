package com.dailyledger.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val periodType: String, // DAILY / MONTHLY
    val categoryId: Long? = null, // null 表示总预算
    val limitCents: Long,
    val alertThresholdPercent: Int = 80
)
