package com.sanchay.savings.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SavingsDao {

    @Transaction
    @Query("SELECT * FROM savings_plans WHERE isArchived = 0 ORDER BY createdAtMillis ASC")
    fun observeAllPlansWithEntries(): Flow<List<PlanWithEntries>>

    @Transaction
    @Query("SELECT * FROM savings_plans WHERE isArchived = 0 ORDER BY createdAtMillis ASC")
    suspend fun getAllPlansWithEntriesOnce(): List<PlanWithEntries>

    @Transaction
    @Query("SELECT * FROM savings_plans WHERE id = :planId LIMIT 1")
    suspend fun getPlanWithEntriesOnce(planId: Long): PlanWithEntries?

    @Query("SELECT * FROM savings_plans WHERE remoteId = :remoteId LIMIT 1")
    suspend fun getPlanByRemoteId(remoteId: String): SavingsPlanEntity?

    @Query("SELECT COUNT(*) FROM savings_plans")
    suspend fun countPlans(): Int

    @Insert
    suspend fun insertPlan(plan: SavingsPlanEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(entries: List<DepositEntryEntity>)

    @Update
    suspend fun updatePlan(plan: SavingsPlanEntity)

    @Query("DELETE FROM savings_plans WHERE id = :planId")
    suspend fun deletePlanById(planId: Long)

    @Query("DELETE FROM savings_plans")
    suspend fun deleteAllPlans()

    @Transaction
    suspend fun replaceAllPlansWith(
        remoteItems: List<Pair<SavingsPlanEntity, (Long) -> List<DepositEntryEntity>>>
    ): Long? {
        deleteAllPlans()
        var firstId: Long? = null
        for ((plan, entriesFactory) in remoteItems) {
            val id = insertPlan(plan)
            if (firstId == null) firstId = id
            val entries = entriesFactory(id)
            if (entries.isNotEmpty()) {
                insertEntries(entries)
            }
        }
        return firstId
    }

    @Query(
        """
        UPDATE deposit_entries
        SET isPaid = :isPaid, paidAtMillis = :paidAtMillis
        WHERE planId = :planId AND periodNumber = :periodNumber
        """
    )
    suspend fun setEntryPaid(
        planId: Long,
        periodNumber: Int,
        isPaid: Boolean,
        paidAtMillis: Long?
    )

    @Query(
        """
        UPDATE deposit_entries
        SET note = :note
        WHERE planId = :planId AND periodNumber = :periodNumber
        """
    )
    suspend fun updateEntryNote(planId: Long, periodNumber: Int, note: String)

    @Query(
        """
        UPDATE deposit_entries
        SET isPaid = 0, paidAtMillis = NULL, note = ''
        WHERE planId = :planId
        """
    )
    suspend fun resetPlanEntries(planId: Long)

    @Transaction
    suspend fun createPlanWithEntries(
        plan: SavingsPlanEntity,
        entriesFactory: (Long) -> List<DepositEntryEntity>
    ): Long {
        val id = insertPlan(plan)
        val entries = entriesFactory(id)
        insertEntries(entries)
        return id
    }

    @Transaction
    suspend fun restoreEntries(entries: List<DepositEntryEntity>) {
        if (entries.isNotEmpty()) {
            insertEntries(entries)
        }
    }
}
