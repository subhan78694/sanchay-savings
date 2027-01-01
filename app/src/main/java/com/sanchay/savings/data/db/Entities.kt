package com.sanchay.savings.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.sanchay.savings.domain.FormulaType
import com.sanchay.savings.domain.PeriodProgressSnapshot
import java.util.UUID

@Entity(
    tableName = "savings_plans",
    indices = [Index(value = ["remoteId"], unique = true)]
)
data class SavingsPlanEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val remoteId: String = UUID.randomUUID().toString(),
    val name: String,
    val formulaType: String,
    val parameter: Long,
    val startDateEpochDay: Long,
    val totalPeriods: Int,
    val targetAmount: Long,
    val createdAtMillis: Long,
    val isArchived: Boolean = false
) {
    val parsedFormulaType: FormulaType
        get() = FormulaType.fromName(formulaType)
}

@Entity(
    tableName = "deposit_entries",
    primaryKeys = ["planId", "periodNumber"],
    foreignKeys = [
        ForeignKey(
            entity = SavingsPlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["planId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["planId"])]
)
data class DepositEntryEntity(
    val planId: Long,
    val periodNumber: Int,
    val amount: Long,
    val scheduledEpochDay: Long,
    val isPaid: Boolean = false,
    val paidAtMillis: Long? = null,
    val note: String = ""
) {
    fun toSnapshot(): PeriodProgressSnapshot = PeriodProgressSnapshot(
        periodNumber = periodNumber,
        amount = amount,
        scheduledEpochDay = scheduledEpochDay,
        isPaid = isPaid,
        paidAtMillis = paidAtMillis,
        note = note
    )
}

data class PlanWithEntries(
    @Embedded val plan: SavingsPlanEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "planId"
    )
    val entries: List<DepositEntryEntity>
)
