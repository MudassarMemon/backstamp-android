package com.retroactive.timestamper.ui

import android.content.Intent

data class UiIntentEvent(
    val id: String,
    val intent: Intent,
    val chooserTitle: String? = null,
    val missingMessage: String,
    val pdfDisplayName: String? = null,
)
