package com.udeh.zuru.ui.screens.reservations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.database.FirebaseDatabase
import com.udeh.zuru.models.ReservationModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

sealed class SaveState {
    object Idle : SaveState()
    object Loading : SaveState()
    data class Success(val reservation: ReservationModel) : SaveState()
    data class Error(val message: String) : SaveState()
}

class ReservationViewModel : ViewModel() {

    private val db = FirebaseDatabase.getInstance().getReference("reservations")

    private val _saveState = MutableStateFlow<SaveState>(SaveState.Idle)
    val saveState: StateFlow<SaveState> = _saveState.asStateFlow()

    // ── New: fetch a single reservation by ID from Firebase ───────────────────
    fun fetchReservation(id: String) {
        if (_saveState.value is SaveState.Success) return // already loaded, skip
        _saveState.value = SaveState.Loading
        viewModelScope.launch {
            try {
                val snapshot = db.child(id).get().await()
                val reservation = snapshot.getValue(ReservationModel::class.java)
                if (reservation != null) {
                    _saveState.value = SaveState.Success(reservation)
                } else {
                    _saveState.value = SaveState.Error("Reservation not found")
                }
            } catch (e: Exception) {
                _saveState.value = SaveState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun saveReservation(
        hotelName: String,
        hotelImageRes: Int,
        pricePerNight: Int,
        nights: Int,
        guests: Int,
        paymentMethod: String
    ) {
        _saveState.value = SaveState.Loading

        val subtotal   = pricePerNight * nights * guests
        val taxes      = (subtotal * 0.16).toInt()
        val serviceFee = 2500 * guests
        val totalPrice = subtotal + taxes + serviceFee

        viewModelScope.launch {
            try {
                val newRef = db.push()
                val reservation = ReservationModel(
                    id              = newRef.key ?: "",
                    hotelName       = hotelName,
                    hotelImageRes   = hotelImageRes,
                    pricePerNight   = pricePerNight,
                    nights          = nights,
                    guests          = guests,
                    subtotal        = subtotal,
                    taxes           = taxes,
                    serviceFee      = serviceFee,
                    totalPrice      = totalPrice,
                    paymentMethod   = paymentMethod,
                    timestampMillis = System.currentTimeMillis()
                )
                newRef.setValue(reservation).await()
                _saveState.value = SaveState.Success(reservation)
            } catch (e: Exception) {
                _saveState.value = SaveState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun resetState() { _saveState.value = SaveState.Idle }
}