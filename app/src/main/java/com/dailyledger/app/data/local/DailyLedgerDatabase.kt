package com.dailyledger.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.dailyledger.app.data.local.dao.BudgetDao
import com.dailyledger.app.data.local.dao.CategoryDao
import com.dailyledger.app.data.local.dao.RuleDao
import com.dailyledger.app.data.local.dao.TransactionDao
import com.dailyledger.app.data.local.entity.BudgetEntity
import com.dailyledger.app.data.local.entity.CategoryEntity
import com.dailyledger.app.data.local.entity.MerchantRuleEntity
import com.dailyledger.app.data.local.entity.TransactionEntity

@Database(
    entities = [
        TransactionEntity::class,
        CategoryEntity::class,
        BudgetEntity::class,
        MerchantRuleEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class DailyLedgerDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun budgetDao(): BudgetDao
    abstract fun ruleDao(): RuleDao

    companion object {
        @Volatile
        private var INSTANCE: DailyLedgerDatabase? = null

        fun getInstance(context: Context): DailyLedgerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DailyLedgerDatabase::class.java,
                    "daily_ledger.db"
                ).build().also { INSTANCE = it }
            }
        }

        val defaultCategories: List<CategoryEntity> = listOf(
            CategoryEntity(id = 1, name = "餐饮", iconKey = "restaurant", colorHex = 0xFFFF7043, type = "EXPENSE", sortOrder = 1),
            CategoryEntity(id = 2, name = "交通", iconKey = "directions_car", colorHex = 0xFF42A5F5, type = "EXPENSE", sortOrder = 2),
            CategoryEntity(id = 3, name = "购物", iconKey = "shopping_bag", colorHex = 0xFFAB47BC, type = "EXPENSE", sortOrder = 3),
            CategoryEntity(id = 4, name = "居家", iconKey = "home", colorHex = 0xFF26A69A, type = "EXPENSE", sortOrder = 4),
            CategoryEntity(id = 5, name = "娱乐", iconKey = "movie", colorHex = 0xFFFFCA28, type = "EXPENSE", sortOrder = 5),
            CategoryEntity(id = 6, name = "医疗", iconKey = "local_hospital", colorHex = 0xFFEF5350, type = "EXPENSE", sortOrder = 6),
            CategoryEntity(id = 7, name = "学习", iconKey = "school", colorHex = 0xFF5C6BC0, type = "EXPENSE", sortOrder = 7),
            CategoryEntity(id = 8, name = "其他", iconKey = "category", colorHex = 0xFF78909C, type = "EXPENSE", sortOrder = 8),
            CategoryEntity(id = 9, name = "工资/入账", iconKey = "account_balance_wallet", colorHex = 0xFF66BB6A, type = "INCOME", sortOrder = 9)
        )
    }
}
