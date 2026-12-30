package com.jobpilot.app

import com.jobpilot.app.data.model.LocationClusterHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationClusterHelperTest {

    @Test
    fun expandLocations_delhiExpandsToGurgaonNoidaAndNcr() {
        val expanded = LocationClusterHelper.expandLocations("Delhi", expandNearby = true)
            .map { it.lowercase() }

        assertTrue("delhi" in expanded)
        assertTrue("gurgaon" in expanded)
        assertTrue("gurugram" in expanded)
        assertTrue("noida" in expanded)
        assertTrue("greater noida" in expanded)
        assertTrue("faridabad" in expanded)
        assertTrue("ghaziabad" in expanded)
        assertTrue("ncr" in expanded)
    }

    @Test
    fun expandLocations_bangaloreExpandsToNearbyAreas() {
        val expanded = LocationClusterHelper.expandLocations("Bangalore", expandNearby = true)
            .map { it.lowercase() }

        assertTrue("bangalore" in expanded)
        assertTrue("bengaluru" in expanded)
        assertTrue("whitefield" in expanded)
        assertTrue("electronic city" in expanded)
        assertFalse("mysore" in expanded)
    }

    @Test
    fun expandLocations_respectsExpandNearbyFalse() {
        val result = LocationClusterHelper.expandLocations("Delhi, Bangalore", expandNearby = false)
        assertEquals(listOf("Delhi", "Bangalore"), result)
    }

    @Test
    fun matchesUserLocations_amalgamatesRemoteAndNearbyCities() {
        val expanded = LocationClusterHelper.expandLocations("Delhi, Bangalore", expandNearby = true)

        assertTrue(
            LocationClusterHelper.matchesUserLocations(
                location = "Noida, India",
                isRemote = false,
                preferred = expanded,
                includeRemote = false
            )
        )
        assertTrue(
            LocationClusterHelper.matchesUserLocations(
                location = "Anywhere",
                isRemote = true,
                preferred = expanded,
                includeRemote = true
            )
        )
        assertFalse(
            LocationClusterHelper.matchesUserLocations(
                location = "Remote",
                isRemote = true,
                preferred = expanded,
                includeRemote = false
            )
        )
        assertFalse(
            LocationClusterHelper.matchesUserLocations(
                location = "Berlin, Germany",
                isRemote = false,
                preferred = expanded,
                includeRemote = true
            )
        )
    }

    @Test
    fun formatExpandedHint_showsGroupedMetroHint() {
        val hint = LocationClusterHelper.formatExpandedHint("Delhi, Mumbai")
        assertTrue(hint.startsWith("Delhi →"))
        assertTrue(hint.contains("Gurgaon"))
        assertTrue(hint.contains("Noida"))
    }
}
