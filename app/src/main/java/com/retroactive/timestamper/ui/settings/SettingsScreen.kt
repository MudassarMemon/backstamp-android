package com.retroactive.timestamper.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.retroactive.timestamper.R
import com.retroactive.timestamper.domain.LocationFormatter
import com.retroactive.timestamper.domain.PhotoMetadata
import com.retroactive.timestamper.domain.StampContent
import com.retroactive.timestamper.domain.StampSettings
import com.retroactive.timestamper.ui.components.SectionLabel
import com.retroactive.timestamper.ui.components.StampPreview
import com.retroactive.timestamper.ui.theme.Slate600
import com.retroactive.timestamper.ui.theme.Slate900
import java.time.LocalDateTime

@Composable
fun SettingsScreen(
    settings: StampSettings,
    onChange: ((StampSettings) -> StampSettings) -> Unit,
) {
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
        SectionLabel("Stamp Settings", "Customize how timestamps appear")
        Spacer(Modifier.height(16.dp))
        Text("Live Preview", color = Slate900, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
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
        Text("Sample photo updates as you change settings.", color = Slate600, fontSize = 12.sp)
        Spacer(Modifier.height(16.dp))
        StampSettingsControls(settings = settings, onChange = onChange)
        Spacer(Modifier.height(16.dp))
        Text(
            "City names come from GeoNames (CC BY 4.0) and stay on this device.",
            color = Slate600,
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(24.dp))
    }
}
