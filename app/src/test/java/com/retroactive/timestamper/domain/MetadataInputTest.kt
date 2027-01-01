package com.retroactive.timestamper.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class MetadataInputTest {
    @Test
    fun latitudeLongitudeAndHeadingRejectOutOfRangeValues() {
        assertNull(MetadataInput.latitudeError(""))
        assertNull(MetadataInput.latitudeError("-90"))
        assertNull(MetadataInput.latitudeError("90"))
        assertNotNull(MetadataInput.latitudeError("90.1"))
        assertNotNull(MetadataInput.latitudeError("abc"))

        assertNull(MetadataInput.longitudeError("180"))
        assertNull(MetadataInput.longitudeError("-180"))
        assertNotNull(MetadataInput.longitudeError("180.01"))

        assertNull(MetadataInput.headingError("0"))
        assertNull(MetadataInput.headingError("360"))
        assertNotNull(MetadataInput.headingError("-1"))
        assertNotNull(MetadataInput.headingError("360.1"))
        assertEquals(0.0, MetadataInput.parsedHeading("360")!!, 0.0)
        assertEquals(12.5, MetadataInput.parsedLatitude("12.5")!!, 0.0)
    }
}
