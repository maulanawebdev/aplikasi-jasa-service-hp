package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [Technician::class, SparePart::class, RepairJob::class, FinancialLog::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun technicianDao(): TechnicianDao
    abstract fun sparePartDao(): SparePartDao
    abstract fun repairJobDao(): RepairJobDao
    abstract fun financialLogDao(): FinancialLogDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "maulana_teknik_db"
                )
                .fallbackToDestructiveMigration() // safe for local prototype development
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
