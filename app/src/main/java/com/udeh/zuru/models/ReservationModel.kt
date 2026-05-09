package com.udeh.zuru.models

data class ReservationModel(
    val id: String = "",
    val hotelName: String = "",
    val hotelImageRes: Int = 0,       // local drawable – not stored in Firebase, used locally
    val pricePerNight: Int = 0,
    val nights: Int = 0,
    val guests: Int = 0,
    val subtotal: Int = 0,
    val taxes: Int = 0,
    val serviceFee: Int = 0,
    val totalPrice: Int = 0,          // ← the "final price" shown on the receipt
    val paymentMethod: String = "",
    val timestampMillis: Long = 0L
)
