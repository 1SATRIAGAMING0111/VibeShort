package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import com.example.ui.VibeViewModel
import com.example.ui.theme.DarkBg
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.PrimaryNeon
import com.example.ui.theme.SecondaryNeon
import com.example.ui.theme.White

// Central Navigation Routes definition
object Routes {
    const val AUTH = "auth"
    const val MAIN = "main"
    const val FEED = "feed"
    const val SEARCH = "search"
    const val UPLOAD = "upload"
    const val CHAT = "chat"
    const val PROFILE = "profile"
    const val ADMIN = "admin"
}

@Composable
fun MainScreen(
    viewModel: VibeViewModel = viewModel(),
    navController: NavHostController = rememberNavController()
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val startDestination = if (currentUser == null) Routes.AUTH else Routes.MAIN
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(key1 = Unit) {
        viewModel.snackbarErrorFlow.collect { message ->
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.fillMaxSize()
        ) {
            // Authentications route
            composable(Routes.AUTH) {
                AuthScreen(
                    viewModel = viewModel,
                    onAuthSuccess = {
                        navController.navigate(Routes.MAIN) {
                            popUpTo(Routes.AUTH) { inclusive = true }
                        }
                    }
                )
            }

            // Central Main tab hub routing
            composable(Routes.MAIN) {
                MainTabsHub(
                    viewModel = viewModel,
                    onAdminRequest = { navController.navigate(Routes.ADMIN) },
                    onLogoutRequest = {
                        viewModel.logout()
                        navController.navigate(Routes.AUTH) {
                            popUpTo(Routes.MAIN) { inclusive = true }
                        }
                    }
                )
            }

            // Admin moderation screen route
            composable(Routes.ADMIN) {
                AdminScreen(
                    viewModel = viewModel,
                    onBackClick = { navController.popBackStack() }
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        )
    }
}

@Composable
fun MainTabsHub(
    viewModel: VibeViewModel,
    onAdminRequest: () -> Unit,
    onLogoutRequest: () -> Unit
) {
    val currentUser by viewModel.currentUser.collectAsState()
    var selectedTab by remember { mutableStateOf(0) }
    var profileUserId by remember { mutableStateOf<String?>(null) }

    Scaffold(
        bottomBar = {
            // TikTok style Custom Bottom Bar Row
            Column {
                Divider(color = Color.DarkGray, thickness = 0.5.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (selectedTab == 0) Color.Black else DarkSurface)
                        .navigationBarsPadding()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Home Tab
                    BottomNavItem(
                        isSelected = selectedTab == 0,
                        iconSelected = Icons.Default.Home,
                        iconUnselected = Icons.Default.Home,
                        label = "Beranda",
                        isHome = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.testTag("nav_feed")
                    )

                    // Search Tab
                    BottomNavItem(
                        isSelected = selectedTab == 1,
                        iconSelected = Icons.Default.Search,
                        iconUnselected = Icons.Default.Search,
                        label = "Temukan",
                        isHome = selectedTab == 0,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.testTag("nav_search")
                    )

                    // Custom TikTok styled central Upload Button
                    Box(
                        modifier = Modifier
                            .offset(y = (-4).dp)
                            .clickable { selectedTab = 2 }
                            .testTag("nav_upload"),
                        contentAlignment = Alignment.Center
                    ) {
                        // Background offset plates simulating crimson/cyan margins
                        Row {
                            Box(
                                modifier = Modifier
                                    .size(width = 46.dp, height = 30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(SecondaryNeon)
                            )
                        }
                        Row(modifier = Modifier.offset(x = (-3).dp)) {
                            Box(
                                modifier = Modifier
                                    .size(width = 46.dp, height = 30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(PrimaryNeon)
                            )
                        }
                        // Center main white plate
                        Box(
                            modifier = Modifier
                                .size(width = 40.dp, height = 30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selectedTab == 0) Color.White else Color.Black),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Upload Short",
                                tint = if (selectedTab == 0) Color.Black else Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Chat Inbox Tab
                    BottomNavItem(
                        isSelected = selectedTab == 3,
                        iconSelected = Icons.Default.Message,
                        iconUnselected = Icons.Default.Message,
                        label = "Pesan",
                        isHome = selectedTab == 0,
                        onClick = { selectedTab = 3 },
                        modifier = Modifier.testTag("nav_chat")
                    )

                    // Profile Tab
                    BottomNavItem(
                        isSelected = selectedTab == 4,
                        iconSelected = Icons.Default.Person,
                        iconUnselected = Icons.Default.Person,
                        label = "Profil",
                        isHome = selectedTab == 0,
                        onClick = {
                            profileUserId = null // Reset to show logged-in user profile
                            selectedTab = 4
                        },
                        modifier = Modifier.testTag("nav_profile")
                    )
                }
            }
        },
        containerColor = DarkBg,
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        // Render active tabs panel view
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            when (selectedTab) {
                0 -> FeedScreen(
                    viewModel = viewModel,
                    onCreatorClick = { creatorId ->
                        profileUserId = creatorId
                        selectedTab = 4 // Navigate to profile view of the clicked creator
                    }
                )
                1 -> SearchScreen(
                    viewModel = viewModel,
                    onUserClick = { creatorId ->
                        profileUserId = creatorId
                        selectedTab = 4 // Navigate to profile view of the clicked user
                    }
                )
                2 -> UploadScreen(
                    viewModel = viewModel,
                    onUploadComplete = {
                        selectedTab = 0 // Navigate back to feed upon uploading successfully!
                    }
                )
                3 -> ChatScreen(viewModel = viewModel)
                4 -> currentUser?.let { user ->
                    ProfileScreen(
                        viewModel = viewModel,
                        userId = profileUserId ?: user.id,
                        onAdminClick = onAdminRequest,
                        onLogoutClick = onLogoutRequest,
                        onBackClick = {
                            profileUserId = null
                            selectedTab = 0 // Navigate back to feed screen
                        },
                        onNavigateToChat = {
                            selectedTab = 3 // Navigate to inbox chat view
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun BottomNavItem(
    isSelected: Boolean,
    iconSelected: androidx.compose.ui.graphics.vector.ImageVector,
    iconUnselected: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isHome: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val color = if (isHome) {
        if (isSelected) Color.White else Color.White.copy(alpha = 0.6f)
    } else {
        if (isSelected) Color.White else Color.Gray
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .clickable { onClick() }
            .padding(horizontal = 12.dp)
    ) {
        Icon(
            imageVector = if (isSelected) iconSelected else iconUnselected,
            contentDescription = label,
            tint = color,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            color = color,
            fontSize = 10.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}
