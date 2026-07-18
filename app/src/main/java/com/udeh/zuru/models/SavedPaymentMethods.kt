
package com.udeh.zuru.models

data class SavedPaymentMethod(
    val id: String = "",
    val type: String = "",          // "mpesa" or "card"
    val label: String = "",         // e.g. "M-Pesa · 07XX XXX 456" or "Visa •••• 4242"
    val mpesaNumber: String = "",
    val cardHolderName: String = "",
    val cardNumberLast4: String = "",
    val cardExpiry: String = "",
    val timestampMillis: Long = 0L
)