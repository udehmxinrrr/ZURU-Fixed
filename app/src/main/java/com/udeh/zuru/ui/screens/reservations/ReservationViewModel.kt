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
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener

// ── New: state for the full bookings list ──────────────────────────────────
sealed class BookingsState {
    object Loading : BookingsState()
    data class Success(val bookings: List<ReservationModel>) : BookingsState()
    data class Error(val message: String) : BookingsState()
}

sealed class SaveState {
    object Idle : SaveState()
    object Loading : SaveState()
    data class Success(val reservation: ReservationModel) : SaveState()
    data class Error(val message: String) : SaveState()
}

class ReservationViewModel : ViewModel() {

    private val _bookingsState = MutableStateFlow<BookingsState>(BookingsState.Loading)
    val bookingsState: StateFlow<BookingsState> = _bookingsState.asStateFlow()

    private var bookingsListener: ValueEventListener? = null

    // ── New: real-time listener for ALL hotel bookings ──────────────────────
    fun fetchAllReservations() {
        // Avoid stacking duplicate listeners if this is called more than once
        bookingsListener?.let { db.removeEventListener(it) }

        _bookingsState.value = BookingsState.Loading
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val bookings = snapshot.children
                    .mapNotNull { it.getValue(ReservationModel::class.java) }
                    .sortedByDescending { it.timestampMillis }
                _bookingsState.value = BookingsState.Success(bookings)
            }

            override fun onCancelled(error: DatabaseError) {
                _bookingsState.value = BookingsState.Error(error.message)
            }
        }
        db.addValueEventListener(listener)
        bookingsListener = listener
    }

    override fun onCleared() {
        super.onCleared()
        bookingsListener?.let { db.removeEventListener(it) }
    }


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