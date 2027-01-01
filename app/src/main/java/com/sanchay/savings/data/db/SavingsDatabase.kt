package com.sanchay.savings.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [SavingsPlanEntity::class, DepositEntryEntity::class],
    version = 2,
    exportSchema = true
)
abstract class SavingsDatabase : RoomDatabase() {

    abstract fun savingsDao(): SavingsDao

    companion object {
        @Volatile
        private var INSTANCE: SavingsDatabase? = null

        /**
         * Preserves all existing local plans & payments while adding a unique UUID
         * `remoteId` column for collision-free two-way Supabase cloud sync.
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE savings_plans ADD COLUMN remoteId TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    UPDATE savings_plans
                    SET remoteId = lower(
                        hex(randomblob(4)) || '-' ||
                        hex(randomblob(2)) || '-4' ||
                        substr(hex(randomblob(2)), 2) || '-' ||
                        substr('89ab', abs(random()) % 4 + 1, 1) ||
                        substr(hex(randomblob(2)), 2) || '-' ||
                        hex(randomblob(6))
                    )
                    WHERE remoteId = ''
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_savings_plans_remoteId ON savings_plans (remoteId)")
            }
        }

        fun getInstance(context: Context): SavingsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SavingsDatabase::class.java,
                    "sanchay_savings.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
