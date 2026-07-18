package com.udeh.zuru.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.udeh.zuru.models.SavedPaymentMethod
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

sealed class SavePaymentMethodState {
    object Idle : SavePaymentMethodState()
    object Loading : SavePaymentMethodState()
    object Success : SavePaymentMethodState()
    data class Error(val message: String) : SavePaymentMethodState()
}

sealed class PaymentMethodsListState {
    object Loading : PaymentMethodsListState()
    data class Success(val methods: List<SavedPaymentMethod>) : PaymentMethodsListState()
    data class Error(val message: String) : PaymentMethodsListState()
}

class PaymentMethodsViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()

    private fun userRef() =
        FirebaseDatabase.getInstance().getReference("PaymentMethods/${auth.currentUser?.uid ?: "unknown"}")

    private val _saveState = MutableStateFlow<SavePaymentMethodState>(SavePaymentMethodState.Idle)
    val saveState: StateFlow<SavePaymentMethodState> = _saveState.asStateFlow()

    private val _listState = MutableStateFlow<PaymentMethodsListState>(PaymentMethodsListState.Loading)
    val listState: StateFlow<PaymentMethodsListState> = _listState.asStateFlow()

    private var listener: ValueEventListener? = null

    fun fetchPaymentMethods() {
        val ref = userRef()
        listener?.let { ref.removeEventListener(it) }
        _listState.value = PaymentMethodsListState.Loading
        val newListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val methods = snapshot.children
                    .mapNotNull { it.getValue(SavedPaymentMethod::class.java) }
                    .sortedByDescending { it.timestampMillis }
                _listState.value = PaymentMethodsListState.Success(methods)
            }
            override fun onCancelled(error: DatabaseError) {
                _listState.value = PaymentMethodsListState.Error(error.message)
            }
        }
        ref.addValueEventListener(newListener)
        listener = newListener
    }

    fun saveMpesaMethod(mpesaNumber: String) {
        if (mpesaNumber.isBlank()) {
            _saveState.value = SavePaymentMethodState.Error("Enter an M-Pesa number")
            return
        }
        save(
            SavedPaymentMethod(
                type = "mpesa",
                label = "M-Pesa · $mpesaNumber",
                mpesaNumber = mpesaNumber,
                timestampMillis = System.currentTimeMillis()
            )
        )
    }

    fun saveCardMethod(cardHolderName: String, cardNumber: String, expiry: String) {
        val last4 = cardNumber.filter { it.isDigit() }.takeLast(4)
        if (cardHolderName.isBlank() || last4.length < 4 || expiry.isBlank()) {
            _saveState.value = SavePaymentMethodState.Error("Fill in all card details")
            return
        }
        save(
            SavedPaymentMethod(
                type = "card",
                label = "Card •••• $last4",
                cardHolderName = cardHolderName,
                cardNumberLast4 = last4,
                cardExpiry = expiry,
                timestampMillis = System.currentTimeMillis()
            )
        )
    }

    private fun save(method: SavedPaymentMethod) {
        _saveState.value = SavePaymentMethodState.Loading
        viewModelScope.launch {
            try {
                val ref = userRef().push()
                ref.setValue(method.copy(id = ref.key ?: "")).await()
                _saveState.value = SavePaymentMethodState.Success
            } catch (e: Exception) {
                _saveState.value = SavePaymentMethodState.Error(e.message ?: "Couldn't save payment method")
            }
        }
    }

    fun resetSaveState() { _saveState.value = SavePaymentMethodState.Idle }

    override fun onCleared() {
        super.onCleared()
        listener?.let { userRef().removeEventListener(it) }
    }
}