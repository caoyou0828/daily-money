package com.dailyledger.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.dailyledger.app.data.local.entity.MerchantRuleEntity

@Dao
interface RuleDao {

    @Query("SELECT * FROM merchant_rules ORDER BY updatedAt DESC")
    suspend fun getAllMerchantRules(): List<MerchantRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMerchantRule(rule: MerchantRuleEntity)
}
