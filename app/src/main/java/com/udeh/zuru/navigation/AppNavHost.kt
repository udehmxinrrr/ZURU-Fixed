package com.udeh.zuru.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.udeh.zuru.ui.screens.HelpSupport.HelpSupportScreen
import com.udeh.zuru.ui.screens.addpaymentmethod.AddPaymentMethodScreen
import com.udeh.zuru.ui.screens.ai.DestinationFactsScreen
import com.udeh.zuru.ui.screens.auth.ForgotPasswordScreen
import com.udeh.zuru.ui.screens.auth.LoginScreen
import com.udeh.zuru.ui.screens.auth.RegisterScreen
import com.udeh.zuru.ui.screens.discover.DiscoverScreen
import com.udeh.zuru.ui.screens.editprofile.EditProfileScreen
import com.udeh.zuru.ui.screens.home.HomeScreen
import com.udeh.zuru.ui.screens.hotels.HotelsScreen
import com.udeh.zuru.ui.screens.hotels.hotelList
import com.udeh.zuru.ui.screens.maps.MapsScreen
import com.udeh.zuru.ui.screens.payment.PaymentScreen
import com.udeh.zuru.ui.screens.privacyandsecurity.PrivacySecurityScreen
import com.udeh.zuru.ui.screens.profile.ProfileScreen
import com.udeh.zuru.ui.screens.reservations.BookingsScreen
import com.udeh.zuru.ui.screens.reservations.ReceiptScreen
import com.udeh.zuru.ui.screens.reservations.ReservationsScreen
import com.udeh.zuru.ui.screens.splashscreen.SplashScreen
import com.udeh.zuru.ui.screens.tourers.TourersScreen
import com.udeh.zuru.ui.screens.tourpayment.BookedTripsScreen
import com.udeh.zuru.ui.screens.tourpayment.TourPaymentScreen
import com.udeh.zuru.ui.screens.tourwithzuru.TourWithZuruScreen


@Composable
fun AppNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: String = ROUT_SPLASH,
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable(ROUT_SPLASH) { SplashScreen(navController) }
        composable(ROUT_LOGIN) { LoginScreen(navController) }
        composable(ROUT_REGISTER) { RegisterScreen(navController) }
        composable(ROUT_FORGOTPASSWORD) { ForgotPasswordScreen(navController) }
        composable(ROUT_HOME) { HomeScreen(navController) }
        composable(ROUT_PROFILE) { ProfileScreen(navController) }
        composable(ROUT_HOTELS) { HotelsScreen(navController) }
        composable(ROUT_DISCOVER) { DiscoverScreen(navController) }
        composable(ROUT_MAPS) { MapsScreen(navController) }
        composable(ROUT_TOURWITHZURU) { TourWithZuruScreen(navController) }
        composable(ROUT_TOURERS) { TourersScreen(navController) }

        // ── Payment — plain fallback + the real hotel/nights/guests-aware route ──
        composable(ROUT_PAYMENT) {
            PaymentScreen(navController = navController)
        }
        composable(
            "$ROUT_PAYMENT/{hotelIndex}/{nights}/{guests}",
            arguments = listOf(
                navArgument("hotelIndex") { type = NavType.IntType },
                navArgument("nights") { type = NavType.IntType },
                navArgument("guests") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val index = backStackEntry.arguments?.getInt("hotelIndex") ?: 0
            val nights = backStackEntry.arguments?.getInt("nights") ?: 1
            val guests = backStackEntry.arguments?.getInt("guests") ?: 1
            PaymentScreen(
                navController = navController,
                hotel = hotelList.getOrElse(index) { hotelList[0] },
                nights = nights,
                guests = guests
            )
        }

        // ── Reservations ──────────────────────────────────────────────────────
        composable(ROUT_RESERVATIONS) {
            ReservationsScreen(navController = navController, hotel = hotelList[0])
        }
        composable("$ROUT_RESERVATIONS/{hotelIndex}") { backStackEntry ->
            val index = backStackEntry.arguments?.getString("hotelIndex")?.toIntOrNull() ?: 0
            ReservationsScreen(navController = navController, hotel = hotelList.getOrElse(index) { hotelList[0] })
        }

        // ── Bookings (list) + Receipt (single) ───────────────────────────────
        composable(ROUT_BOOKINGS) {
            BookingsScreen(navController = navController)
        }
        composable(ROUT_RECEIPTS) {
            ReceiptScreen(navController = navController, reservationId = "")
        }
        composable("$ROUT_RECEIPTS/{reservationId}") { backStackEntry ->
            val reservationId = backStackEntry.arguments?.getString("reservationId") ?: ""
            ReceiptScreen(navController = navController, reservationId = reservationId)
        }
        composable(
            "$ROUT_TOURSPAYMENT/{companyIndex}",
            arguments = listOf(navArgument("companyIndex") { type = NavType.IntType })
        ) { backStackEntry ->
            val companyIndex = backStackEntry.arguments?.getInt("companyIndex") ?: 0
            TourPaymentScreen(navController, companyIndex)
        }
        composable(ROUT_BOOKEDTRIPS) {
            BookedTripsScreen(navController)
        }

        // ── Destinations ──────────────────────────────────────────────────────
        composable(ROUT_DESTINATIONS) {
            DiscoverScreen(navController)
        }
        composable("$ROUT_DESTINATION_FACTS/{destinationName}") { backStackEntry ->
            val name = backStackEntry.arguments?.getString("destinationName") ?: ""
            DestinationFactsScreen(navController = navController, destinationName = name)
        }

        composable(ROUT_EDIT_PROFILE) {
            EditProfileScreen(navController = navController)
        }
        composable(ROUT_ADD_PAYMENT_METHOD) {
            AddPaymentMethodScreen(navController = navController)
        }
        composable(ROUT_HELP_SUPPORT) {
            HelpSupportScreen(navController = navController)
        }
        composable(ROUT_PRIVACY_SECURITY) {
            PrivacySecurityScreen(navController = navController)
        }
    }
}