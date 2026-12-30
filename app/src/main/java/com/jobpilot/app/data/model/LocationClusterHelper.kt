package com.jobpilot.app.data.model

import java.util.Locale

object LocationClusterHelper {
    private val CLUSTERS: List<List<String>> = listOf(
        listOf("Delhi", "New Delhi", "Gurgaon", "Gurugram", "Noida", "Greater Noida", "Faridabad", "Ghaziabad", "NCR", "Delhi NCR"),
        listOf("Bangalore", "Bengaluru", "Whitefield", "Electronic City"),
        listOf("Mysore", "Mysuru"),
        listOf("Mumbai", "Navi Mumbai", "Thane"),
        listOf("Pune", "Pimpri-Chinchwad"),
        listOf("Hyderabad", "Secunderabad", "HITEC City", "Gachibowli"),
        listOf("Chennai", "OMR"),
        listOf("Coimbatore"),
        listOf("Kolkata", "Salt Lake", "New Town"),
        listOf("Chandigarh", "Mohali", "Panchkula")
    )

    private val REMOTE_TOKENS = listOf("remote", "work from home", "wfh", "anywhere", "distributed")

    fun parseLocationList(rawLocations: String): List<String> {
        return rawLocations
            .split(',', ';', '\n')
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase(Locale.US) }
    }

    /**
     * Expands comma-separated user locations with their nearby metro cluster cities
     * when [expandNearby] is enabled.
     */
    fun expandLocations(rawLocations: String, expandNearby: Boolean = true): List<String> {
        val base = parseLocationList(rawLocations)
        if (!expandNearby) return base

        val expanded = LinkedHashMap<String, String>()
        for (city in base) {
            val lower = city.lowercase(Locale.US)
            expanded.putIfAbsent(lower, city)

            val matchingClusters = CLUSTERS.filter { cluster ->
                cluster.any { member ->
                    val memberLower = member.lowercase(Locale.US)
                    lower == memberLower || lower.contains(memberLower) || memberLower.contains(lower)
                }
            }
            for (cluster in matchingClusters) {
                for (member in cluster) {
                    expanded.putIfAbsent(member.lowercase(Locale.US), member)
                }
            }
        }
        return expanded.values.toList()
    }

    /**
     * Returns true if a job location matches the user's preferred/expanded locations
     * or is remote when [includeRemote] is enabled.
     */
    fun matchesUserLocations(
        location: String,
        isRemote: Boolean,
        preferred: List<String>,
        includeRemote: Boolean = true
    ): Boolean {
        val lowerLoc = location.lowercase(Locale.US)
        val jobIsRemote = isRemote || REMOTE_TOKENS.any { it in lowerLoc }

        if (includeRemote && jobIsRemote) return true
        if (preferred.isEmpty()) return includeRemote && jobIsRemote

        if (lowerLoc.isBlank()) return false
        return preferred.any { target ->
            val t = target.trim().lowercase(Locale.US)
            t.isNotBlank() && lowerLoc.contains(t)
        }
    }

    /**
     * Builds concise grouped hints for UI display (e.g., "Delhi → Gurgaon, Noida, Greater Noida, Faridabad").
     */
    fun formatExpandedHint(rawLocations: String): String {
        val base = parseLocationList(rawLocations)
        for (city in base) {
            val lower = city.lowercase(Locale.US)
            val cluster = CLUSTERS.firstOrNull { group ->
                group.any { it.equals(lower, ignoreCase = true) }
            }
            if (cluster != null) {
                val nearby = cluster
                    .filterNot { it.equals(city, ignoreCase = true) }
                    .filterNot { it.equals("New Delhi", ignoreCase = true) || it.equals("Delhi NCR", ignoreCase = true) }
                    .take(4)
                if (nearby.isNotEmpty()) {
                    return "$city → ${nearby.joinToString(", ")}"
                }
            }
        }
        return "Expands metro areas (e.g. Delhi → Gurgaon, Noida, Greater Noida, Faridabad)"
    }
}
