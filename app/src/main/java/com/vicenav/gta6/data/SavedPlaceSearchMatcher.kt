package com.vicenav.gta6.data

/**
 * Local saved-place search & Google Places deduplication helper.
 * - Matches saved places by case-insensitive substring on custom title & stored subtitle/address (Chinese + English).
 * - Deduplicates Google Places predictions that refer to the same saved place (same placeId or < 25m matchesSameLocation).
 */
object SavedPlaceSearchMatcher {

    fun isSavedBlip(blip: Gta6Blip): Boolean =
        blip.id.startsWith("saved_") || blip.id == "starter_safehouse"

    fun matchesSameLocation(a: Gta6Blip, b: Gta6Blip): Boolean {
        if (a.id == b.id) return true
        if (!a.placeId.isNullOrBlank() && a.placeId == b.placeId) return true
        return GoogleMapsApiClient.distanceMeters(a.position, b.position) < 25.0
    }

    fun matchSavedPlaces(query: String, allBlips: List<Gta6Blip>): List<Gta6Blip> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()

        val savedBlips = allBlips.filter { isSavedBlip(it) }
        if (savedBlips.isEmpty()) return emptyList()

        return savedBlips
            .mapNotNull { blip ->
                val titleMatch = blip.title.contains(q, ignoreCase = true)
                val subtitleMatch = blip.subtitle.contains(q, ignoreCase = true)
                if (!titleMatch && !subtitleMatch) return@mapNotNull null

                val rank = when {
                    blip.title.equals(q, ignoreCase = true) -> 0
                    blip.title.startsWith(q, ignoreCase = true) -> 1
                    titleMatch -> 2
                    blip.subtitle.startsWith(q, ignoreCase = true) -> 3
                    else -> 4
                }
                rank to blip
            }
            .sortedWith(compareBy<Pair<Int, Gta6Blip>> { it.first }.thenBy { it.second.title.lowercase() })
            .map { it.second }
    }

    /**
     * Merges local saved matches with Google Places predictions:
     * - If a Places prediction refers to an existing saved place (same placeId or matchesSameLocation via known blip),
     *   promotes that saved place into the top saved section and removes the duplicate from Places predictions!
     */
    fun mergeAndDeduplicate(
        localSavedMatches: List<Gta6Blip>,
        predictions: List<SearchPrediction>,
        allBlips: List<Gta6Blip>
    ): Pair<List<Gta6Blip>, List<SearchPrediction>> {
        val allSaved = allBlips.filter { isSavedBlip(it) }
        if (allSaved.isEmpty()) return localSavedMatches to predictions

        val knownByPlaceId = allBlips
            .filter { !it.placeId.isNullOrBlank() }
            .associateBy { it.placeId!! }

        val promotedSaved = LinkedHashMap<String, Gta6Blip>()
        localSavedMatches.forEach { promotedSaved[it.id] = it }

        val dedupedPredictions = mutableListOf<SearchPrediction>()
        for (pred in predictions) {
            val matchedSaved = allSaved.firstOrNull { saved ->
                isPredictionSameAsSaved(pred, saved, knownByPlaceId)
            }
            if (matchedSaved != null) {
                // Keep saved place on top, drop duplicate Google Places entry
                promotedSaved.putIfAbsent(matchedSaved.id, matchedSaved)
            } else {
                dedupedPredictions.add(pred)
            }
        }

        return promotedSaved.values.toList() to dedupedPredictions
    }

    private fun isPredictionSameAsSaved(
        pred: SearchPrediction,
        saved: Gta6Blip,
        knownByPlaceId: Map<String, Gta6Blip>
    ): Boolean {
        if (!saved.placeId.isNullOrBlank() && pred.placeId.isNotBlank() && saved.placeId == pred.placeId) {
            return true
        }
        val knownBlip = pred.placeId.takeIf { it.isNotBlank() }?.let { knownByPlaceId[it] }
        if (knownBlip != null && matchesSameLocation(saved, knownBlip)) {
            return true
        }
        // Fallback text match when saved place has no placeId (e.g., long-press saved spot)
        if (saved.placeId.isNullOrBlank()) {
            val samePrimary = pred.primaryText.isNotBlank() &&
                (saved.title.equals(pred.primaryText, ignoreCase = true) ||
                    saved.subtitle.equals(pred.primaryText, ignoreCase = true))
            val sameSecondary = pred.secondaryText.isNotBlank() &&
                saved.subtitle.contains(pred.secondaryText, ignoreCase = true)
            if (samePrimary && (sameSecondary || saved.subtitle.isBlank())) {
                return true
            }
        }
        return false
    }
}
