package com.vicenav.gta6

import com.google.android.gms.maps.model.LatLng
import com.vicenav.gta6.data.Gta6Blip
import com.vicenav.gta6.data.Gta6BlipType
import com.vicenav.gta6.data.Gta6IndexTab
import com.vicenav.gta6.data.SavedPlaceSearchMatcher
import com.vicenav.gta6.data.SearchPrediction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SavedPlaceSearchTest {

    private val momHome = Gta6Blip(
        id = "saved_mom_home",
        title = "阿媽屋企",
        subtitle = "香港太古城中心二期 Cityplaza",
        position = LatLng(22.2862, 114.2178),
        type = Gta6BlipType.SAFEHOUSE,
        tab = Gta6IndexTab.SAFEHOUSES,
        placeId = "ChIJ_CITYPLAZA_ID"
    )

    private val officeSaved = Gta6Blip(
        id = "saved_office",
        title = "My Secret Office",
        subtitle = "8 Finance Street, Central (IFC)",
        position = LatLng(22.2855, 114.1583),
        type = Gta6BlipType.CUSTOM_WAYPOINT,
        tab = Gta6IndexTab.WAYPOINTS,
        placeId = "ChIJ_IFC_ID"
    )

    private val nearbyUnsaved = Gta6Blip(
        id = "nearby_times_sq",
        title = "時代廣場",
        subtitle = "1 Matheson St, Causeway Bay",
        position = LatLng(22.2783, 114.1822),
        type = Gta6BlipType.CLOTHING_RETAIL,
        tab = Gta6IndexTab.RETAIL,
        placeId = "ChIJ_TIMES_SQ_ID"
    )

    private val allBlips = listOf(momHome, officeSaved, nearbyUnsaved)

    @Test
    fun testA_customSavedNameFullAndPartialMatchesFirst() {
        val fullMatches = SavedPlaceSearchMatcher.matchSavedPlaces("阿媽屋企", allBlips)
        assertEquals(1, fullMatches.size)
        assertEquals("saved_mom_home", fullMatches.first().id)

        val partialMatches = SavedPlaceSearchMatcher.matchSavedPlaces("阿媽", allBlips)
        assertEquals(1, partialMatches.size)
        assertEquals("阿媽屋企", partialMatches.first().title)

        val singleCharMatches = SavedPlaceSearchMatcher.matchSavedPlaces("屋", allBlips)
        assertEquals(1, singleCharMatches.size)
        assertEquals("阿媽屋企", singleCharMatches.first().title)

        val englishCaseInsensitive = SavedPlaceSearchMatcher.matchSavedPlaces("secret", allBlips)
        assertEquals(1, englishCaseInsensitive.size)
        assertEquals("My Secret Office", englishCaseInsensitive.first().title)

        val originalAddressMatch = SavedPlaceSearchMatcher.matchSavedPlaces("cityplaza", allBlips)
        assertEquals(1, originalAddressMatch.size)
        assertEquals("阿媽屋企", originalAddressMatch.first().title)
    }

    @Test
    fun testB_deduplicatesMatchingGooglePlaceAndKeepsSavedOnTop() {
        val googlePreds = listOf(
            SearchPrediction("ChIJ_CITYPLAZA_ID", "太古城中心", "香港鰂魚涌太古城道18號"),
            SearchPrediction("ChIJ_OTHER_PLACE", "太古坊", "香港鰂魚涌英皇道979號")
        )
        val local = SavedPlaceSearchMatcher.matchSavedPlaces("太古", allBlips)
        val (mergedSaved, dedupedPreds) = SavedPlaceSearchMatcher.mergeAndDeduplicate(local, googlePreds, allBlips)

        assertEquals(1, mergedSaved.size)
        assertEquals("阿媽屋企", mergedSaved.first().title)
        assertEquals(1, dedupedPreds.size)
        assertEquals("ChIJ_OTHER_PLACE", dedupedPreds.first().placeId)
    }

    @Test
    fun testC_unsavedNormalPlaceLeavesPlacesPredictionsUntouched() {
        val googlePreds = listOf(
            SearchPrediction("ChIJ_TIMES_SQ_ID", "時代廣場", "銅鑼灣勿地臣街1號"),
            SearchPrediction("ChIJ_TIMES_SQ_2", "時代廣場停車場", "銅鑼灣羅素街")
        )
        val local = SavedPlaceSearchMatcher.matchSavedPlaces("時代廣場", allBlips)
        assertTrue(local.isEmpty())

        val (mergedSaved, dedupedPreds) = SavedPlaceSearchMatcher.mergeAndDeduplicate(local, googlePreds, allBlips)
        assertTrue(mergedSaved.isEmpty())
        assertEquals(2, dedupedPreds.size)
        assertEquals("時代廣場", dedupedPreds.first().primaryText)
    }
}
