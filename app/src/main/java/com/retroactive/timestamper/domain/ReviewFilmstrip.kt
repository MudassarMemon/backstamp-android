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

    fun nextIssueIndex(currentIndex: Int, hasIssue: List<Boolean>): Int {
        if (hasIssue.isEmpty()) return 0
        val current = currentIndex.coerceIn(0, hasIssue.lastIndex)
        if (hasIssue.none { it }) return current
        for (step in 1..hasIssue.size) {
            val index = (current + step) % hasIssue.size
            if (hasIssue[index]) return index
        }
        return current
    }
}
