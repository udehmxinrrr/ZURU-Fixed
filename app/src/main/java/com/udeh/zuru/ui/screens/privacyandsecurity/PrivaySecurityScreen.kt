package com.udeh.zuru.ui.screens.privacyandsecurity

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.udeh.zuru.navigation.ZURU_WEBSITE_URL
import com.udeh.zuru.ui.theme.zurublue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacySecurityScreen(navController: NavController) {
    val uriHandler = LocalUriHandler.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Privacy & Security", color = zurublue, fontSize = 20.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = zurublue)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors()
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            Icon(
                Icons.Default.Lock,
                contentDescription = null,
                tint = zurublue,
                modifier = Modifier.size(48.dp)
            )
            Spacer(Modifier.height(16.dp))
            Text("Your data, protected", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(8.dp))
            Text(
                "Zuru only collects the information needed to manage your bookings and " +
                        "personalize your experience — your name, contact details, and booking " +
                        "history. We don't sell your personal data to third parties. Payment " +
                        "details are stored securely, and card numbers are never kept in full.",
                fontSize = 13.sp,
                lineHeight = 20.sp
            )

            Spacer(Modifier.height(32.dp))

            OutlinedButton(
                onClick = { uriHandler.openUri(ZURU_WEBSITE_URL) },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Read Full Terms & Conditions", color = zurublue, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = zurublue, modifier = Modifier.size(16.dp))
            }
        }
    }
}