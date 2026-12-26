package com.retroactive.timestamper.domain

object ReviewFilmstrip {
    fun visiblePhotoIds(checkedPhotoIds: List<String>): List<String> = checkedPhotoIds

    fun activePhotoId(checkedPhotoIds: List<String>, reviewIndex: Int): String? {
        if (checkedPhotoIds.isEmpty()) return null
        return checkedPhotoIds[reviewIndex.coerceIn(0, checkedPhotoIds.lastIndex)]
    }

    fun badgeLabel(missing: List<MissingField>): String? {
        val date = missing.contains(MissingField.DATE)
        val location = missing.contains(MissingField.GPS)
        return when {
            date && location -> "Missing"
            location -> "No Loc"
            date -> "No Date"
            else -> null
        }
    }

    fun issueCount(hasIssue: List<Boolean>): Int = hasIssue.count { it }
}
