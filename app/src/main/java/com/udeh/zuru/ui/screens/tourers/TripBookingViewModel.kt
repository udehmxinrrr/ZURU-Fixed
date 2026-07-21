package com.udeh.zuru.ui.screens.tourpayment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.udeh.zuru.models.TripBookingModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

sealed class TripBookingsState {
    object Loading : TripBookingsState()
    data class Success(val bookings: List<TripBookingModel>) : TripBookingsState()
    data class Error(val message: String) : TripBookingsState()
}

sealed class TripSaveState {
    object Idle : TripSaveState()
    object Loading : TripSaveState()
    data class Success(val booking: TripBookingModel) : TripSaveState()
    data class Error(val message: String) : TripSaveState()
}

class TripBookingViewModel : ViewModel() {

    private val db = FirebaseDatabase.getInstance().getReference("tripBookings")

    private val _bookingsState = MutableStateFlow<TripBookingsState>(TripBookingsState.Loading)
    val bookingsState: StateFlow<TripBookingsState> = _bookingsState.asStateFlow()

    private var bookingsListener: ValueEventListener? = null

    fun fetchAllTripBookings() {
        bookingsListener?.let { db.removeEventListener(it) }
        _bookingsState.value = TripBookingsState.Loading
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val bookings = snapshot.children
                    .mapNotNull { it.getValue(TripBookingModel::class.java) }
                    .sortedByDescending { it.timestampMillis }
                _bookingsState.value = TripBookingsState.Success(bookings)
            }
            override fun onCancelled(error: DatabaseError) {
                _bookingsState.value = TripBookingsState.Error(error.message)
            }
        }
        db.addValueEventListener(listener)
        bookingsListener = listener
    }

    override fun onCleared() {
        super.onCleared()
        bookingsListener?.let { db.removeEventListener(it) }
    }

    private val _saveState = MutableStateFlow<TripSaveState>(TripSaveState.Idle)
    val saveState: StateFlow<TripSaveState> = _saveState.asStateFlow()

    fun saveTripBooking(
        tourCompanyName: String,
        specialty: String,
        pricePerPerson: Int,
        travelers: Int,
        tripDateMillis: Long,
        paymentMethod: String
    ) {
        _saveState.value = TripSaveState.Loading
        val totalPrice = pricePerPerson * travelers

        viewModelScope.launch {
            try {
                val newRef = db.push()
                val booking = TripBookingModel(
                    id = newRef.key ?: "",
                    tourCompanyName = tourCompanyName,
                    specialty = specialty,
                    pricePerPerson = pricePerPerson,
                    travelers = travelers,
                    totalPrice = totalPrice,
                    tripDateMillis = tripDateMillis,
                    paymentMethod = paymentMethod,
                    timestampMillis = System.currentTimeMillis()
                )
                newRef.setValue(booking).await()
                _saveState.value = TripSaveState.Success(booking)
            } catch (e: Exception) {
                _saveState.value = TripSaveState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun resetState() { _saveState.value = TripSaveState.Idle }
}