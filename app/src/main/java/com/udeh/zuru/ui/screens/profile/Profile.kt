package com.udeh.zuru.ui.screens.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.google.firebase.auth.FirebaseAuth
import com.udeh.zuru.navigation.*
import com.udeh.zuru.ui.screens.home.ZuruDrawerContent
import com.udeh.zuru.ui.theme.zurublue
import com.udeh.zuru.ui.viewmodel.UserViewModel
import kotlinx.coroutines.launch

// ── Section header ─────────────────────────────────────────────────────────────

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = Color.Gray,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 8.dp)
    )
}

// ── Reusable profile menu row ──────────────────────────────────────────────────

@Composable
fun ProfileMenuRow(
    icon: ImageVector,
    label: String,
    subtitle: String? = null,
    tint: Color = zurublue,
    trailingContent: @Composable (() -> Unit)? = null,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 15.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon, contentDescription = label,
                    tint = tint, modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                if (subtitle != null)
                    Text(text = subtitle, fontSize = 12.sp, color = Color.Gray)
            }
            if (trailingContent != null) {
                trailingContent()
            } else {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight, null, // ← fixed deprecated
                    tint = Color.LightGray, modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// ── Stat chip ──────────────────────────────────────────────────────────────────

@Composable
fun StatChip(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        Text(text = label, fontSize = 11.sp, color = Color.White.copy(alpha = 0.75f))
    }
}

// ── Profile Screen ─────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    navController: NavController,
    userViewModel: UserViewModel = viewModel()
) {
    val user by userViewModel.user.collectAsState()
    val isUploadingPhoto by userViewModel.isUploadingPhoto.collectAsState()
    val uriHandler = LocalUriHandler.current

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    var showPhotoOptions by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var notificationsEnabled by remember { mutableStateOf(true) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { userViewModel.uploadProfilePhoto(it) }
    }

    // ── Photo options bottom sheet ─────────────────────────────────────────────
    if (showPhotoOptions) {
        ModalBottomSheet(onDismissRequest = { showPhotoOptions = false }) {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    "Profile Photo",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                ListItem(
                    headlineContent = { Text("Choose from Gallery") },
                    leadingContent = { Icon(Icons.Default.Photo, null, tint = zurublue) },
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            showPhotoOptions = false
                            photoPickerLauncher.launch("image/*")
                        }
                )
                if (user.photoUrl.isNotBlank()) {
                    ListItem(
                        headlineContent = { Text("Remove Photo", color = Color.Red) },
                        leadingContent = { Icon(Icons.Default.Delete, null, tint = Color.Red) },
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                showPhotoOptions = false
                                userViewModel.removeProfilePhoto()
                            }
                    )
                }
                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }

    // ── Logout confirmation dialog ─────────────────────────────────────────────
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Log Out", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to log out of Zuru?") },
            confirmButton = {
                TextButton(onClick = {
                    FirebaseAuth.getInstance().signOut()
                    showLogoutDialog = false
                    navController.navigate(ROUT_LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                }) { Text("Log Out", color = Color.Red, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text("Cancel") }
            }
        )
    }

    // ── Main layout ───────────────────────────────────────────────────────────
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ZuruDrawerContent(
                navController = navController,
                drawerState = drawerState,
                currentRoute = ROUT_PROFILE
            )
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            "My Profile", color = zurublue, fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 10.dp)
                        )
                    },
                    actions = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(
                                Icons.Default.MoreVert, "Menu", tint = zurublue,
                                modifier = Modifier.padding(end = 10.dp)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors()
                )
            }
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier
                    .padding(paddingValues)
                    .fillMaxSize(),
                contentPadding = PaddingValues(bottom = 40.dp)
            ) {

                // ── Banner + overlapping avatar ────────────────────────────────
                item {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(zurublue, zurublue.copy(alpha = 0.55f))
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .offset(y = 50.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(100.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .border(3.dp, zurublue, CircleShape)
                                    .clickable { showPhotoOptions = true },
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    isUploadingPhoto -> CircularProgressIndicator(
                                        color = zurublue, modifier = Modifier.size(36.dp),
                                        strokeWidth = 3.dp
                                    )
                                    user.photoUrl.isNotBlank() -> AsyncImage(
                                        model = user.photoUrl,
                                        contentDescription = "Profile Photo",
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                    else -> Icon(
                                        Icons.Default.Person, "Avatar",
                                        tint = zurublue, modifier = Modifier.size(60.dp)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(zurublue)
                                    .border(2.dp, Color.White, CircleShape)
                                    .align(Alignment.BottomEnd)
                                    .clickable { showPhotoOptions = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.CameraAlt, null,
                                    tint = Color.White, modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(62.dp))
                }

                // ── Name / email / location ────────────────────────────────────
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = user.username.ifBlank { "Traveller" },
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (user.email.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(text = user.email, fontSize = 13.sp, color = Color.Gray)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.LocationOn, null,
                                tint = zurublue, modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("Nairobi, Kenya", fontSize = 13.sp, color = zurublue)
                        }
                    }
                }

                // ── Stats card ────────────────────────────────────────────────
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 18.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = zurublue),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatChip("12", "Trips")
                            Box(Modifier.width(1.dp).height(36.dp).background(Color.White.copy(alpha = 0.3f)))
                            StatChip("5", "Reviews")
                            Box(Modifier.width(1.dp).height(36.dp).background(Color.White.copy(alpha = 0.3f)))
                            StatChip("8", "Saved")
                        }
                    }
                }

                // ── Account section ───────────────────────────────────────────
                item { SectionHeader("Account") }
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProfileMenuRow(
                            icon = Icons.Default.Edit,
                            label = "Edit Profile",
                            subtitle = "Update your personal info",
                            onClick = { navController.navigate(ROUT_EDIT_PROFILE) }
                        )
                        ProfileMenuRow(
                            icon = Icons.Default.CardTravel,
                            label = "My Bookings",
                            subtitle = "View your upcoming trips",
                            onClick = { navController.navigate(ROUT_BOOKINGS) }
                        )
                        ProfileMenuRow(
                            icon = Icons.Default.Notifications,
                            label = "Notifications",
                            trailingContent = {
                                Switch(
                                    checked = notificationsEnabled,
                                    onCheckedChange = { notificationsEnabled = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = zurublue
                                    )
                                )
                            },
                            onClick = { notificationsEnabled = !notificationsEnabled }
                        )
                        ProfileMenuRow(
                            icon = Icons.Default.Payment,
                            label = "Add Payment Method",
                            subtitle = "Save M-Pesa or a card for faster checkout",
                            onClick = { navController.navigate(ROUT_ADD_PAYMENT_METHOD) }
                        )
                    }
                }

                // ── Support section ───────────────────────────────────────────
                item { SectionHeader("Support") }
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProfileMenuRow(
                            icon = Icons.AutoMirrored.Filled.Help,
                            label = "Help & Support",
                            onClick = { navController.navigate(ROUT_HELP_SUPPORT) }
                        )
                        ProfileMenuRow(
                            icon = Icons.Default.Lock,
                            label = "Privacy & Security",
                            onClick = { navController.navigate(ROUT_PRIVACY_SECURITY) }
                        )
                        ProfileMenuRow(
                            icon = Icons.Default.Info,
                            label = "About Zuru",
                            onClick = { uriHandler.openUri(ZURU_WEBSITE_URL) }
                        )
                    }
                }

                // ── Log out ───────────────────────────────────────────────────
                item {
                    Column(
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp)
                    ) {
                        ProfileMenuRow(
                            icon = Icons.AutoMirrored.Filled.ExitToApp,
                            label = "Log Out",
                            tint = Color.Red,
                            onClick = { showLogoutDialog = true }
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)

@Composable
fun ProfileScreenPreview() {
    ProfileScreen(rememberNavController())
}