package com.udeh.zuru.ui.screens.tourpayment

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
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
import com.udeh.zuru.models.TripBookingModel
import com.udeh.zuru.navigation.ROUT_BOOKEDTRIPS
import com.udeh.zuru.ui.screens.home.ZuruDrawerContent
import com.udeh.zuru.ui.theme.zurublue
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookedTripsScreen(
    navController: NavController,
    viewModel: TripBookingViewModel = viewModel()
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val bookingsState by viewModel.bookingsState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.fetchAllTripBookings()
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ZuruDrawerContent(
                navController = navController,
                drawerState = drawerState,
                currentRoute = ROUT_BOOKEDTRIPS
            )
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Booked Trips", color = zurublue, fontSize = 26.sp, fontWeight = FontWeight.Bold) },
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
                is TripBookingsState.Loading -> {
                    Box(Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = zurublue)
                    }
                }
                is TripBookingsState.Error -> {
                    Box(Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                        Text(state.message, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f), fontSize = 14.sp)
                    }
                }
                is TripBookingsState.Success -> {
                    if (state.bookings.isEmpty()) {
                        Box(Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = zurublue.copy(alpha = 0.4f), modifier = Modifier.size(48.dp))
                                Spacer(Modifier.height(12.dp))
                                Text("No trips booked yet", fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.padding(paddingValues).fillMaxSize(),
                            contentPadding = PaddingValues(vertical = 12.dp, horizontal = 16.dp)
                        ) {
                            items(state.bookings, key = { it.id }) { booking ->
                                TripBookingCard(booking = booking)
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
private fun TripBookingCard(booking: TripBookingModel) {
    val isDark = isSystemInDarkTheme()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (isDark) Color(0xFF1A1A1A) else Color(0xFFF5F7FF))
            .border(1.dp, zurublue.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(booking.tourCompanyName, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(2.dp))
                Text(
                    "${booking.specialty} · ${booking.travelers} traveler${if (booking.travelers != 1) "s" else ""}",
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
                "Trip date: ${booking.tripDateMillis.toReadableDate()}",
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

