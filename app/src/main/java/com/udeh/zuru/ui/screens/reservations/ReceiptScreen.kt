package com.udeh.zuru.ui.screens.reservations

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.udeh.zuru.navigation.ROUT_HOME
import com.udeh.zuru.navigation.ROUT_RECEIPTS
import com.udeh.zuru.ui.screens.home.ZuruDrawerContent
import com.udeh.zuru.ui.theme.zurublue
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

private fun Int.formatKes() = "KES ${"%,d".format(this)}"
private fun Long.toReadableDate(): String =
    SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(this))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptScreen(
    navController: NavController,
    reservationId: String,
    viewModel: ReservationViewModel = viewModel()
) {
    val isDark = isSystemInDarkTheme()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val saveState by viewModel.saveState.collectAsState()

    // Only fetch from Firebase if we don't already have the reservation in state.
    LaunchedEffect(reservationId) {
        val current = saveState
        val alreadyLoaded = current is SaveState.Success &&
                current.reservation.id == reservationId
        if (!alreadyLoaded && reservationId.isNotBlank()) {
            viewModel.fetchReservation(reservationId)
        }
    }

    val reservation = (saveState as? SaveState.Success)?.reservation

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ZuruDrawerContent(
                navController = navController,
                drawerState = drawerState,
                currentRoute = ROUT_RECEIPTS
            )
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            "Receipt",
                            color = zurublue,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = zurublue
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Menu", tint = zurublue)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors()
                )
            }
        ) { paddingValues ->

            when {
                // ── No reservation ID given at all (e.g. plain "receipts" route) ──
                reservationId.isBlank() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "No booking selected",
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                fontSize = 14.sp
                            )
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = { navController.navigate(ROUT_HOME) },
                                colors = ButtonDefaults.buttonColors(containerColor = zurublue),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Back to Home", color = Color.White)
                            }
                        }
                    }
                }

                // ── Loading ───────────────────────────────────────────────────
                saveState is SaveState.Loading || saveState is SaveState.Idle -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = zurublue)
                    }
                }

                // ── Error ─────────────────────────────────────────────────────
                saveState is SaveState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = (saveState as SaveState.Error).message,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                fontSize = 14.sp
                            )
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = { navController.navigate(ROUT_HOME) },
                                colors = ButtonDefaults.buttonColors(containerColor = zurublue),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Back to Home", color = Color.White)
                            }
                        }
                    }
                }

                // ── Success ───────────────────────────────────────────────────
                reservation != null -> {
                    LazyColumn(
                        modifier = Modifier
                            .padding(paddingValues)
                            .fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 32.dp)
                    ) {

                        // ── Confirmed header ──────────────────────────────────
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 28.dp, bottom = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = zurublue,
                                    modifier = Modifier.size(56.dp)
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    "Reservation Confirmed!",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = zurublue
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = reservation.timestampMillis.toReadableDate(),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                            }
                        }

                        // ── Booking details card ──────────────────────────────
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (isDark) Color(0xFF1A1A1A) else Color(0xFFF5F7FF))
                                    .border(1.dp, zurublue.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
                                    .padding(20.dp)
                            ) {
                                ReceiptRow("Hotel", reservation.hotelName)
                                ReceiptRow(
                                    "Guests",
                                    "${reservation.guests} adult${if (reservation.guests != 1) "s" else ""}"
                                )
                                ReceiptRow("Nights", "${reservation.nights} nights")
                                ReceiptRow(
                                    "Rate per person",
                                    reservation.pricePerNight.formatKes() + " / night"
                                )
                                ReceiptRow(
                                    "Payment",
                                    reservation.paymentMethod.replaceFirstChar { it.uppercase() }
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    color = zurublue.copy(alpha = 0.2f)
                                )
                                ReceiptRow("Stay subtotal", reservation.subtotal.formatKes())
                                ReceiptRow("VAT (16%)", reservation.taxes.formatKes())
                                ReceiptRow("Service fee", reservation.serviceFee.formatKes())
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    color = zurublue.copy(alpha = 0.2f)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Total Paid",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        reservation.totalPrice.formatKes(),
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = zurublue
                                    )
                                }
                            }
                        }

                        // ── Booking reference ─────────────────────────────────
                        item {
                            Spacer(Modifier.height(16.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(zurublue.copy(alpha = 0.08f))
                                    .padding(14.dp)
                            ) {
                                Text(
                                    "Booking Reference",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    reservation.id,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        // ── Back to Home button ───────────────────────────────
                        item {
                            Spacer(Modifier.height(28.dp))
                            Button(
                                onClick = { navController.navigate(ROUT_HOME) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .height(54.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = zurublue)
                            ) {
                                Text(
                                    "Back to Home",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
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
private fun ReceiptRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}
