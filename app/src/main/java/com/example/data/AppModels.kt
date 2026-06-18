package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "technicians")
data class Technician(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val phone: String,
    val specialty: String, // HP, Laptop, TV, dll
    val addedDate: Long = System.currentTimeMillis()
)

@Entity(tableName = "spare_parts")
data class SparePart(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val category: String, // HP, Laptop, IC, Screen, Battery, dll
    val stock: Int,
    val costPrice: Double, // Modal
    val sellPrice: Double, // Jual
    val minStockAlert: Int = 5,
    val lastUpdated: Long = System.currentTimeMillis()
)

@Entity(tableName = "repair_jobs")
data class RepairJob(
    @PrimaryKey val id: String, // e.g. "MT-84951"
    val customerName: String,
    val customerPhone: String,
    val deviceModel: String,
    val deviceType: String, // "HP", "LAPTOP", "AUDIO", "TV", "ELEKTRONIK LAIN"
    val issueDescription: String,
    val status: String, // "MASUK", "PENGECEKAN", "DIKERJAKAN", "SELESAI_BISA_DIAMBIL", "DIAMBIL"
    val estimatedCost: Double,
    val finalCost: Double,
    val technicianId: Int?, // Ditugaskan ke teknisi id
    val usedSparePartId: Int?, // Suku cadang yang dipakai (jika ada)
    val usedSparePartQty: Int = 0, // Kuantitas suku cadang yang dipakai
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val notes: String = ""
)

@Entity(tableName = "financial_logs")
data class FinancialLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val type: String, // "PEMASUKAN" (repair final cost) or "PENGELUARAN" (purchase spare part/operasional)
    val amount: Double,
    val description: String,
    val timestamp: Long = System.currentTimeMillis(),
    val repairJobId: String? = null // Reference ke nota perbaikan jika ada
)

data class ChatMessage(
    val id: String = "",
    val senderRole: String = "", // "ADMIN" or "CUSTOMER"
    val senderName: String = "",
    val message: String = "",
    val timestamp: Long = 0L
)

data class Testimonial(
    val id: String = "",
    val repairJobId: String = "",
    val customerName: String = "",
    val deviceModel: String = "",
    val rating: Int = 5,
    val feedback: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
