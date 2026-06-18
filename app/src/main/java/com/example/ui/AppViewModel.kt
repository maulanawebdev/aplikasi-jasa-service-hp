package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ListenerRegistration

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = AppRepository(
        db.technicianDao(),
        db.sparePartDao(),
        db.repairJobDao(),
        db.financialLogDao()
    )

    // Raw Data Flows from Room
    val technicians: StateFlow<List<Technician>> = repository.allTechnicians
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val spareParts: StateFlow<List<SparePart>> = repository.allSpareParts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val repairJobs: StateFlow<List<RepairJob>> = repository.allRepairJobs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val financialLogs: StateFlow<List<FinancialLog>> = repository.allFinancialLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- NAVIGATION / SCREEN FLOW ---
    var currentRole by mutableStateOf("USER") // "USER" or "ADMIN"
    var currentAdminTab by mutableStateOf("REPAIRS") // "REPAIRS", "INVENTORY", "TECHNICIANS", "FINANCE"
    var backstack = mutableListOf<String>()
    var currentScreen by mutableStateOf("ROLE_SELECTION") // "ROLE_SELECTION", "USER_HOME", "TRACKING_DETAILS", "ADMIN_DASHBOARD", "ADD_REPAIR", "EDIT_REPAIR", "DETAIL_REPAIR"

    // Edit/Detail contexts
    var selectedRepairId by mutableStateOf<String?>(null)

    // --- CUSTOMER TRACKING STATE ---
    var trackInputCode by mutableStateOf("")
    private val _trackedJob = MutableStateFlow<RepairJob?>(null)
    val trackedJob: StateFlow<RepairJob?> = _trackedJob.asStateFlow()
    var isTrackingSearched by mutableStateOf(false)

    // --- INTEGRATED LIVE CHAT STATE (FIREBASE FIRESTORE) ---
    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()
    private var chatListenerRegistration: ListenerRegistration? = null
    var activeChatRepairId by mutableStateOf<String?>(null)

    // Local-first synchronous fallback so it runs beautifully on any blank emulator
    private val localChatBackupMap = mutableMapOf<String, MutableList<ChatMessage>>()

    private fun getFirestore(): FirebaseFirestore? {
        return try {
            FirebaseApp.getInstance()
            FirebaseFirestore.getInstance()
        } catch (e: Exception) {
            try {
                val options = FirebaseOptions.Builder()
                    .setApplicationId("1:555555555555:android:c39a3bcdc75f8a00")
                    .setApiKey("AIzaSyDummyKeyForProperCompilingWorkOnly")
                    .setProjectId("maulana-teknik-chat")
                    .build()
                FirebaseApp.initializeApp(getApplication(), options)
                FirebaseFirestore.getInstance()
            } catch (ex: Exception) {
                null
            }
        }
    }

    fun listenToChatMessages(repairId: String) {
        stopListeningToChat()
        activeChatRepairId = repairId
        val firestore = getFirestore()
        
        if (firestore != null) {
            try {
                chatListenerRegistration = firestore.collection("repairs")
                    .document(repairId)
                    .collection("messages")
                    .orderBy("timestamp", Query.Direction.ASCENDING)
                    .addSnapshotListener { snapshot, error ->
                        if (error != null) {
                            // Fallback to local map if Firestore listener fails or permission error
                            loadLocalFallbackChat(repairId)
                            return@addSnapshotListener
                        }
                        if (snapshot != null) {
                            val messages = snapshot.documents.mapNotNull { doc ->
                                val id = doc.id
                                val senderRole = doc.getString("senderRole") ?: ""
                                val senderName = doc.getString("senderName") ?: ""
                                val message = doc.getString("message") ?: ""
                                val timestamp = doc.getLong("timestamp") ?: 0L
                                ChatMessage(id, senderRole, senderName, message, timestamp)
                            }
                            if (messages.isNotEmpty() || !localChatBackupMap.containsKey(repairId)) {
                                _chatMessages.value = messages
                                // sync local map
                                localChatBackupMap[repairId] = messages.toMutableList()
                            } else {
                                loadLocalFallbackChat(repairId)
                            }
                        } else {
                            loadLocalFallbackChat(repairId)
                        }
                    }
            } catch (e: Exception) {
                loadLocalFallbackChat(repairId)
            }
        } else {
            loadLocalFallbackChat(repairId)
        }
    }

    private fun loadLocalFallbackChat(repairId: String) {
        val list = localChatBackupMap.getOrPut(repairId) {
            mutableListOf(
                ChatMessage(
                    id = "init-1",
                    senderRole = "ADMIN",
                    senderName = "Sistem Maulana Teknik",
                    message = "Halo, ini adalah saluran Live Chat untuk nota perbaikan $repairId. Admin dan Teknisi akan membalas di sini.",
                    timestamp = System.currentTimeMillis() - 600000
                )
            )
        }
        _chatMessages.value = list.toList()
    }

    fun sendChatMessage(repairId: String, senderRole: String, senderName: String, text: String) {
        val timestamp = System.currentTimeMillis()
        val messageId = UUID.randomUUID().toString()
        val newMessage = ChatMessage(messageId, senderRole, senderName, text, timestamp)

        // Write locally first for zero-latency UI update
        val list = localChatBackupMap.getOrPut(repairId) { mutableListOf() }
        list.add(newMessage)
        _chatMessages.value = list.toList()

        // Write to Remote Firestore
        val firestore = getFirestore()
        if (firestore != null) {
            val data = hashMapOf(
                "senderRole" to senderRole,
                "senderName" to senderName,
                "message" to text,
                "timestamp" to timestamp
            )
            firestore.collection("repairs")
                .document(repairId)
                .collection("messages")
                .document(messageId)
                .set(data)
                .addOnFailureListener {
                    // Fail silently, we already have offline and local fallback active
                }
        }
    }

    fun stopListeningToChat() {
        chatListenerRegistration?.remove()
        chatListenerRegistration = null
        activeChatRepairId = null
    }

    // --- INTEGRATED TESTIMONIALS STATE (FIREBASE FIRESTORE) ---
    private val _testimonials = MutableStateFlow<List<Testimonial>>(emptyList())
    val testimonials: StateFlow<List<Testimonial>> = _testimonials.asStateFlow()
    private var testimonialListenerRegistration: ListenerRegistration? = null
    private val localTestimonialBackupList = mutableStateListOf<Testimonial>()

    fun listenToTestimonials() {
        testimonialListenerRegistration?.remove()
        val firestore = getFirestore()
        if (firestore != null) {
            try {
                testimonialListenerRegistration = firestore.collection("testimonials")
                    .orderBy("timestamp", Query.Direction.DESCENDING)
                    .addSnapshotListener { snapshot, error ->
                        if (error != null) {
                            loadLocalFallbackTestimonials()
                            return@addSnapshotListener
                        }
                        if (snapshot != null) {
                            val items = snapshot.documents.mapNotNull { doc ->
                                val id = doc.id
                                val repairJobId = doc.getString("repairJobId") ?: ""
                                val customerName = doc.getString("customerName") ?: ""
                                val deviceModel = doc.getString("deviceModel") ?: ""
                                val rating = doc.getLong("rating")?.toInt() ?: 5
                                val feedback = doc.getString("feedback") ?: ""
                                val timestamp = doc.getLong("timestamp") ?: 0L
                                Testimonial(id, repairJobId, customerName, deviceModel, rating, feedback, timestamp)
                            }
                            if (items.isNotEmpty() || localTestimonialBackupList.isEmpty()) {
                                _testimonials.value = items
                                if (items.isNotEmpty()) {
                                    localTestimonialBackupList.clear()
                                    localTestimonialBackupList.addAll(items)
                                }
                            } else {
                                loadLocalFallbackTestimonials()
                            }
                        } else {
                            loadLocalFallbackTestimonials()
                        }
                    }
            } catch (e: Exception) {
                loadLocalFallbackTestimonials()
            }
        } else {
            loadLocalFallbackTestimonials()
        }
    }

    private fun loadLocalFallbackTestimonials() {
        if (localTestimonialBackupList.isEmpty()) {
            localTestimonialBackupList.addAll(
                listOf(
                    Testimonial(
                        id = "testi-1",
                        repairJobId = "MT-72951",
                        customerName = "Rian Pratama",
                        deviceModel = "iPhone X",
                        rating = 5,
                        feedback = "Sangat puas dengan perbaikannya! Ganti LCD cepat sekali, pengerjaan rapi, dan ada garansi servis. Recommended bgt!",
                        timestamp = System.currentTimeMillis() - 86400000 * 2
                    ),
                    Testimonial(
                        id = "testi-2",
                        repairJobId = "MT-84201",
                        customerName = "Sarah Amalia",
                        deviceModel = "Samsung S20",
                        rating = 4,
                        feedback = "Baterai kembung diganti dlm 30 menit. Mantap pelayanan Maulana Teknik ramah dan informatif.",
                        timestamp = System.currentTimeMillis() - 86400000 * 5
                    )
                )
            )
        }
        _testimonials.value = localTestimonialBackupList.toList()
    }

    fun submitTestimonial(repairJobId: String, customerName: String, deviceModel: String, rating: Int, feedback: String) {
        val timestamp = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        val newTestimonial = Testimonial(id, repairJobId, customerName, deviceModel, rating, feedback, timestamp)

        // Save locally first for instant reactivity
        localTestimonialBackupList.add(0, newTestimonial)
        _testimonials.value = localTestimonialBackupList.toList()

        // Sync to Remote Firestore
        val firestore = getFirestore()
        if (firestore != null) {
            val data = hashMapOf(
                "repairJobId" to repairJobId,
                "customerName" to customerName,
                "deviceModel" to deviceModel,
                "rating" to rating,
                "feedback" to feedback,
                "timestamp" to timestamp
            )
            firestore.collection("testimonials")
                .document(id)
                .set(data)
                .addOnSuccessListener {
                    Toast.makeText(getApplication(), "Terima kasih atas ulasan Anda!", Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener {
                    // Fallback to local is already done
                }
        } else {
            Toast.makeText(getApplication(), "Ulasan disimpan secara lokal. Terima kasih!", Toast.LENGTH_SHORT).show()
        }
    }

    // --- SIMULATED WHATSAPP NOTIFICATION LOG ---
    data class NotificationLog(
        val id: String = UUID.randomUUID().toString(),
        val phone: String,
        val message: String,
        val timestamp: Long = System.currentTimeMillis()
    )
    val whatsappNotificationLogs = mutableStateListOf<NotificationLog>()

    // Initialize mock data if DB is empty
    init {
        listenToTestimonials()
        viewModelScope.launch {
            repository.allTechnicians.first().let { list ->
                if (list.isEmpty()) {
                    seedInitialData()
                }
            }
        }
    }

    private suspend fun seedInitialData() {
        // Seed some technicians
        repository.insertTechnician(Technician(name = "Maulana (Senior)", phone = "081234567890", specialty = "Samsung & Apple Expert"))
        repository.insertTechnician(Technician(name = "Budi Santoso", phone = "081398765432", specialty = "IC & Hardware Specialist"))
        repository.insertTechnician(Technician(name = "Andi Wijaya", phone = "085712345678", specialty = "TV & Electronics Specialist"))

        // Seed some spare parts (Inventory)
        repository.insertSparePart(SparePart(name = "Layar LCD iPhone 11", category = "Screen", stock = 12, costPrice = 350000.0, sellPrice = 600000.0, minStockAlert = 3))
        repository.insertSparePart(SparePart(name = "Baterai Samsung S20", category = "Battery", stock = 8, costPrice = 120000.0, sellPrice = 250000.0, minStockAlert = 4))
        repository.insertSparePart(SparePart(name = "IC Power PM8953", category = "IC Chip", stock = 3, costPrice = 45000.0, sellPrice = 150000.0, minStockAlert = 5)) // Low stock alert!
        repository.insertSparePart(SparePart(name = "Kabel Flex Charger Oppo Reno 5", category = "Flex Cable", stock = 15, costPrice = 25000.0, sellPrice = 80000.0, minStockAlert = 2))

        // Seed some historic repair jobs (Completed and In progress)
        val job1Id = "MT-72951"
        repository.createRepairJob(RepairJob(
            id = job1Id,
            customerName = "Rian Pratama",
            customerPhone = "082123456789",
            deviceModel = "iPhone X",
            deviceType = "HP",
            issueDescription = "Layar pecah dan mati total",
            status = "SELESAI_BISA_DIAMBIL",
            estimatedCost = 650000.0,
            finalCost = 650000.0,
            technicianId = 1,
            usedSparePartId = 1,
            usedSparePartQty = 1,
            createdAt = System.currentTimeMillis() - 86400000 * 3, // 3 days ago
            notes = "Sudah diganti LCD original oem, touchscreen normal."
        ))

        val job2Id = "MT-48293"
        repository.createRepairJob(RepairJob(
            id = job2Id,
            customerName = "Siti Rahma",
            customerPhone = "089678123456",
            deviceModel = "TV LED Polytron 32 inch",
            deviceType = "TV/SPEAKER",
            issueDescription = "Lampu backlight mati, suara ada gambar tidak ada",
            status = "DIKERJAKAN",
            estimatedCost = 350000.0,
            finalCost = 0.0,
            technicianId = 3,
            usedSparePartId = null,
            createdAt = System.currentTimeMillis() - 86400000 * 1, // 1 day ago
            notes = "Sedang proses pembongkaran panel backlight"
        ))
    }

    // --- REPAIR JOBS ACTIONS ---
    fun addRepairJob(
        customerName: String,
        customerPhone: String,
        deviceModel: String,
        deviceType: String,
        issueDescription: String,
        estimatedCost: Double,
        technicianId: Int?,
        usedSparePartId: Int?,
        usedSparePartQty: Int
    ) {
        viewModelScope.launch {
            val uniqueId = "MT-${10000 + (Math.random() * 90000).toInt()}"
            val newJob = RepairJob(
                id = uniqueId,
                customerName = customerName,
                customerPhone = customerPhone,
                deviceModel = deviceModel,
                deviceType = deviceType,
                issueDescription = issueDescription,
                status = "MASUK",
                estimatedCost = estimatedCost,
                finalCost = 0.0,
                technicianId = technicianId,
                usedSparePartId = usedSparePartId,
                usedSparePartQty = usedSparePartQty,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            repository.createRepairJob(newJob)
            triggerWhatsAppNotification(newJob, "MASUK")
            currentScreen = "ADMIN_DASHBOARD"
            currentAdminTab = "REPAIRS"
        }
    }

    fun updateRepairJob(updatedJob: RepairJob) {
        viewModelScope.launch {
            val oldJob = repository.getRepairJobById(updatedJob.id)
            repository.updateRepairJob(updatedJob)
            if (oldJob != null && oldJob.status != updatedJob.status) {
                triggerWhatsAppNotification(updatedJob, updatedJob.status)
            }
            if (selectedRepairId == updatedJob.id) {
                // refresh tracked job if they are actively tracking
                _trackedJob.value = updatedJob
            }
        }
    }

    fun updateRepairStatusOnly(jobId: String, newStatus: String, notes: String = "") {
        viewModelScope.launch {
            val oldJob = repository.getRepairJobById(jobId)
            if (oldJob != null && oldJob.status != newStatus) {
                val finalCostValue = if (newStatus == "DIAMBIL") {
                    if (oldJob.finalCost > 0.0) oldJob.finalCost else oldJob.estimatedCost
                } else {
                    oldJob.finalCost
                }
                
                val updated = oldJob.copy(
                    status = newStatus,
                    notes = if (notes.isNotEmpty()) notes else oldJob.notes,
                    finalCost = finalCostValue,
                    updatedAt = System.currentTimeMillis()
                )
                repository.updateRepairJob(updated)
                triggerWhatsAppNotification(updated, newStatus)
                
                // If actively tracking this job
                if (_trackedJob.value?.id == jobId) {
                    _trackedJob.value = updated
                }
            }
        }
    }

    fun deleteRepairJob(id: String) {
        viewModelScope.launch {
            repository.deleteRepairJob(id)
        }
    }

    // --- TRACKING FOR CUSTOMERS ---
    fun performCustomerTrack() {
        viewModelScope.launch {
            val idGroup = trackInputCode.trim().uppercase()
            val job = repository.getRepairJobById(idGroup)
            _trackedJob.value = job
            isTrackingSearched = true
            if (job != null) {
                currentScreen = "TRACKING_DETAILS"
            } else {
                currentScreen = "USER_HOME"
            }
        }
    }

    fun selectTrackedJobDirectly(jobId: String) {
        viewModelScope.launch {
            val job = repository.getRepairJobById(jobId)
            _trackedJob.value = job
            isTrackingSearched = true
            if (job != null) {
                currentScreen = "TRACKING_DETAILS"
            }
        }
    }

    // --- TECHNICIANS ACTIONS ---
    fun addTechnician(name: String, phone: String, specialty: String) {
        viewModelScope.launch {
            repository.insertTechnician(Technician(name = name, phone = phone, specialty = specialty))
        }
    }

    fun removeTechnician(id: Int) {
        viewModelScope.launch {
            repository.deleteTechnician(id)
        }
    }

    // --- SPARE PART / INVENTORY ACTIONS ---
    fun addSparePart(name: String, category: String, stock: Int, costPrice: Double, sellPrice: Double, minStockAlert: Int = 3) {
        viewModelScope.launch {
            repository.insertSparePart(
                SparePart(name = name, category = category, stock = stock, costPrice = costPrice, sellPrice = sellPrice, minStockAlert = minStockAlert),
                logExpense = true // Automatically log investment to balance sheet
            )
        }
    }

    fun addSparePartStock(partId: Int, qty: Int) {
        viewModelScope.launch {
            repository.addSparePartStock(partId, qty)
        }
    }

    fun removeSparePart(id: Int) {
        viewModelScope.launch {
            repository.deleteSparePart(id)
        }
    }

    // --- FINANCIAL ACTIONS ---
    fun addManualFinancialLog(type: String, amount: Double, description: String) {
        viewModelScope.launch {
            repository.addCustomFinancialLog(
                FinancialLog(type = type, amount = amount, description = description)
            )
        }
    }

    fun removeFinancialLog(id: Int) {
        viewModelScope.launch {
            repository.deleteFinancialLog(id)
        }
    }

    // --- AUTOMATED WHATSAPP NOTIFICATION TRIGGER ---
    private fun triggerWhatsAppNotification(job: RepairJob, status: String) {
        val message = when (status) {
            "MASUK" -> {
                "Halo Kak *${job.customerName}*, peranti *${job.deviceModel}* Anda telah resmi terdaftar di *MAULANA TEKNIK* dengan kode perbaikan [ ${job.id} ]. Perangkat masuk tahap antrean penegakan pengecekan awal. Pantau status langsung lewat aplikasi di handphone Anda! Terima kasih."
            }
            "PENGECEKAN" -> {
                "Halo Kak *${job.customerName}*, peranti *${job.deviceModel}* Anda sedang dalam tahap *Pengecekan Detail* oleh teknisi ahli Maulana Teknik untuk mengenali kesalahan komponen. Estimasi solusi lekas dikabarkan. Kode tracking Anda: [ ${job.id} ]."
            }
            "DIKERJAKAN" -> {
                "Halo Kak *${job.customerName}*, peranti *${job.deviceModel}* Anda kini masuk tahap *Pengerjaan/Perbaikan*. Suku cadang & solder presisi diaplikasikan demi hasil maksimal. Kode tracking Anda: [ ${job.id} ]."
            }
            "SELESAI_BISA_DIAMBIL" -> {
                val totalBiaya = if (job.finalCost > 0) job.finalCost else job.estimatedCost
                val formattedMoney = formatRupiah(totalBiaya)
                "Kabar gembira Kak *${job.customerName}*! Perbaikan *${job.deviceModel}* Anda telah *SELESAI DENGAN SUKSES*! 🎉 Perangkat telah lulus uji kelayakan kontrol kualitas dan sudah dapat DIAMBIL di outlet Maulana Teknik. Total biaya: *$formattedMoney*. Harap tunjukkan kode pelacakan [ ${job.id} ] saat mengambil. Terima kasih!"
            }
            "DIAMBIL" -> {
                val totalBiaya = if (job.finalCost > 0) job.finalCost else job.estimatedCost
                val formattedMoney = formatRupiah(totalBiaya)
                "Terima kasih banyak Kak *${job.customerName}* telah mempercayakan perbaikan *${job.deviceModel}* kepada *MAULANA TEKNIK*. Nota Anda berstatus *LUNAS* senilai *$formattedMoney*. Semua hasil pengerjaan dilindungi garansi. Semoga awet, sehat selalu!"
            }
            else -> "Status perbaikan Anda untuk peranti ${job.deviceModel} berubah menjadi $status. Silakan pantau di Maulana Teknik."
        }

        // Add to our simulated auto-logs
        whatsappNotificationLogs.add(0, NotificationLog(phone = job.customerPhone, message = message))
    }

    // Opens explicit WhatsApp Intent on user phone!
    fun sendRealWhatsAppMessage(context: Context, phone: String, message: String) {
        try {
            // Clean phone number (e.g., convert 08xx to +628xx)
            var formattedPhone = phone.replace(" ", "").replace("-", "")
            if (formattedPhone.startsWith("0")) {
                formattedPhone = "62" + formattedPhone.substring(1)
            } else if (!formattedPhone.startsWith("+") && !formattedPhone.startsWith("62")) {
                formattedPhone = "62" + formattedPhone
            }
            val encodedMsg = Uri.encode(message)
            val uriString = "https://api.whatsapp.com/send?phone=$formattedPhone&text=$encodedMsg"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            Toast.makeText(context, "Mengarahkan ke WhatsApp...", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(context, "Gagal membuka WhatsApp. Pastikan aplikasi terpasang.", Toast.LENGTH_LONG).show()
        }
    }

    // --- HELPER FORMATTING METHODS ---
    fun formatRupiah(amount: Double): String {
        return try {
            val format = NumberFormat.getCurrencyInstance(Locale("in", "ID"))
            format.format(amount).replace("Rp", "Rp ").replace(",00", "")
        } catch (e: Exception) {
            "Rp " + String.format(Locale.US, "%,.0f", amount)
        }
    }

    fun formatDateTime(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
        return sdf.format(Date(timestamp))
    }
}

// Extension to trigger state update for items list beautifully
fun <T> androidx.compose.runtime.snapshots.SnapshotStateList<T>.add0(item: T) {
    this.add(item)
}
