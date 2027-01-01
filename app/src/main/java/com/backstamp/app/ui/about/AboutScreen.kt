package com.backstamp.app.ui.about

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.backstamp.app.BuildConfig
import com.backstamp.app.ui.AppLinks
import com.backstamp.app.ui.components.SectionLabel
import com.backstamp.app.ui.theme.studioColors

@Composable
fun AboutScreen(onOpenPrivacy: () -> Unit) {
    val colors = studioColors()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 16.dp, bottom = 24.dp),
    ) {
        SectionLabel("About", "Backstamp ${BuildConfig.VERSION_NAME}")
        Spacer(Modifier.height(16.dp))
        Text("Backstamp", color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 20.sp)
        Text("Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", color = colors.muted, fontSize = 14.sp)
        Spacer(Modifier.height(12.dp))
        Text(
            "Backstamp is 100% offline. It does not collect, share, or transmit photos, location, or any other personal data. There are no accounts, ads, analytics, or trackers. Original gallery photos are never modified. Stamped copies are saved on this device in Pictures/Backstamp. PDF sheets are saved in Documents/Backstamp.",
            color = colors.text,
            fontSize = 14.sp,
        )
        Spacer(Modifier.height(12.dp))
        TextButton(onClick = onOpenPrivacy) {
            Text("Privacy Policy", color = colors.cobalt, fontWeight = FontWeight.SemiBold)
        }
        Text(AppLinks.PRIVACY_POLICY_URL, color = colors.muted, fontSize = 12.sp)
        Spacer(Modifier.height(20.dp))
        Text("Open-source licenses", color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        Spacer(Modifier.height(8.dp))
        Text(
            "City, state, and country names come from GeoNames (https://www.geonames.org), licensed under Creative Commons Attribution 4.0 (CC BY 4.0). The bundled cities15000, admin1CodesASCII, and countryInfo extracts stay on this device.",
            color = colors.text,
            fontSize = 14.sp,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "This app uses AndroidX libraries, Jetpack Compose, CameraX, DataStore, ExifInterface, and Coil, licensed under the Apache License 2.0.",
            color = colors.text,
            fontSize = 14.sp,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Apache License 2.0: https://www.apache.org/licenses/LICENSE-2.0",
            color = colors.muted,
            fontSize = 12.sp,
        )
    }
}
