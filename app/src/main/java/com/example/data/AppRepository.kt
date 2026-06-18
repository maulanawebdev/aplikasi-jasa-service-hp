package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlin.math.max

class AppRepository(
    private val technicianDao: TechnicianDao,
    private val sparePartDao: SparePartDao,
    private val repairJobDao: RepairJobDao,
    private val financialLogDao: FinancialLogDao
) {
    // Flow streams for UI
    val allTechnicians: Flow<List<Technician>> = technicianDao.getAllTechnicians()
    val allSpareParts: Flow<List<SparePart>> = sparePartDao.getAllSpareParts()
    val allRepairJobs: Flow<List<RepairJob>> = repairJobDao.getAllRepairJobs()
    val allFinancialLogs: Flow<List<FinancialLog>> = financialLogDao.getAllFinancialLogs()

    // --- TECHNICIAN METHODS ---
    suspend fun insertTechnician(tech: Technician) = withContext(Dispatchers.IO) {
        technicianDao.insertTechnician(tech)
    }

    suspend fun deleteTechnician(id: Int) = withContext(Dispatchers.IO) {
        technicianDao.deleteTechnicianById(id)
    }

    // --- SPARE PART METHODS ---
    suspend fun insertSparePart(part: SparePart, logExpense: Boolean = false) = withContext(Dispatchers.IO) {
        sparePartDao.insertSparePart(part)
        if (logExpense && part.stock > 0) {
            val totalCost = part.costPrice * part.stock
            financialLogDao.insertFinancialLog(
                FinancialLog(
                    type = "PENGELUARAN",
                    amount = totalCost,
                    description = "Pembelian Stok Suku Cadang: ${part.name} (${part.stock} pcs)"
                )
            )
        }
    }

    suspend fun updateSparePart(part: SparePart) = withContext(Dispatchers.IO) {
        sparePartDao.updateSparePart(part)
    }

    suspend fun addSparePartStock(partId: Int, qtyToAdd: Int) = withContext(Dispatchers.IO) {
        val part = sparePartDao.getSparePartById(partId)
        if (part != null) {
            val newStock = part.stock + qtyToAdd
            sparePartDao.updateStock(partId, newStock)
            // Log expense
            val totalCost = part.costPrice * qtyToAdd
            financialLogDao.insertFinancialLog(
                FinancialLog(
                    type = "PENGELUARAN",
                    amount = totalCost,
                    description = "Restock Suku Cadang: ${part.name} (+$qtyToAdd pcs)"
                )
            )
        }
    }

    suspend fun deleteSparePart(id: Int) = withContext(Dispatchers.IO) {
        sparePartDao.deleteSparePartById(id)
    }

    // --- REPAIR JOB METHODS (With Automatic Stock Deduction and Income Registration) ---
    suspend fun getRepairJobById(id: String): RepairJob? = withContext(Dispatchers.IO) {
        repairJobDao.getRepairJobById(id)
    }

    fun trackRepairJob(id: String): Flow<RepairJob?> {
        return repairJobDao.trackRepairJobFlow(id)
    }

    suspend fun createRepairJob(job: RepairJob) = withContext(Dispatchers.IO) {
        // Insert Repair Job
        repairJobDao.insertRepairJob(job)

        // Deduct spare part stock if specified
        if (job.usedSparePartId != null && job.usedSparePartQty > 0) {
            val part = sparePartDao.getSparePartById(job.usedSparePartId)
            if (part != null) {
                val newStock = max(0, part.stock - job.usedSparePartQty)
                sparePartDao.updateStock(job.usedSparePartId, newStock)
            }
        }
        
        // Log downpayment or entry if any initial expense was incurred
        financialLogDao.insertFinancialLog(
            FinancialLog(
                type = "PEMASUKAN",
                amount = 0.0, // initial entry is 0, or downpayment if required
                description = "Nota Masuk: ${job.id} - ${job.deviceModel} (Pelanggan: ${job.customerName})",
                repairJobId = job.id
            )
        )
    }

    suspend fun updateRepairJob(job: RepairJob) = withContext(Dispatchers.IO) {
        val oldJob = repairJobDao.getRepairJobById(job.id)
        repairJobDao.insertRepairJob(job) // REPLACE/update

        // Handle spare part adjustment if changed
        if (oldJob != null) {
            // Revert old spare part stock
            if (oldJob.usedSparePartId != null && oldJob.usedSparePartQty > 0) {
                val oldPart = sparePartDao.getSparePartById(oldJob.usedSparePartId)
                if (oldPart != null) {
                    sparePartDao.updateStock(oldJob.usedSparePartId, oldPart.stock + oldJob.usedSparePartQty)
                }
            }

            // Deduct new spare part stock
            if (job.usedSparePartId != null && job.usedSparePartQty > 0) {
                val newPart = sparePartDao.getSparePartById(job.usedSparePartId)
                if (newPart != null) {
                    val finalStock = max(0, newPart.stock - job.usedSparePartQty)
                    sparePartDao.updateStock(job.usedSparePartId, finalStock)
                }
            }

            // Trigger Financial Log if changing state to DIAMBIL (Picked up and paid)
            if (oldJob.status != "DIAMBIL" && job.status == "DIAMBIL") {
                val earning = if (job.finalCost > 0) job.finalCost else job.estimatedCost
                financialLogDao.insertFinancialLog(
                    FinancialLog(
                        type = "PEMASUKAN",
                        amount = earning,
                        description = "Pelunasan Service ${job.id}: ${job.deviceModel} - ${job.customerName}",
                        repairJobId = job.id
                    )
                )
            }
        }
    }

    suspend fun updateRepairJobStatusOnly(id: String, newStatus: String, technicianNotes: String = "") = withContext(Dispatchers.IO) {
        val job = repairJobDao.getRepairJobById(id)
        if (job != null) {
            val updatedJob = job.copy(
                status = newStatus,
                notes = if (technicianNotes.isNotEmpty()) technicianNotes else job.notes,
                updatedAt = System.currentTimeMillis()
            )
            updateRepairJob(updatedJob)
        }
    }

    suspend fun deleteRepairJob(id: String) = withContext(Dispatchers.IO) {
        repairJobDao.deleteRepairJobById(id)
    }

    // --- FINANCIAL METRICS & LOGS ---
    suspend fun addCustomFinancialLog(log: FinancialLog) = withContext(Dispatchers.IO) {
        financialLogDao.insertFinancialLog(log)
    }

    suspend fun deleteFinancialLog(id: Int) = withContext(Dispatchers.IO) {
        financialLogDao.deleteLogById(id)
    }

    fun getLogsByTimeframe(start: Long, end: Long): Flow<List<FinancialLog>> {
        return financialLogDao.getLogsByTimeframe(start, end)
    }
}
