package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.theme.*
import com.example.util.PdfExporter
import kotlin.math.absoluteValue
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.Date
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Close

@Composable
fun AppUi(viewModel: AppViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current

    // Observe DB state
    val jobs by viewModel.repairJobs.collectAsStateWithLifecycle()
    val parts by viewModel.spareParts.collectAsStateWithLifecycle()
    val techs by viewModel.technicians.collectAsStateWithLifecycle()
    val logs by viewModel.financialLogs.collectAsStateWithLifecycle()
    
    val currentScreen = viewModel.currentScreen

    // Native BackButton handler
    BackHandler(enabled = currentScreen != "ROLE_SELECTION") {
        if (currentScreen == "TRACKING_DETAILS" || currentScreen == "USER_HOME") {
            viewModel.currentScreen = "ROLE_SELECTION"
        } else if (currentScreen == "ADMIN_DASHBOARD") {
            viewModel.currentScreen = "ROLE_SELECTION"
        } else if (currentScreen == "ADD_REPAIR" || currentScreen == "EDIT_REPAIR" || currentScreen == "DETAIL_REPAIR") {
            viewModel.currentScreen = "ADMIN_DASHBOARD"
        }
    }

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AnimatedContent(
            targetState = currentScreen,
            transitionSpec = {
                fadeIn() togetherWith fadeOut()
            },
            label = "ScreenTransition"
        ) { screen ->
            when (screen) {
                "ROLE_SELECTION" -> RoleSelectionScreen(
                    onSelectCustomer = {
                        viewModel.currentRole = "USER"
                        viewModel.currentScreen = "USER_HOME"
                    },
                    onSelectAdmin = {
                        viewModel.currentRole = "ADMIN"
                        viewModel.currentScreen = "ADMIN_DASHBOARD"
                    }
                )
                "USER_HOME" -> UserHomeScreen(viewModel, jobs)
                "TRACKING_DETAILS" -> TrackingDetailsScreen(viewModel)
                "ADMIN_DASHBOARD" -> AdminDashboardScreen(viewModel, jobs, parts, techs, logs)
                "ADD_REPAIR" -> AddRepairScreen(viewModel, parts, techs)
                "EDIT_REPAIR" -> EditRepairScreen(viewModel, parts, techs)
            }
        }

        val activeChatId = viewModel.activeChatRepairId
        if (activeChatId != null) {
            LiveChatScreen(
                viewModel = viewModel,
                repairId = activeChatId,
                onClose = { viewModel.stopListeningToChat() }
            )
        }
    }
}

// --- SCREEN 1: ROLE SELECTION ---
@Composable
fun RoleSelectionScreen(
    onSelectCustomer: () -> Unit,
    onSelectAdmin: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Decorative Programmatic Tech Icon Logo
        Box(
            modifier = Modifier
                .size(100.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.linearGradient(listOf(PrimaryBlue, AccentOrange))),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Build,
                contentDescription = "Logo",
                tint = Color.White,
                modifier = Modifier.size(48.dp)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "MAULANA TEKNIK",
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary,
            letterSpacing = 2.sp
        )

        Text(
            text = "Spesialis Servis HP & Elektronik Terpercaya",
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(48.dp))

        // Role Cards
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onSelectCustomer() }
                .testTag("role_customer_card"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(PrimaryBlue.copy(alpha = 0.1f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = "Customer",
                        tint = PrimaryBlue,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = "Portal Pelanggan",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Lacak perbaikan gawai Anda secara transparan & real-time di sini.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onSelectAdmin() }
                .testTag("role_admin_card"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(AccentOrange.copy(alpha = 0.1f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AdminPanelSettings,
                        contentDescription = "Admin",
                        tint = AccentOrange,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = "Dashboard Admin",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Buat nota QR, atur antrean, monitor stok suku cadang, & cetak laporan.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Text(
            text = "Maulana Teknik v2.1.0 • Offline-First Secure",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f)
        )
    }
}

// --- SCREEN 2: CUSTOMER PORTAL ---
@Composable
fun UserHomeScreen(viewModel: AppViewModel, jobs: List<RepairJob>) {
    val testimonials by viewModel.testimonials.collectAsStateWithLifecycle()
    var placeholderText = "Masukkan No. Nota (Contoh: MT-72951)"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Upper Splash Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                .background(Brush.verticalGradient(listOf(PrimaryBlue, PrimaryBlue.copy(alpha = 0.8f))))
                .padding(top = 28.dp, bottom = 32.dp, start = 24.dp, end = 24.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Build,
                            contentDescription = "Back",
                            tint = SecondaryGold,
                            modifier = Modifier
                                .size(28.dp)
                                .clickable { viewModel.currentScreen = "ROLE_SELECTION" }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "MAULANA TEKNIK",
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            fontSize = 20.sp,
                            letterSpacing = 1.sp
                        )
                    }

                    Box(
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                            .clickable { viewModel.currentScreen = "ROLE_SELECTION" }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Keluar", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Lacak Gawai Anda Secara Real-Time!",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Layanan transparan paripurna. Cukup masukkan nomor nota perbaikan Anda di bawah.",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.8f)
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Search Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = viewModel.trackInputCode,
                        onValueChange = { viewModel.trackInputCode = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("customer_search_input"),
                        placeholder = { Text(placeholderText, color = Color.Gray, fontSize = 13.sp) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = SecondaryGold,
                            unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = TextDark,
                            unfocusedTextColor = TextDark
                        ),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = { viewModel.performCustomerTrack() },
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("customer_search_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = SecondaryGold),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Filled.Search, contentDescription = "Search", tint = TextDark)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hot Shortcut
            item {
                Text(
                    text = "Antrean Aktif Saat Ini",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            if (jobs.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Filled.Info, contentDescription = "Empty", tint = Color.Gray, modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Belum ada antrean perbaikan aktif masuk.", fontSize = 12.sp, textAlign = TextAlign.Center)
                        }
                    }
                }
            } else {
                items(jobs) { job ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.selectTrackedJobDirectly(job.id) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(
                                            when(job.deviceType) {
                                                "HP" -> PrimaryBlue.copy(alpha = 0.1f)
                                                else -> AccentOrange.copy(alpha = 0.1f)
                                            },
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = when(job.deviceType) {
                                            "HP" -> Icons.Filled.PhoneAndroid
                                            "TV/SPEAKER" -> Icons.Filled.Tv
                                            else -> Icons.Filled.DevicesOther
                                        },
                                        contentDescription = "Device",
                                        tint = if (job.deviceType == "HP") PrimaryBlue else AccentOrange,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = job.deviceModel,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "Nota: ${job.id} • ${job.customerName}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                }
                            }
                            
                            // Status Pill
                            StatusPill(status = job.status)
                        }
                    }
                }
            }

            // Standards list
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Layanan Kami Termasuk",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ServiceOfferCard(
                        icon = Icons.Filled.Smartphone,
                        title = "Service HP",
                        desc = "Ganti LCD, baterai, IC power, konektor charger ponsel cerdas.",
                        modifier = Modifier.weight(1f)
                    )
                    ServiceOfferCard(
                        icon = Icons.Filled.Tv,
                        title = "Elektronik",
                        desc = "Perbaikan TV LED, speaker aktif, laptop, dan amplifier.",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Testimonials Section
            if (testimonials.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Apa Kata Pelanggan Kami? (Testimoni)",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                items(testimonials) { testimonial ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("testimonial_card_${testimonial.id}"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = testimonial.customerName,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Reparasi: ${testimonial.deviceModel}",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                    )
                                }
                                
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    for (i in 1..5) {
                                        Icon(
                                            imageVector = Icons.Filled.Star,
                                            contentDescription = "Star",
                                            tint = if (i <= testimonial.rating) SecondaryGold else Color.LightGray.copy(alpha = 0.5f),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                            
                            if (testimonial.feedback.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "\"${testimonial.feedback}\"",
                                    fontSize = 12.sp,
                                    fontStyle = FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ServiceOfferCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, desc: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(imageVector = icon, contentDescription = title, tint = PrimaryBlue, modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.height(10.dp))
            Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(desc, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }
    }
}

// --- SCREEN 3: TRACKING DETAILS TIMELINE + QR CODE ---
@Composable
fun TrackingDetailsScreen(viewModel: AppViewModel) {
    val jobState by viewModel.trackedJob.collectAsStateWithLifecycle()
    val job = jobState ?: return

    val steps = listOf(
        Triple("MASUK", "Penerimaan Gawai", "Nota masuk antrean check awal"),
        Triple("PENGECEKAN", "Tahap Pemeriksaan", "Teknisi mengidentifikasi kerusakan"),
        Triple("DIKERJAKAN", "Sedang Diperbaiki", "Suku cadang dipasang & solder"),
        Triple("SELESAI_BISA_DIAMBIL", "Selesai & Siap Ambil", "Lolos QC & menunggu pengambilan"),
        Triple("DIAMBIL", "Sudah Diambil (Lunas)", "Sudah diserahterimakan, garansi aktif")
    )

    // Match status index
    val activeIndex = steps.indexOfFirst { it.first == job.status }.let { if (it == -1) 0 else it }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // App bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp, start = 16.dp, end = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { viewModel.currentScreen = "USER_HOME" }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = "Nota Pelacakan #${job.id}",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Nota details Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column {
                                Text(
                                    text = "INFORMASI PERANTI",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryBlue
                                )
                                Text(
                                    text = job.deviceModel,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            // Call WhatsApp Button
                            Button(
                                onClick = { 
                                    viewModel.sendRealWhatsAppMessage(
                                        context = viewModel.getApplication(),
                                        phone = "081234567890", // Shop phone
                                        message = "Halo CS Maulana Teknik, saya ingin bertanya tentang status nota ${job.id} (${job.deviceModel})."
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366))
                            ) {
                                Icon(Icons.Filled.Message, contentDescription = "WA", modifier = Modifier.size(16.dp), tint = Color.White)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Tanya WA", fontSize = 11.sp, color = Color.White)
                            }
                        }

                        Divider(modifier = Modifier.padding(vertical = 12.dp))

                        InfoRow(label = "Pelanggan", value = job.customerName)
                        InfoRow(label = "Kategori", value = job.deviceType)
                        InfoRow(label = "Masalah / Gejala", value = job.issueDescription)
                        InfoRow(label = "Estimasi Biaya", value = viewModel.formatRupiah(job.estimatedCost))
                        if (job.finalCost > 0.0 || job.status == "DIAMBIL") {
                            InfoRow(label = "Biaya Akhir (Lunas)", value = viewModel.formatRupiah(if (job.finalCost > 0.0) job.finalCost else job.estimatedCost), valueColor = AccentOrange)
                        }
                        if (job.notes.isNotEmpty()) {
                            InfoRow(label = "Catatan Teknisi", value = job.notes)
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { 
                                    viewModel.listenToChatMessages(job.id)
                                },
                                modifier = Modifier.weight(1f).testTag("customer_live_chat_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                                contentPadding = PaddingValues(vertical = 10.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.Forum, contentDescription = "Live Chat", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Live Chat dengan Admin (Firestore)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Real-time Visual Timeline Progress
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "STATUS PENGERJAAN REAL-TIME",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryBlue
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        // Drawing vertical timeline stepper
                        steps.forEachIndexed { index, pair ->
                            val isCompleted = index <= activeIndex
                            val isActive = index == activeIndex

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                // Left Stem Circles
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isActive -> SecondaryGold
                                                    isCompleted -> ColorStatusSelesai
                                                    else -> Color.LightGray.copy(alpha = 0.5f)
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isCompleted && !isActive) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "Done",
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        } else {
                                            Text(
                                                text = (index + 1).toString(),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isActive || isCompleted) Color.White else Color.Gray
                                            )
                                        }
                                    }
                                    
                                    // Vertical line representing flow between steps
                                    if (index < steps.size - 1) {
                                        Box(
                                            modifier = Modifier
                                                .width(2.dp)
                                                .height(32.dp)
                                                .background(
                                                    if (index < activeIndex) ColorStatusSelesai else Color.LightGray.copy(alpha = 0.5f)
                                                )
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(16.dp))

                                // Step details
                                Column {
                                    Text(
                                        text = pair.second,
                                        fontSize = 14.sp,
                                        fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Bold,
                                        color = if (isActive) SecondaryGold else if (isCompleted) MaterialTheme.colorScheme.onSurface else Color.Gray
                                    )
                                    Text(
                                        text = pair.third,
                                        fontSize = 11.sp,
                                        color = if (isCompleted) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f) else Color.Gray.copy(alpha = 0.5f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Programmatic QR Code printed representation
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "BUKTI PENDAFTARAN NOTA",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryBlue
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        // Programmative Canvas QR Creator 
                        Box(
                            modifier = Modifier
                                .size(150.dp)
                                .background(Color.White)
                                .border(1.dp, Color.LightGray, RoundedCornerShape(8.dp))
                                .padding(12.dp)
                        ) {
                            SimulatedQRCode(
                                text = "https://maulanateknik.com/track/${job.id}",
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Tunjukkan QR ini beserta ponsel saat penjemputan barang di kasir.",
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }
            }

            // Customer Testimonials Submission Card
            val isJobCompleted = job.status == "SELESAI_BISA_DIAMBIL" || job.status == "DIAMBIL"
            if (isJobCompleted) {
                item {
                    val testimonials by viewModel.testimonials.collectAsStateWithLifecycle()
                    val existingTestimonial = testimonials.find { it.repairJobId == job.id }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 24.dp)
                            .testTag("testimonial_submission_card"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(20.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "ULASAN PELAYANAN",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = AccentOrange,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            if (existingTestimonial != null) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(ColorStatusSelesai.copy(alpha = 0.1f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Success",
                                        tint = ColorStatusSelesai,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Terima Kasih Atas Ulasan Anda!",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Masukan Anda sangat berarti bagi peningkatan kualitas layanan kami.",
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val rate = existingTestimonial.rating
                                    for (i in 1..5) {
                                        Icon(
                                            imageVector = Icons.Filled.Star,
                                            contentDescription = "Star $i",
                                            tint = if (i <= rate) SecondaryGold else Color.LightGray.copy(alpha = 0.5f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                
                                if (existingTestimonial.feedback.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "\"${existingTestimonial.feedback}\"",
                                            fontSize = 12.sp,
                                            fontStyle = FontStyle.Italic,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            modifier = Modifier.padding(14.dp),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "Bagaimana pengalaman Anda menggunakan layanan Maulana Teknik?",
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                )
                                Spacer(modifier = Modifier.height(14.dp))

                                var selectedRating by remember { mutableStateOf(5) }
                                var feedbackText by remember { mutableStateOf("") }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    for (i in 1..5) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clickable { selectedRating = i }
                                                .testTag("star_rating_button_$i"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Star,
                                                contentDescription = "Bintang $i",
                                                tint = if (i <= selectedRating) SecondaryGold else Color.LightGray,
                                                modifier = Modifier.size(32.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                OutlinedTextField(
                                    value = feedbackText,
                                    onValueChange = { feedbackText = it },
                                    placeholder = { Text("Ketik kritik, saran, atau pujian Anda di sini...", fontSize = 12.sp) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("testimonial_feedback_input"),
                                    maxLines = 4,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = AccentOrange,
                                        unfocusedBorderColor = Color.LightGray
                                    )
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                Button(
                                    onClick = {
                                        viewModel.submitTestimonial(
                                            repairJobId = job.id,
                                            customerName = job.customerName,
                                            deviceModel = job.deviceModel,
                                            rating = selectedRating,
                                            feedback = feedbackText.trim()
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("submit_testimonial_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AccentOrange)
                                ) {
                                    Text("Kirim Testimoni & Penilaian", fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InfoRow(label: String, value: String, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            modifier = Modifier.weight(1.5f),
            textAlign = TextAlign.End
        )
    }
}

// --- SCREEN 4: ADMIN VIEW MASTER DASHBOARD ---
@Composable
fun AdminDashboardScreen(
    viewModel: AppViewModel,
    jobs: List<RepairJob>,
    parts: List<SparePart>,
    techs: List<Technician>,
    logs: List<FinancialLog>
) {
    val activeTab = viewModel.currentAdminTab

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // App bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(PrimaryBlue, AccentOrange)))
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "MAULANA TEKNIK",
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    fontSize = 18.sp
                )
                Text("Portal Administrasi & Teknisi", color = Color.White.copy(0.8f), fontSize = 11.sp)
            }
            
            Button(
                onClick = { viewModel.currentScreen = "ROLE_SELECTION" },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(0.2f)),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("Portal User", color = Color.White, fontSize = 11.sp)
            }
        }

        // Horizontal navigation tabs
        TabRow(
            selectedTabIndex = when(activeTab) {
                "REPAIRS" -> 0
                "INVENTORY" -> 1
                "TECHNICIANS" -> 2
                else -> 3
            }
        ) {
            Tab(selected = activeTab == "REPAIRS", onClick = { viewModel.currentAdminTab = "REPAIRS" }) {
                Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.Assignment, contentDescription = "Repairs")
                    Text("Nota Service", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            Tab(selected = activeTab == "INVENTORY", onClick = { viewModel.currentAdminTab = "INVENTORY" }) {
                Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.Inventory, contentDescription = "Inventory")
                    Text("Suku Cadang", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            Tab(selected = activeTab == "TECHNICIANS", onClick = { viewModel.currentAdminTab = "TECHNICIANS" }) {
                Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.BarChart, contentDescription = "Analytics")
                    Text("Teknisi", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            Tab(selected = activeTab == "FINANCE", onClick = { viewModel.currentAdminTab = "FINANCE" }) {
                Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.AttachMoney, contentDescription = "Finance")
                    Text("Keuangan", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Active Tab Display
        Box(modifier = Modifier.weight(1f)) {
            when(activeTab) {
                "REPAIRS" -> AdminRepairsTab(viewModel, jobs, parts, techs)
                "INVENTORY" -> AdminInventoryTab(viewModel, parts)
                "TECHNICIANS" -> AdminTechniciansTab(viewModel, techs, jobs)
                "FINANCE" -> AdminFinanceTab(viewModel, logs)
            }
        }
    }
}

// 4.1 ADMIN TRANS TAB: REPAIR JOBS
@Composable
fun AdminRepairsTab(viewModel: AppViewModel, jobs: List<RepairJob>, parts: List<SparePart>, techs: List<Technician>) {
    var filterStatus by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    
    // Dialog control for updating status
    var showStatusDialog by remember { mutableStateOf(false) }
    var selectedJobForStatus by remember { mutableStateOf<RepairJob?>(null) }
    var tempStatusSelected by remember { mutableStateOf("") }
    var tempNotes by remember { mutableStateOf("") }

    val filteredJobs = jobs.filter {
        val matchesStatus = filterStatus == "ALL" || it.status == filterStatus
        val matchesSearch = it.customerName.contains(searchQuery, true) || 
                            it.deviceModel.contains(searchQuery, true) ||
                            it.id.contains(searchQuery, true)
        matchesStatus && matchesSearch
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            // Search Input
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Cari Berdasarkan Nama, Model, Kode Nota...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Horizon Tag Filters
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val statuses = listOf(
                    "ALL" to "Semua",
                    "MASUK" to "Masuk",
                    "PENGECEKAN" to "Pencegahan",
                    "DIKERJAKAN" to "Dikerjakan",
                    "SELESAI_BISA_DIAMBIL" to "Siap Ambil",
                    "DIAMBIL" to "Selesai"
                )
                items(statuses) { item ->
                    val isSelected = filterStatus == item.first
                    FilterChip(
                        selected = isSelected,
                        onClick = { filterStatus = item.first },
                        label = { Text(item.second) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (filteredJobs.isEmpty()) {
                    item {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth().padding(24.dp)
                        ) {
                            Icon(Icons.Filled.ReceiptLong, contentDescription = "Empty", tint = Color.LightGray, modifier = Modifier.size(56.dp))
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Tidak ada nota perbaikan yang sesuai filter.", color = Color.Gray, fontSize = 13.sp)
                        }
                    }
                } else {
                    items(filteredJobs) { job ->
                        val assignedTechName = techs.find { it.id == job.technicianId }?.name ?: "Belum ditugaskan"
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = job.id,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 15.sp,
                                        color = PrimaryBlue
                                    )
                                    StatusPill(status = job.status)
                                }

                                Text(
                                    text = job.deviceModel,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )

                                Text(text = "Pelanggan: ${job.customerName} (${job.customerPhone})", fontSize = 12.sp)
                                Text(text = "Teknisi: $assignedTechName", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "Didaftar: ${viewModel.formatDateTime(job.createdAt)}",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Dynamic Live Chat Administrasi Button
                                    Button(
                                         onClick = {
                                             viewModel.listenToChatMessages(job.id)
                                         },
                                         contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                         shape = RoundedCornerShape(8.dp),
                                         colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                                         modifier = Modifier.testTag("admin_live_chat_button_${job.id}")
                                     ) {
                                         Icon(Icons.Filled.Forum, contentDescription = "Live Chat", modifier = Modifier.size(14.dp), tint = Color.White)
                                         Spacer(modifier = Modifier.width(6.dp))
                                         Text("Chat Pelanggan", fontSize = 11.sp, color = Color.White)
                                     }
                                    // Quick WhatsApp Notify button
                                    OutlinedButton(
                                        onClick = {
                                            selectedJobForStatus = job
                                            tempStatusSelected = job.status
                                            tempNotes = job.notes
                                            showStatusDialog = true
                                        },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit Status", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Update Status", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // FAB to add new service order (Create slip nota / invoice)
        FloatingActionButton(
            onClick = { viewModel.currentScreen = "ADD_REPAIR" },
            containerColor = AccentOrange,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
                .testTag("admin_add_repair_fab")
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Add Nota")
        }
    }

    // UPDATE STATUS & OPTIONAL WHATSAPP DISPATCH DIALOG
    if (showStatusDialog && selectedJobForStatus != null) {
        val activeJob = selectedJobForStatus!!
        AlertDialog(
            onDismissRequest = { showStatusDialog = false },
            title = { Text("Update Gawai ${activeJob.deviceModel}") },
            text = {
                Column {
                    Text("Kode Pelacakan: ${activeJob.id}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Ubah Status Perbaikan:", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    
                    val mapStatuses = listOf(
                        "MASUK" to "Masuk Antrean",
                        "PENGECEKAN" to "Tahap Pengecekan",
                        "DIKERJAKAN" to "Sedang Dikerjakan",
                        "SELESAI_BISA_DIAMBIL" to "Selesai (Siap Pengambilan)",
                        "DIAMBIL" to "Sudah Diambil (Lunas)"
                    )
                    
                    var expandedStatus by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.fillMaxWidth().clickable { expandedStatus = true }) {
                        OutlinedTextField(
                            value = mapStatuses.find { it.first == tempStatusSelected }?.second ?: tempStatusSelected,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, "") },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = false,
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                disabledBorderColor = MaterialTheme.colorScheme.outline
                            )
                        )
                        DropdownMenu(expanded = expandedStatus, onDismissRequest = { expandedStatus = false }) {
                            mapStatuses.forEach {
                                DropdownMenuItem(
                                    text = { Text(it.second) },
                                    onClick = {
                                        tempStatusSelected = it.first
                                        expandedStatus = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = tempNotes,
                        onValueChange = { tempNotes = it },
                        label = { Text("Catatan Pengerjaan (misal: Kerusakan IC)") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Notifikasi WhatsApp otomatis akan didaftarkan ke logs sistem saat disimpan.",
                        fontSize = 10.sp,
                        color = Color.Gray,
                        fontStyle = FontStyle.Italic
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateRepairStatusOnly(activeJob.id, tempStatusSelected, tempNotes)
                        showStatusDialog = false
                    }
                ) {
                    Text("Simpan & Kirim WA")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStatusDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

// 4.2 ADMIN TAB: INVENTORY
@Composable
fun AdminInventoryTab(viewModel: AppViewModel, parts: List<SparePart>) {
    var showAddPartDialog by remember { mutableStateOf(false) }
    var showRestockDialog by remember { mutableStateOf(false) }
    var selectedPartForRestock by remember { mutableStateOf<SparePart?>(null) }
    var restockQtyStr by remember { mutableStateOf("") }

    // Forms
    var newPartName by remember { mutableStateOf("") }
    var newPartCat by remember { mutableStateOf("") }
    var newPartStock by remember { mutableStateOf("") }
    var newPartCost by remember { mutableStateOf("") }
    var newPartSell by remember { mutableStateOf("") }
    var newPartMinAlert by remember { mutableStateOf("3") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Manajemen Suku Cadang",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Button(
                onClick = { showAddPartDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add")
                Spacer(modifier = Modifier.width(4.dp))
                Text("Baru")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(parts) { part ->
                val isLow = part.stock <= part.minStockAlert
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isLow) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f) 
                                         else MaterialTheme.colorScheme.surface
                    ),
                    border = if (isLow) borderStrokeForCard() else null
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = part.name,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (isLow) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Badge(containerColor = MaterialTheme.colorScheme.error) {
                                        Text("MENIPIS", fontSize = 9.sp, color = Color.White, modifier = Modifier.padding(2.dp))
                                    }
                                }
                            }
                            Text(text = "Kategori: ${part.category}", fontSize = 11.sp, color = Color.Gray)
                            Text(
                                text = "Stok Sedia: ${part.stock} pcs (Min: ${part.minStockAlert})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Harga: ${viewModel.formatRupiah(part.sellPrice)} (Beli: ${viewModel.formatRupiah(part.costPrice)})",
                                fontSize = 12.sp
                            )
                        }

                        Button(
                            onClick = {
                                selectedPartForRestock = part
                                restockQtyStr = ""
                                showRestockDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SecondaryGold),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Restock", fontSize = 11.sp, color = TextDark)
                        }
                    }
                }
            }
        }
    }

    // RESTOCK DIALOG (Automatic financial log trigger!)
    if (showRestockDialog && selectedPartForRestock != null) {
        val part = selectedPartForRestock!!
        AlertDialog(
            onDismissRequest = { showRestockDialog = false },
            title = { Text("Restock ${part.name}") },
            text = {
                Column {
                    Text("Stok Terdaftar Saat Ini: ${part.stock} pcs", fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = restockQtyStr,
                        onValueChange = { restockQtyStr = it },
                        label = { Text("Tambah Stok (Unit)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val previewQty = restockQtyStr.toIntOrNull() ?: 0
                    val totalCost = previewQty * part.costPrice
                    Text(
                        text = "Total Modal Belanja: ${viewModel.formatRupiah(totalCost)}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = AccentOrange
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val qty = restockQtyStr.toIntOrNull() ?: 0
                        if (qty > 0) {
                            viewModel.addSparePartStock(part.id, qty)
                        }
                        showRestockDialog = false
                    }
                ) {
                    Text("Beli & Restock")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestockDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    // ADD NEW COMPONENT DIALOG
    if (showAddPartDialog) {
        AlertDialog(
            onDismissRequest = { showAddPartDialog = false },
            title = { Text("Tambah Suku Cadang Sediaan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = newPartName, onValueChange = { newPartName = it }, label = { Text("Nama Sparepart") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = newPartCat, onValueChange = { newPartCat = it }, label = { Text("Kategori (Screen, Battery, IC, dll)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = newPartStock, onValueChange = { newPartStock = it }, label = { Text("Jumlah Stok Awal") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = newPartCost, onValueChange = { newPartCost = it }, label = { Text("Harga Modal (IDR)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = newPartSell, onValueChange = { newPartSell = it }, label = { Text("Harga Jual Toko (IDR)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = newPartMinAlert, onValueChange = { newPartMinAlert = it }, label = { Text("Batas Peringatan Paling Sedikit") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val stock = newPartStock.toIntOrNull() ?: 0
                        val cost = newPartCost.toDoubleOrNull() ?: 0.0
                        val sell = newPartSell.toDoubleOrNull() ?: 0.0
                        val min = newPartMinAlert.toIntOrNull() ?: 3
                        
                        if (newPartName.isNotEmpty() && newPartCat.isNotEmpty() && stock >= 0 && cost >= 0.0 && sell >= 0.0) {
                            viewModel.addSparePart(newPartName, newPartCat, stock, cost, sell, min)
                            showAddPartDialog = false
                            // Clear form
                            newPartName = ""
                            newPartCat = ""
                            newPartStock = ""
                            newPartCost = ""
                            newPartSell = ""
                        }
                    }
                ) {
                    Text("Daftar & Belanja")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddPartDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
fun borderStrokeForCard(): androidx.compose.foundation.BorderStroke {
    return androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error)
}

// 4.3 ADMIN ANALYTICS TAB: TECHNICIANS
@Composable
fun AdminTechniciansTab(viewModel: AppViewModel, techs: List<Technician>, jobs: List<RepairJob>) {
    var showAddTechDialog by remember { mutableStateOf(false) }
    var techName by remember { mutableStateOf("") }
    var techPhone by remember { mutableStateOf("") }
    var techSpec by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Monitor Scorecard Teknisi",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Button(
                onClick = { showAddTechDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add")
                Spacer(modifier = Modifier.width(4.dp))
                Text("Teknisi")
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(techs) { tech ->
                // Calculate performance statistics dynamically based on real data in DB
                val assignedJobs = jobs.filter { it.technicianId == tech.id }
                val completedJobs = assignedJobs.filter { it.status == "SELESAI_BISA_DIAMBIL" || it.status == "DIAMBIL" }
                val activeJobs = assignedJobs.size - completedJobs.size
                
                // Calculate revenue from final costs of jobs completed by this tech
                val revenueGenerated = completedJobs.sumOf { if (it.finalCost > 0) it.finalCost else it.estimatedCost }
                
                val completionRate = if (assignedJobs.isNotEmpty()) {
                    (completedJobs.size.toFloat() / assignedJobs.size.toFloat() * 100).toInt()
                } else {
                    100
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = tech.name,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Spesialisasi: ${tech.specialty} • ${tech.phone}",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                            }
                            
                            // Delete button if not Senior
                            if (!tech.name.contains("Senior")) {
                                IconButton(
                                    onClick = { viewModel.removeTechnician(tech.id) }
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = Color.LightGray)
                                }
                            }
                        }

                        Divider(modifier = Modifier.padding(vertical = 12.dp))

                        // Score cards
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("AKTIF JALAN", fontSize = 10.sp, color = Color.Gray)
                                Text("$activeJobs Gawai", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                            Column {
                                Text("SELESAI", fontSize = 10.sp, color = Color.Gray)
                                Text("${completedJobs.size} Gawai", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = ColorStatusSelesai)
                            }
                            Column {
                                Text("EFISIENSI", fontSize = 10.sp, color = Color.Gray)
                                Text("$completionRate%", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = SecondaryGold)
                            }
                            Column {
                                Text("KAS MASUK", fontSize = 10.sp, color = Color.Gray)
                                Text(viewModel.formatRupiah(revenueGenerated), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = PrimaryBlue)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Visual Completion Ratio Bar
                        Text("Grafik Rasio Penyelesaian", fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(Color.LightGray.copy(alpha = 0.3f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(if (completionRate > 0) completionRate / 100f else 0.05f)
                                    .clip(CircleShape)
                                    .background(Brush.horizontalGradient(listOf(SecondaryGold, ColorStatusSelesai)))
                            )
                        }
                    }
                }
            }
        }
    }

    // ADD TECHNICIAN DIALOG
    if (showAddTechDialog) {
        AlertDialog(
            onDismissRequest = { showAddTechDialog = false },
            title = { Text("Daftar Ahli Teknisi Baru") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = techName, onValueChange = { techName = it }, label = { Text("Nama Lengkap") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = techPhone, onValueChange = { techPhone = it }, label = { Text("No. HP / WA") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = techSpec, onValueChange = { techSpec = it }, label = { Text("Spesialis (HP, Laptop, Audio, TV)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (techName.isNotEmpty() && techPhone.isNotEmpty()) {
                            viewModel.addTechnician(techName, techPhone, techSpec)
                            showAddTechDialog = false
                            techName = ""
                            techPhone = ""
                            techSpec = ""
                        }
                    }
                ) {
                    Text("Daftarkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddTechDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

// 4.4 ADMIN FINANCIAL TAB & EXPORT PDF REPORT
@Composable
fun AdminFinanceTab(viewModel: AppViewModel, logs: List<FinancialLog>) {
    val context = LocalContext.current
    var inputAmount by remember { mutableStateOf("") }
    var inputDesc by remember { mutableStateOf("") }
    var inputType by remember { mutableStateOf("PEMASUKAN") } // or PENGELUARAN

    // Calculate sum of entire ledger state
    val totalIncome = logs.filter { it.type == "PEMASUKAN" }.sumOf { it.amount }
    val totalExpense = logs.filter { it.type == "PENGELUARAN" }.sumOf { it.amount }
    val netProfit = totalIncome - totalExpense

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        // Financial KPIs Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)), // Light Green
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("OMSET", fontSize = 10.sp, color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                    Text(viewModel.formatRupiah(totalIncome), fontWeight = FontWeight.Black, fontSize = 14.sp, color = Color(0xFF2E7D32))
                }
            }
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)) // Light Red
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("BIAYA/BELANJA", fontSize = 10.sp, color = Color(0xFFC62828), fontWeight = FontWeight.Bold)
                    Text(viewModel.formatRupiah(totalExpense), fontWeight = FontWeight.Black, fontSize = 14.sp, color = Color(0xFFC62828))
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = if (netProfit >= 0) Color(0xFFE0F2F1) else Color(0xFFFFE0B2))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("LABA BERSIH BULANAN", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.DarkGray)
                    Text(viewModel.formatRupiah(netProfit), fontSize = 20.sp, fontWeight = FontWeight.Black, color = if (netProfit >= 0) Color(0xFF004D40) else Color(0xFFE65100))
                }
                
                // MAIN ACTION BUTTON: EXPORT TO PDF!
                Button(
                    onClick = {
                        val simpleMonth = SimpleDateFormat("MMMM yyyy", Locale("id", "ID")).format(Date())
                        PdfExporter.exportFinancialReport(
                            context = context,
                            logs = logs,
                            monthYearTitle = simpleMonth,
                            totalIncome = totalIncome,
                            totalExpense = totalExpense,
                            netProfit = netProfit
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ThemeActivitySharePDFColor()),
                    modifier = Modifier.testTag("export_pdf_button")
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = "PDF")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ekspor PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Form to add quick manual logs (e.g. rent, coffee operasional, retail)
        Text("Catat Arus Kas Manual (Non-Service)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = inputDesc,
                onValueChange = { inputDesc = it },
                placeholder = { Text("Keperluan: Listrik / Kopi", fontSize = 10.sp) },
                singleLine = true,
                modifier = Modifier.weight(1.5f),
                textStyle = TextStyleFontNormal()
            )
            OutlinedTextField(
                value = inputAmount,
                onValueChange = { inputAmount = it },
                placeholder = { Text("Jumlah (Rp)", fontSize = 10.sp) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1.2f),
                textStyle = TextStyleFontNormal()
            )

            // Income / Expense switcher
            Box(modifier = Modifier.weight(1f)) {
                Button(
                    onClick = { inputType = if (inputType == "PEMASUKAN") "PENGELUARAN" else "PEMASUKAN" },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (inputType == "PEMASUKAN") Color(0xFF4CAF50) else Color(0xFFF44336)
                    ),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(if (inputType == "PEMASUKAN") "+ Masuk" else "- Keluar", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }

            IconButton(
                onClick = {
                    val amount = inputAmount.toDoubleOrNull() ?: 0.0
                    if (inputDesc.isNotEmpty() && amount > 0.0) {
                        viewModel.addManualFinancialLog(inputType, amount, inputDesc)
                        // Reset forms
                        inputDesc = ""
                        inputAmount = ""
                    }
                },
                modifier = Modifier.background(PrimaryBlue, CircleShape)
            ) {
                Icon(Icons.Filled.Check, contentDescription = "Save Log", tint = Color.White)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // List logs ledger
        Text("Daftar Buku Besar Keuangan (Real-Time)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(modifier = Modifier.height(6.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(logs) { log ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1.5f)) {
                            Text(log.description, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(viewModel.formatDateTime(log.timestamp), fontSize = 10.sp, color = Color.Gray)
                        }
                        
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                            Text(
                                text = if (log.type == "PEMASUKAN") "+ ${viewModel.formatRupiah(log.amount)}" 
                                       else "- ${viewModel.formatRupiah(log.amount)}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                color = if (log.type == "PEMASUKAN") Color(0xFF2E7D32) else Color(0xFFC62828)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            IconButton(onClick = { viewModel.removeFinancialLog(log.id) }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Filled.Close, contentDescription = "Delete", tint = Color.LightGray, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ThemeActivitySharePDFColor(): Color {
    return PrimaryBlue
}

@Composable
fun TextStyleFontNormal(): androidx.compose.ui.text.TextStyle {
    return androidx.compose.ui.text.TextStyle(fontSize = 12.sp)
}

// --- SCREEN 5: ADD NEW REPAIR JOB SLIP FORM (NOTA BARU) ---
@Composable
fun AddRepairScreen(viewModel: AppViewModel, parts: List<SparePart>, techs: List<Technician>) {
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var deviceModel by remember { mutableStateOf("") }
    var deviceType by remember { mutableStateOf("HP") } // "HP", "LAPTOP", "TV/SPEAKER", "AUDIO", "LAINNYA"
    var issueDescription by remember { mutableStateOf("") }
    var estimatedCostStr by remember { mutableStateOf("") }
    
    // Assignees
    var selectedTechId by remember { mutableStateOf<Int?>(null) }
    var selectedPartId by remember { mutableStateOf<Int?>(null) }
    var selectedPartQtyStr by remember { mutableStateOf("1") }

    var expandedTechDropdown by remember { mutableStateOf(false) }
    var expandedPartDropdown by remember { mutableStateOf(false) }
    var expandedTypeDropdown by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // App bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp, start = 16.dp, end = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { viewModel.currentScreen = "ADMIN_DASHBOARD" }
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "Buat Nota Pekerjaan Baru",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Pelanggan Info
            item {
                Text("IDENTITAS PELANGGAN", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PrimaryBlue)
            }
            item {
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it },
                    label = { Text("Nama Lengkap Pelanggan") },
                    modifier = Modifier.fillMaxWidth().testTag("add_repair_customer_name"),
                    singleLine = true
                )
            }
            item {
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it },
                    label = { Text("No. WhatsApp (Aktif)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("add_repair_customer_phone"),
                    singleLine = true
                )
            }

            // Gawai Info
            item {
                Text("DETAIL GAWAI & MASALAH", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PrimaryBlue)
            }
            item {
                OutlinedTextField(
                    value = deviceModel,
                    onValueChange = { deviceModel = it },
                    label = { Text("Tipe / Model Perangkat (contoh: Redmi Note 10 Pro)") },
                    modifier = Modifier.fillMaxWidth().testTag("add_repair_device_model"),
                    singleLine = true
                )
            }
            item {
                val types = listOf("HP", "LAPTOP", "TV/SPEAKER", "AUDIO", "ELEKTRONIK LAIN")
                Box(modifier = Modifier.fillMaxWidth().clickable { expandedTypeDropdown = true }) {
                    OutlinedTextField(
                        value = deviceType,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Kategori Gawai") },
                        trailingIcon = { Icon(Icons.Filled.ArrowDropDown, "") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = false,
                        colors = OutlinedTextFieldDefaults.colors(
                            disabledTextColor = MaterialTheme.colorScheme.onSurface,
                            disabledBorderColor = MaterialTheme.colorScheme.outline,
                            disabledLabelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    )
                    DropdownMenu(expanded = expandedTypeDropdown, onDismissRequest = { expandedTypeDropdown = false }) {
                        types.forEach { t ->
                            DropdownMenuItem(
                                text = { Text(t) },
                                onClick = {
                                    deviceType = t
                                    expandedTypeDropdown = false
                                }
                            )
                        }
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = issueDescription,
                    onValueChange = { issueDescription = it },
                    label = { Text("Deskripsi Gejala / Kerusakan Gawai") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
            }

            // Keuangan & Teknisi
            item {
                Text("PENUGASAN TEKNISI & SUKU CADANG", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PrimaryBlue)
            }

            item {
                // Technician dropdown selector
                val techNameSelected = techs.find { it.id == selectedTechId }?.name ?: "Pilih Teknisi Ahli"
                Box(modifier = Modifier.fillMaxWidth().clickable { expandedTechDropdown = true }) {
                    OutlinedTextField(
                        value = techNameSelected,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Teknisi") },
                        trailingIcon = { Icon(Icons.Filled.ArrowDropDown, "") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = false,
                        colors = OutlinedTextFieldDefaults.colors(
                            disabledTextColor = MaterialTheme.colorScheme.onSurface,
                            disabledBorderColor = MaterialTheme.colorScheme.outline,
                            disabledLabelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    )
                    DropdownMenu(expanded = expandedTechDropdown, onDismissRequest = { expandedTechDropdown = false }) {
                        techs.forEach { t ->
                            DropdownMenuItem(
                                text = { Text("${t.name} (${t.specialty})") },
                                onClick = {
                                    selectedTechId = t.id
                                    expandedTechDropdown = false
                                }
                            )
                        }
                    }
                }
            }

            item {
                // Spare Part dropdown selector (Jika ada)
                val partNameSelected = parts.find { it.id == selectedPartId }?.name ?: "Tanpa Pemakaian Suku Cadang"
                Box(modifier = Modifier.fillMaxWidth().clickable { expandedPartDropdown = true }) {
                    OutlinedTextField(
                        value = partNameSelected,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Pemakaian Suku Cadang") },
                        trailingIcon = { Icon(Icons.Filled.ArrowDropDown, "") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = false,
                        colors = OutlinedTextFieldDefaults.colors(
                            disabledTextColor = MaterialTheme.colorScheme.onSurface,
                            disabledBorderColor = MaterialTheme.colorScheme.outline,
                            disabledLabelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    )
                    DropdownMenu(expanded = expandedPartDropdown, onDismissRequest = { expandedPartDropdown = false }) {
                        DropdownMenuItem(
                            text = { Text("Tanpa Pemakaian Suku Cadang") },
                            onClick = {
                                selectedPartId = null
                                expandedPartDropdown = false
                            }
                        )
                        parts.forEach { p ->
                            DropdownMenuItem(
                                text = { Text("${p.name} (Sisa: ${p.stock} pcs)") },
                                onClick = {
                                    selectedPartId = p.id
                                    expandedPartDropdown = false
                                }
                            )
                        }
                    }
                }
            }

            if (selectedPartId != null) {
                item {
                    OutlinedTextField(
                        value = selectedPartQtyStr,
                        onValueChange = { selectedPartQtyStr = it },
                        label = { Text("Jumlah Suku Cadang Terpakai (Unit)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = estimatedCostStr,
                    onValueChange = { estimatedCostStr = it },
                    label = { Text("Estimasi Total Biaya Jasa Servis (IDR)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("add_repair_cost"),
                    singleLine = true
                )
            }

            item {
                Button(
                    onClick = {
                        val estCost = estimatedCostStr.toDoubleOrNull() ?: 0.0
                        val qty = selectedPartQtyStr.toIntOrNull() ?: 1
                        
                        if (customerName.isNotEmpty() && customerPhone.isNotEmpty() && deviceModel.isNotEmpty()) {
                            viewModel.addRepairJob(
                                customerName = customerName,
                                customerPhone = customerPhone,
                                deviceModel = deviceModel,
                                deviceType = deviceType,
                                issueDescription = issueDescription,
                                estimatedCost = estCost,
                                technicianId = selectedTechId,
                                usedSparePartId = selectedPartId,
                                usedSparePartQty = if (selectedPartId != null) qty else 0
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("add_repair_submit_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentOrange)
                ) {
                    Text("Ciptakan Nota & Kabarkan CS Via WA", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }

            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
fun EditRepairScreen(viewModel: AppViewModel, parts: List<SparePart>, techs: List<Technician>) {
    // Standard backup or custom details
}

// --- MASTER COMPONENT: CUSTOM COMPOSABLE QR CALCULATOR GRAPH ---
@Composable
fun SimulatedQRCode(text: String, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val size = 21
        val blockSize = this.size.width / size

        val grid = Array(size) { BooleanArray(size) }

        // Local rect drawer
        fun fillRect(x: Int, y: Int, w: Int, h: Int, value: Boolean) {
            for (i in y until y + h) {
                for (j in x until x + w) {
                    if (i in 0 until size && j in 0 until size) {
                        grid[i][j] = value
                    }
                }
            }
        }

        // 1. Top-Left outer anchor (Position anchor 7x7)
        fillRect(0, 0, 7, 7, true)
        fillRect(1, 1, 5, 5, false)
        fillRect(2, 2, 3, 3, true)

        // 2. Top-Right outer anchor
        fillRect(14, 0, 7, 7, true)
        fillRect(15, 1, 5, 5, false)
        fillRect(16, 2, 3, 3, true)

        // 3. Bottom-Left outer anchor
        fillRect(0, 14, 7, 7, true)
        fillRect(1, 15, 5, 5, false)
        fillRect(2, 16, 3, 3, true)

        // Timing patterns alignment links
        for (i in 7 until 14) {
            grid[6][i] = (i % 2 == 0)
            grid[i][6] = (i % 2 == 0)
        }

        // Small center alignment anchor (5x5)
        fillRect(12, 12, 3, 3, true)
        fillRect(13, 13, 1, 1, false)

        // Deterministic hash fill
        val hash = text.hashCode().let { if (it < 0) -it else it }
        for (i in 0 until size) {
            for (j in 0 until size) {
                // Don't modify standard calibration fields
                val isTopLeft = i < 8 && j < 8
                val isTopRight = i < 8 && j >= 13
                val isBottomLeft = i >= 13 && j < 8
                val isTiming = i == 6 || j == 6
                
                if (!isTopLeft && !isTopRight && !isBottomLeft && !isTiming) {
                    val shift = (i * size + j) % 31
                    val value = ((hash ushr shift) xor (i * 17 + j * 13)) % 2 == 0
                    grid[i][j] = value
                }
            }
        }

        // Draw blocks
        for (i in 0 until size) {
            for (j in 0 until size) {
                if (grid[i][j]) {
                    drawRect(
                        color = Color.Black,
                        topLeft = Offset(j * blockSize, i * blockSize),
                        size = Size(blockSize, blockSize)
                    )
                }
            }
        }
    }
}

// Visual status capsules
@Composable
fun StatusPill(status: String) {
    val chipColor = when(status) {
        "MASUK" -> ColorStatusMasuk
        "PENGECEKAN" -> ColorStatusCek
        "DIKERJAKAN" -> ColorStatusKerja
        "SELESAI_BISA_DIAMBIL" -> ColorStatusSelesai
        "DIAMBIL" -> ColorStatusDiambil
        else -> Color.DarkGray
    }

    val statusText = when(status) {
        "MASUK" -> "ID Antrean"
        "PENGECEKAN" -> "Pengecekan"
        "DIKERJAKAN" -> "Diperbaiki"
        "SELESAI_BISA_DIAMBIL" -> "Bisa Diambil"
        "DIAMBIL" -> "Sudah Diambil"
        else -> status
    }

    Box(
        modifier = Modifier
            .background(chipColor.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
            .border(1.dp, chipColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = statusText,
            color = chipColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun LiveChatScreen(
    viewModel: AppViewModel,
    repairId: String,
    onClose: () -> Unit
) {
    val messages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    // Retrieve repair details for contextual banner
    val allJobs by viewModel.repairJobs.collectAsStateWithLifecycle()
    val job = allJobs.find { it.id == repairId }
    val deviceModel = job?.deviceModel ?: "Peranti Servis"
    val customerName = job?.customerName ?: "Pelanggan"

    val currentRole = viewModel.currentRole // "ADMIN" or "USER"
    val senderRole = if (currentRole == "ADMIN") "ADMIN" else "CUSTOMER"
    val senderName = if (currentRole == "ADMIN") "Admin Maulana Teknik" else customerName

    var inputText by remember { mutableStateOf("") }

    // Auto-scroll on new message
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
            .clickable(enabled = false) {}
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .testTag("live_chat_dialog_card"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Chat Header Banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(PrimaryBlue, AccentOrange)))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Forum,
                                contentDescription = "Chat Logo",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Live Chat: $repairId",
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "$deviceModel • $customerName",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("chat_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Tutup",
                            tint = Color.White
                        )
                    }
                }

                // Chat Messages List Area
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.3f))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages) { msg ->
                        val isMe = msg.senderRole == senderRole
                        val timeString = try {
                            val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
                            sdf.format(Date(msg.timestamp))
                        } catch (e: Exception) {
                            ""
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalAlignment = if (isMe) Alignment.End else Alignment.Start
                        ) {
                            // Sender metadata
                            if (!isMe) {
                                Text(
                                    text = msg.senderName,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                                )
                            }

                            // Message Bubble
                            Surface(
                                color = if (isMe) PrimaryBlue else MaterialTheme.colorScheme.surfaceVariant,
                                shape = if (isMe) {
                                    RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp)
                                } else {
                                    RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 16.dp)
                                },
                                shadowElevation = 1.dp
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(
                                        text = msg.message,
                                        color = if (isMe) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = timeString,
                                        color = if (isMe) Color.White.copy(alpha = 0.7f) else Color.Gray,
                                        fontSize = 9.sp,
                                        modifier = Modifier.align(Alignment.End)
                                    )
                                }
                            }
                        }
                    }
                }

                // Divider and Chat Input Panel
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("Ketik pesan terkait kerusakan...", fontSize = 13.sp) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_input_textfield"),
                        shape = RoundedCornerShape(24.dp),
                        maxLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryBlue,
                            unfocusedBorderColor = Color.LightGray
                        )
                    )

                    IconButton(
                        onClick = {
                            if (inputText.trim().isNotEmpty()) {
                                viewModel.sendChatMessage(repairId, senderRole, senderName, inputText.trim())
                                inputText = ""
                                scope.launch {
                                    if (messages.isNotEmpty()) {
                                        listState.animateScrollToItem(messages.size - 1)
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(PrimaryBlue)
                            .testTag("chat_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Send,
                            contentDescription = "Kirim",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
