package com.udeh.zuru.ui.screens.auth

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.google.firebase.auth.FirebaseAuth
import com.udeh.zuru.R
import com.udeh.zuru.ui.theme.zurublue

// ── Reset logic ───────────────────────────────────────────────────────────────

fun sendPasswordReset(
    email: String,
    context: Context,
    onSuccess: () -> Unit
) {
    when {
        email.isBlank() -> {
            Toast.makeText(context, "Please enter your email address", Toast.LENGTH_LONG).show()
        }
        else -> {
            FirebaseAuth.getInstance()
                .sendPasswordResetEmail(email.trim())
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        Toast.makeText(
                            context,
                            "Reset link sent! Check your inbox.",
                            Toast.LENGTH_LONG
                        ).show()
                        onSuccess()
                    } else {
                        Toast.makeText(
                            context,
                            task.exception?.message ?: "Failed to send reset email",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
        }
    }
}

// ── Forgot Password Screen ────────────────────────────────────────────────────

@Composable
fun ForgotPasswordScreen(navController: NavController) {

    val context = LocalContext.current
    var email by remember { mutableStateOf("") }
    var emailSent by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(zurublue),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {

        Image(
            painter = painterResource(R.drawable.z),
            contentDescription = "logo",
            modifier = Modifier.size(60.dp),
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Forgot Password?",
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (emailSent)
                "A reset link has been sent.\nCheck your inbox and follow the instructions."
            else
                "Enter your email and we'll send you\na link to reset your password.",
            fontSize = 13.sp,
            color = Color.White.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        )

        Spacer(modifier = Modifier.height(32.dp))

        if (!emailSent) {
            // ── Email field ───────────────────────────────────────────────────
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                modifier = Modifier.width(300.dp),
                shape = RoundedCornerShape(45.dp),
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Email, contentDescription = "Email")
                },
                label = {
                    Text(
                        text = "Enter Your Email",
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = Color.Black,
                    focusedBorderColor = Color.White,
                    unfocusedLeadingIconColor = Color.White,
                    focusedLeadingIconColor = Color.White,
                    focusedTextColor = Color.White,
                )
            )

            Spacer(modifier = Modifier.height(25.dp))

            // ── Send button ───────────────────────────────────────────────────
            Button(
                onClick = {
                    sendPasswordReset(
                        email = email,
                        context = context,
                        onSuccess = { emailSent = true }
                    )
                },
                colors = ButtonDefaults.buttonColors(Color.White),
                modifier = Modifier.width(300.dp),
            ) {
                Text(
                    text = "Send Reset Link",
                    fontWeight = FontWeight.ExtraBold,
                    color = zurublue
                )
            }
        } else {
            // ── Success state: resend option ──────────────────────────────────
            Button(
                onClick = {
                    emailSent = false
                    email = ""
                },
                colors = ButtonDefaults.buttonColors(Color.White),
                modifier = Modifier.width(300.dp),
            ) {
                Text(
                    text = "Resend Link",
                    fontWeight = FontWeight.ExtraBold,
                    color = zurublue
                )
            }
        }

        // ── Back to login ─────────────────────────────────────────────────────
        TextButton(onClick = { navController.popBackStack() }) {
            Icon(
                imageVector = Icons.Default.ArrowBack,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "Back to Login",
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ForgotPasswordScreenPreview() {
    ForgotPasswordScreen(rememberNavController())
}