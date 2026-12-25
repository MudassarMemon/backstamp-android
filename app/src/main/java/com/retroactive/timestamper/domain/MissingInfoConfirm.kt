package com.retroactive.timestamper.domain

data class MissingInfoPrompt(
    val missingCount: Int,
    val totalCount: Int,
) {
    val shouldShow: Boolean get() = missingCount > 0 && totalCount > 0

    val body: String
        get() = "$missingCount of $totalCount photos are missing date or location info. Missing fields will be left off those stamps."
}

data class StampCandidate(
    val metadata: PhotoMetadata,
    val override: MetadataOverride? = null,
    val checked: Boolean = true,
)

object MissingInfoConfirm {
    fun evaluate(
        photos: List<StampCandidate>,
        settings: StampSettings,
    ): MissingInfoPrompt {
        val selected = photos.filter { it.checked && it.override?.skip != true }
        val missing = selected.count { photo ->
            val resolved = StampContent.resolve(photo.metadata, photo.override)
            StampContent.missingFields(settings, resolved).isNotEmpty()
        }
        return MissingInfoPrompt(missingCount = missing, totalCount = selected.size)
    }
}
