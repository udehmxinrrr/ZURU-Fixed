package com.udeh.zuru.models

data class TripBookingModel(
    val id: String = "",
    val tourCompanyName: String = "",
    val specialty: String = "",
    val pricePerPerson: Int = 0,
    val travelers: Int = 0,
    val totalPrice: Int = 0,       // ← the price shown on Booked Trips
    val tripDateMillis: Long = 0L, // ← the date of the trip itself
    val paymentMethod: String = "",
    val timestampMillis: Long = 0L // ← when the booking was made
)

