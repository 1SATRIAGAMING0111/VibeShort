package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.ReportEntity
import com.example.data.UserEntity
import com.example.ui.VibeViewModel
import com.example.ui.theme.DarkBg
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.PrimaryNeon
import com.example.ui.theme.SecondaryNeon
import com.example.ui.theme.White

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    viewModel: VibeViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reports by viewModel.reports.collectAsState()
    val allUsers by viewModel.allUsers.collectAsState()
    val allVideos by viewModel.videosFeed.collectAsState()

    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Laporan Konten", "Kelola Pengguna", "Dashboard Statistik")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBg)
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = White)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Moderasi Admin Panel 🛡️",
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                color = White
            )
        }

        // Segmented Tab Row
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = DarkBg,
            contentColor = White,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = PrimaryNeon
                )
            }
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = title,
                            fontSize = 13.sp,
                            fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedTab == index) White else Color.Gray
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    // Reported Content List with actions
                    val activeReports = reports.filter { it.status == "PENDING" }
                    if (activeReports.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Semua bersih! Tidak ada laporan pending.", color = Color.Gray, fontSize = 14.sp)
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(activeReports) { report ->
                                ReportItemRow(
                                    report = report,
                                    onApprove = { viewModel.resolveReport(report.id, "RESOLVED") },
                                    onDeleteContent = { viewModel.deleteReportedContent(report.id, report.contentId) }
                                )
                            }
                        }
                    }
                }
                1 -> {
                    // Manage Users list
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(allUsers) { user ->
                            UserAdminRow(user = user)
                        }
                    }
                }
                2 -> {
                    // Dashboard stats cards
                    Column(
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Text("Ringkasan Platform VibeShort", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = White)

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatsCard(title = "Total Kreator", count = allUsers.size.toString(), icon = Icons.Default.People, color = SecondaryNeon, modifier = Modifier.weight(1f))
                            StatsCard(title = "Total Video", count = allVideos.size.toString(), icon = Icons.Default.VideoLibrary, color = PrimaryNeon, modifier = Modifier.weight(1f))
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatsCard(title = "Laporan Tertunda", count = reports.filter { it.status == "PENDING" }.size.toString(), icon = Icons.Default.Report, color = Color.Yellow, modifier = Modifier.weight(1f))
                            StatsCard(title = "Sesi Aktif", count = allUsers.filter { it.isOnline }.size.toString(), icon = Icons.Default.Sensors, color = Color.Green, modifier = Modifier.weight(1f))
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Moderation tip
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(DarkSurface)
                                .padding(16.dp)
                        ) {
                            Column {
                                Text("Panduan Keamanan & Moderasi", fontWeight = FontWeight.Bold, color = White, fontSize = 14.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Setiap laporan pengguna wajib divalidasi manual. Menghapus konten pelanggaran di panel ini akan langsung menghapusnya secara permanen dari basis data lokal Firestore dan Cloud Storage.", color = Color.Gray, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReportItemRow(
    report: ReportEntity,
    onApprove: () -> Unit,
    onDeleteContent: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Laporan ID: ${report.id.take(8)}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = PrimaryNeon
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Yellow.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(text = "PENDING", color = Color.Yellow, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Tipe: ${report.contentType} | Konten: \"${report.contentTitleOrUsername}\"",
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = White
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Alasan: ${report.reason}",
                color = Color.Gray,
                fontSize = 12.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onApprove) {
                    Text("Abaikan", color = Color.Gray, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onDeleteContent,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryNeon),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Hapus Konten", color = White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun UserAdminRow(user: UserEntity) {
    var isSuspended by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(DarkSurface)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = user.avatarUrl,
            contentDescription = user.displayName,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape),
            contentScale = ContentScale.Crop
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = user.displayName,
                fontWeight = FontWeight.Bold,
                color = White,
                fontSize = 14.sp
            )
            Text(
                text = "@${user.username}",
                color = Color.Gray,
                fontSize = 12.sp
            )
        }

        Button(
            onClick = { isSuspended = !isSuspended },
            colors = ButtonDefaults.buttonColors(containerColor = if (isSuspended) Color.Red else Color.DarkGray),
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
            modifier = Modifier.height(30.dp)
        ) {
            Text(
                text = if (isSuspended) "Banned" else "Ban User",
                color = White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun StatsCard(
    title: String,
    count: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(imageVector = icon, contentDescription = title, tint = color, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = count, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = White)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = title, color = Color.Gray, fontSize = 11.sp)
        }
    }
}
