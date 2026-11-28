package com.fetchstore.shahid.app

import com.fetchstore.shahid.app.domain.VersionComparator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionComparatorTest {

    @Test
    fun detectsNewerSemanticVersions() {
        assertTrue(VersionComparator.isNewer("v1.2.0", "1.1.9"))
        assertTrue(VersionComparator.isNewer("2.8.0", "2.7.9"))
        assertTrue(VersionComparator.isNewer("1.0.1", "1.0.0"))
        assertFalse(VersionComparator.isNewer("1.0.0", "1.0.0"))
        assertFalse(VersionComparator.isNewer("1.0.0-beta1", "1.0.0"))
    }
}
