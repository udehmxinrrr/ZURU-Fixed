package com.udeh.zuru.ui.screens.reservations

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.udeh.zuru.models.ReservationModel
import com.udeh.zuru.navigation.ROUT_BOOKINGS
import com.udeh.zuru.navigation.ROUT_RECEIPTS
import com.udeh.zuru.ui.screens.home.ZuruDrawerContent
import com.udeh.zuru.ui.theme.zurublue
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

private fun Int.formatKes() = "KES ${"%,d".format(this)}"
private fun Long.toReadableDate(): String =
    SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(this))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingsScreen(
    navController: NavController,
    viewModel: ReservationViewModel = viewModel(),
    onBookingClick: (String) -> Unit = { id -> navController.navigate("$ROUT_RECEIPTS/$id") }
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val bookingsState by viewModel.bookingsState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.fetchAllReservations()
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ZuruDrawerContent(
                navController = navController,
                drawerState = drawerState,
                currentRoute = ROUT_BOOKINGS
            )
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text("Bookings", color = zurublue, fontSize = 26.sp, fontWeight = FontWeight.Bold)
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
            when (val state = bookingsState) {
                is BookingsState.Loading -> {
                    Box(Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = zurublue)
                    }
                }
                is BookingsState.Error -> {
                    Box(Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                        Text(
                            state.message,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            fontSize = 14.sp
                        )
                    }
                }
                is BookingsState.Success -> {
                    if (state.bookings.isEmpty()) {
                        Box(Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = zurublue.copy(alpha = 0.4f),
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    "No bookings yet",
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.padding(paddingValues).fillMaxSize(),
                            contentPadding = PaddingValues(vertical = 12.dp, horizontal = 16.dp)
                        ) {
                            items(state.bookings, key = { it.id }) { booking ->
                                BookingCard(booking = booking, onClick = { onBookingClick(booking.id) })
                            }
                            item { Spacer(Modifier.height(16.dp)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookingCard(booking: ReservationModel, onClick: () -> Unit) {
    val isDark = isSystemInDarkTheme()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (isDark) Color(0xFF1A1A1A) else Color(0xFFF5F7FF))
            .border(1.dp, zurublue.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(booking.hotelName, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(2.dp))
                Text(
                    "${booking.nights} night${if (booking.nights != 1) "s" else ""} · " +
                            "${booking.guests} guest${if (booking.guests != 1) "s" else ""}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
            Text(
                booking.totalPrice.formatKes(),
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = zurublue
            )
        }
        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = zurublue.copy(alpha = 0.15f))
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                booking.timestampMillis.toReadableDate(),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
            Text(
                booking.paymentMethod.replaceFirstChar { it.uppercase() },
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = zurublue
            )
        }
    }
}