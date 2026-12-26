package com.retroactive.timestamper.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReviewFilmstripTest {
    @Test
    fun filmstripAlwaysShowsEveryCheckedPhoto() {
        val ids = listOf("ok", "needs-location", "needs-date")
        assertEquals(ids, ReviewFilmstrip.visiblePhotoIds(ids))
    }

    @Test
    fun issuesFoundCountLiveUpdatesAsMissingDetailsAreFixed() {
        var flags = listOf(true, true, false)
        assertEquals(2, ReviewFilmstrip.issueCount(flags))
        assertEquals("Issues Found (2)", ReviewCopy.issuesFound(ReviewFilmstrip.issueCount(flags)))

        flags = listOf(false, true, false)
        assertEquals(1, ReviewFilmstrip.issueCount(flags))
        assertEquals("Issues Found (1)", ReviewCopy.issuesFound(ReviewFilmstrip.issueCount(flags)))

        flags = listOf(false, false, false)
        assertEquals(0, ReviewFilmstrip.issueCount(flags))
        assertEquals("Issues Found (0)", ReviewCopy.issuesFound(ReviewFilmstrip.issueCount(flags)))
    }

    @Test
    fun editingLocationKeepsTheSamePhotoActive() {
        val ids = listOf("complete", "needs-location", "needs-date")
        val reviewIndex = 1
        val activeBefore = ReviewFilmstrip.activePhotoId(ids, reviewIndex)
        assertEquals("needs-location", activeBefore)

        val stillMissingAfterTypingLocation = listOf(false, false, true)
        val visible = ReviewFilmstrip.visiblePhotoIds(ids)
        assertEquals(ids, visible)
        assertEquals(activeBefore, ReviewFilmstrip.activePhotoId(visible, reviewIndex))
        assertEquals(1, ReviewFilmstrip.issueCount(stillMissingAfterTypingLocation))
    }

    @Test
    fun editingDateKeepsTheSamePhotoActive() {
        val ids = listOf("needs-date", "complete", "needs-location")
        val reviewIndex = 0
        val activeBefore = ReviewFilmstrip.activePhotoId(ids, reviewIndex)
        assertEquals("needs-date", activeBefore)

        val stillMissingAfterTypingDate = listOf(false, false, true)
        val visible = ReviewFilmstrip.visiblePhotoIds(ids)
        assertEquals(ids, visible)
        assertEquals("needs-date", ReviewFilmstrip.activePhotoId(visible, reviewIndex))
        assertEquals(activeBefore, visible[reviewIndex])
        assertEquals(1, ReviewFilmstrip.issueCount(stillMissingAfterTypingDate))
    }

    @Test
    fun filmstripBadgesMatchMissingEnabledFields() {
        assertEquals("No Loc", ReviewFilmstrip.badgeLabel(listOf(MissingField.GPS)))
        assertEquals("No Date", ReviewFilmstrip.badgeLabel(listOf(MissingField.DATE)))
        assertEquals("Missing", ReviewFilmstrip.badgeLabel(listOf(MissingField.DATE, MissingField.GPS)))
        assertNull(ReviewFilmstrip.badgeLabel(emptyList()))
    }
}
