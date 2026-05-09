package com.udeh.zuru.ui.viewmodel  // ← correct package

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.storage.FirebaseStorage
import com.udeh.zuru.models.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class UserViewModel : ViewModel() {

    private val auth    = FirebaseAuth.getInstance()
    private val db      = FirebaseDatabase.getInstance()
    private val storage = FirebaseStorage.getInstance()

    private val _user = MutableStateFlow(User())
    val user: StateFlow<User> = _user.asStateFlow()

    private val _isUploadingPhoto = MutableStateFlow(false)
    val isUploadingPhoto: StateFlow<Boolean> = _isUploadingPhoto.asStateFlow()

    init { fetchUser() }

    private fun fetchUser() {
        viewModelScope.launch {
            try {
                val uid = auth.currentUser?.uid ?: return@launch
                val snapshot = db.getReference("Users/$uid").get().await()
                val fetchedUser: User? = snapshot.getValue(User::class.java)
                if (fetchedUser != null) _user.value = fetchedUser
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun uploadProfilePhoto(uri: Uri) {
        viewModelScope.launch {
            try {
                _isUploadingPhoto.value = true
                val uid = auth.currentUser?.uid ?: return@launch
                val storageRef = storage.reference.child("profile_images/$uid.jpg")
                storageRef.putFile(uri).await()
                val downloadUrl: String = storageRef.downloadUrl.await().toString()
                db.getReference("Users/$uid/photoUrl").setValue(downloadUrl).await()
                _user.value = _user.value.copy(photoUrl = downloadUrl)
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isUploadingPhoto.value = false
            }
        }
    }

    fun removeProfilePhoto() {
        viewModelScope.launch {
            try {
                val uid = auth.currentUser?.uid ?: return@launch
                try {
                    storage.reference.child("profile_images/$uid.jpg").delete().await()
                } catch (_: Exception) { /* no file to delete, safe to ignore */ }
                db.getReference("Users/$uid/photoUrl").setValue("").await()
                _user.value = _user.value.copy(photoUrl = "")
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}