package com.udeh.zuru.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.udeh.zuru.models.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

class UserViewModel(application: Application) : AndroidViewModel(application) {

    private val auth    = FirebaseAuth.getInstance()
    private val db      = FirebaseDatabase.getInstance()

    // ── Cloudinary config ────────────────────────────────────────────────────
    private val cloudName = "dzn5stuft"
    private val uploadPreset = "zuru_photos"
    private val cloudinaryUploadUrl = "https://api.cloudinary.com/v1_1/$cloudName/image/upload"

    private val httpClient by lazy { OkHttpClient() }

    private val _user = MutableStateFlow(User())
    val user: StateFlow<User> = _user.asStateFlow()

    private val _isUploadingPhoto = MutableStateFlow(false)
    val isUploadingPhoto: StateFlow<Boolean> = _isUploadingPhoto.asStateFlow()

    private val _photoError = MutableStateFlow<String?>(null)
    val photoError: StateFlow<String?> = _photoError.asStateFlow()

    private val _isSavingProfile = MutableStateFlow(false)
    val isSavingProfile: StateFlow<Boolean> = _isSavingProfile.asStateFlow()

    private val _saveProfileError = MutableStateFlow<String?>(null)
    val saveProfileError: StateFlow<String?> = _saveProfileError.asStateFlow()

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
                _photoError.value = null
                val uid = auth.currentUser?.uid ?: return@launch

                val downloadUrl = withContext(Dispatchers.IO) {
                    uploadToCloudinary(uri)
                }

                db.getReference("Users/$uid/photoUrl").setValue(downloadUrl).await()
                _user.value = _user.value.copy(photoUrl = downloadUrl)
            } catch (e: Exception) {
                e.printStackTrace()
                _photoError.value = "Couldn't upload photo. Check your connection and try again."
            } finally {
                _isUploadingPhoto.value = false
            }
        }
    }

    // Copies the picked image into a temp file (OkHttp needs a File or byte array,
    // not a content:// Uri directly), uploads it unsigned to Cloudinary, and
    // returns the hosted image URL.
    private fun uploadToCloudinary(uri: Uri): String {
        val context = getApplication<Application>()
        val tempFile = File.createTempFile("upload_", ".jpg", context.cacheDir)

        context.contentResolver.openInputStream(uri).use { input ->
            FileOutputStream(tempFile).use { output ->
                input?.copyTo(output)
            }
        }

        val requestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("upload_preset", uploadPreset)
            .addFormDataPart(
                "file",
                tempFile.name,
                tempFile.asRequestBody("image/*".toMediaTypeOrNull())
            )
            .build()

        val request = Request.Builder()
            .url(cloudinaryUploadUrl)
            .post(requestBody)
            .build()

        httpClient.newCall(request).execute().use { response ->
            tempFile.delete()

            if (!response.isSuccessful) {
                throw Exception("Cloudinary upload failed: ${response.code}")
            }

            val body = response.body?.string() ?: throw Exception("Empty response from Cloudinary")
            val json = JSONObject(body)
            return json.getString("secure_url")
        }
    }

    // Cloudinary's free unsigned uploads can't be deleted from the client without
    // exposing an API secret, so this only clears the reference in our database.
    // The old image stays in the Cloudinary media library (harmless at this scale).
    fun removeProfilePhoto() {
        viewModelScope.launch {
            try {
                _photoError.value = null
                val uid = auth.currentUser?.uid ?: return@launch
                db.getReference("Users/$uid/photoUrl").setValue("").await()
                _user.value = _user.value.copy(photoUrl = "")
            } catch (e: Exception) {
                e.printStackTrace()
                _photoError.value = "Couldn't remove photo. Try again."
            }
        }
    }

    fun clearPhotoError() { _photoError.value = null }

    fun updateProfile(
        username: String,
        email: String,
        location: String,
        phoneNumber: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                _isSavingProfile.value = true
                _saveProfileError.value = null
                val uid = auth.currentUser?.uid ?: return@launch

                val updates = mapOf<String, Any>(
                    "username" to username,
                    "email" to email,
                    "location" to location,
                    "phoneNumber" to phoneNumber
                )
                db.getReference("Users/$uid").updateChildren(updates).await()

                _user.value = _user.value.copy(
                    username = username,
                    email = email,
                    location = location,
                    phoneNumber = phoneNumber
                )
                onSuccess()
            } catch (e: Exception) {
                e.printStackTrace()
                _saveProfileError.value = "Couldn't save changes. Try again."
            } finally {
                _isSavingProfile.value = false
            }
        }
    }

    fun clearSaveProfileError() { _saveProfileError.value = null }
}