package com.backstamp.app.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.backstamp.app.R
import com.backstamp.app.domain.LocationFormatter
import com.backstamp.app.domain.PhotoMetadata
import com.backstamp.app.domain.StampContent
import com.backstamp.app.domain.StampSettings
import com.backstamp.app.ui.components.SectionLabel
import com.backstamp.app.ui.components.StampPreview
import com.backstamp.app.ui.theme.studioColors
import java.time.LocalDateTime

@Composable
fun SettingsScreen(
    settings: StampSettings,
    onChange: ((StampSettings) -> StampSettings) -> Unit,
    onOpenAbout: () -> Unit = {},
) {
    val colors = studioColors()
    val sample = PhotoMetadata(
        dateTimeOriginal = LocalDateTime.of(2026, 12, 25, 14, 55),
        offset = java.time.ZoneOffset.of("-05:00"),
        latitude = LocationFormatter.SAMPLE_LATITUDE,
        longitude = LocationFormatter.SAMPLE_LONGITUDE,
        compassDegrees = 42.0,
    )
    val lines = StampContent.lines(
        settings,
        StampContent.resolve(sample, null),
        omitMissing = true,
        settingsPreview = true,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                SectionLabel("Stamp Settings", "Customize how timestamps appear")
            }
            IconButton(onClick = onOpenAbout) {
                Icon(Icons.Outlined.Info, contentDescription = "About Backstamp", tint = colors.muted)
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("Live Preview", color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        Spacer(Modifier.height(8.dp))
        StampPreview(
            model = R.drawable.sample_house,
            lines = lines,
            settings = settings,
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp),
            contentDescription = "Sample house with live stamp preview",
        )
        Spacer(Modifier.height(6.dp))
        Text("Sample photo updates as you change settings.", color = colors.muted, fontSize = 12.sp)
        Spacer(Modifier.height(16.dp))
        StampSettingsControls(settings = settings, onChange = onChange)
        Spacer(Modifier.height(16.dp))
        Text(
            "City names come from GeoNames (CC BY 4.0) and stay on this device.",
            color = colors.muted,
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(24.dp))
    }
}
