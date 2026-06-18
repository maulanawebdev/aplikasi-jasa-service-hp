package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TechnicianDao {
    @Query("SELECT * FROM technicians ORDER BY name ASC")
    fun getAllTechnicians(): Flow<List<Technician>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTechnician(technician: Technician)

    @Query("SELECT * FROM technicians WHERE id = :id")
    suspend fun getTechnicianById(id: Int): Technician?

    @Query("DELETE FROM technicians WHERE id = :id")
    suspend fun deleteTechnicianById(id: Int)
}

@Dao
interface SparePartDao {
    @Query("SELECT * FROM spare_parts ORDER BY name ASC")
    fun getAllSpareParts(): Flow<List<SparePart>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSparePart(part: SparePart)

    @Update
    suspend fun updateSparePart(part: SparePart)

    @Query("SELECT * FROM spare_parts WHERE id = :id")
    suspend fun getSparePartById(id: Int): SparePart?

    @Query("UPDATE spare_parts SET stock = :newStock WHERE id = :id")
    suspend fun updateStock(id: Int, newStock: Int)

    @Query("DELETE FROM spare_parts WHERE id = :id")
    suspend fun deleteSparePartById(id: Int)
}

@Dao
interface RepairJobDao {
    @Query("SELECT * FROM repair_jobs ORDER BY createdAt DESC")
    fun getAllRepairJobs(): Flow<List<RepairJob>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRepairJob(job: RepairJob)

    @Update
    suspend fun updateRepairJob(job: RepairJob)

    @Query("SELECT * FROM repair_jobs WHERE id = :id")
    suspend fun getRepairJobById(id: String): RepairJob?

    @Query("SELECT * FROM repair_jobs WHERE id = :id")
    fun trackRepairJobFlow(id: String): Flow<RepairJob?>

    @Query("SELECT * FROM repair_jobs WHERE technicianId = :techId")
    fun getRepairJobsByTechnician(techId: Int): Flow<List<RepairJob>>

    @Query("DELETE FROM repair_jobs WHERE id = :id")
    suspend fun deleteRepairJobById(id: String)
}

@Dao
interface FinancialLogDao {
    @Query("SELECT * FROM financial_logs ORDER BY timestamp DESC")
    fun getAllFinancialLogs(): Flow<List<FinancialLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFinancialLog(log: FinancialLog)

    @Query("SELECT * FROM financial_logs WHERE timestamp >= :start AND timestamp <= :end ORDER BY timestamp ASC")
    fun getLogsByTimeframe(start: Long, end: Long): Flow<List<FinancialLog>>

    @Query("DELETE FROM financial_logs WHERE id = :id")
    suspend fun deleteLogById(id: Int)
}
