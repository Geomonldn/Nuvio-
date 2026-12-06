package com.nuvio.tv.core.profile

import android.content.Context
import com.nuvio.tv.domain.model.MetaPreview
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Kids profiles: a profile can be limited to titles up to a maximum age rating.
 *
 * Kept on this device only (not synced to the account), so the profile sync and its server schema stay as they are.
 */
@Singleton
class KidsProfileStore @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences("kids_profiles", Context.MODE_PRIVATE)

    private val _maxAges = MutableStateFlow(readAll())

    /** Profile id to its maximum age. A profile that isn't in the map has no limit. */
    val maxAges: StateFlow<Map<Int, Int>> = _maxAges.asStateFlow()

    /** The age limit for a profile, or null when it has none. */
    fun maxAgeFor(profileId: Int): Int? = _maxAges.value[profileId]

    fun setMaxAge(profileId: Int, maxAge: Int?) {
        val editor = prefs.edit()
        if (maxAge == null) editor.remove(key(profileId)) else editor.putInt(key(profileId), maxAge)
        editor.apply()
        _maxAges.value = readAll()
    }

    /** Off, then 7, 12, 15, then off again. */
    fun cycle(profileId: Int) {
        setMaxAge(profileId, nextLimit(maxAgeFor(profileId)))
    }

    fun clear(profileId: Int) = setMaxAge(profileId, null)

    private fun readAll(): Map<Int, Int> =
        prefs.all.mapNotNull { (k, v) ->
            val id = k.removePrefix("max_age_p").toIntOrNull()
            if (k.startsWith("max_age_p") && id != null && v is Int) id to v else null
        }.toMap()

    private fun key(profileId: Int) = "max_age_p$profileId"

    companion object {
        val LIMITS = listOf(7, 12, 15)

        fun nextLimit(current: Int?): Int? = when (current) {
            null -> LIMITS.first()
            else -> LIMITS.firstOrNull { it > current }
        }
    }
}

/** Turns the age-rating text that titles carry (G, PG, TV-Y7, 12A, 15, 18...) into the youngest age it suits. */
object AgeRatings {
    /** The minimum age for a rating, or null when the rating isn't recognised. */
    fun minimumAge(rating: String?): Int? {
        val r = rating?.trim()?.uppercase()?.replace(" ", "") ?: return null
        if (r.isEmpty()) return null
        return when (r) {
            // Film (US)
            "G" -> 0
            "PG" -> 8
            "PG-13", "PG13" -> 13
            "R" -> 17
            "NC-17", "NC17", "X" -> 18
            // Film (UK)
            "U" -> 0
            "12", "12A" -> 12
            "15" -> 15
            "18", "R18" -> 18
            // TV (US)
            "TV-Y" -> 0
            "TV-Y7", "TV-Y7-FV" -> 7
            "TV-G" -> 0
            "TV-PG" -> 8
            "TV-14", "TV14" -> 14
            "TV-MA", "TVMA" -> 17
            else -> r.removeSuffix("+").toIntOrNull()
        }
    }

    /**
     * Whether a title may be shown to a profile limited to [maxAge]. A title with no rating, or one we can't
     * read, is shown unless [hideUnrated] is set; addon catalogs often carry no rating at all.
     */
    fun allows(rating: String?, maxAge: Int?, hideUnrated: Boolean = false): Boolean {
        if (maxAge == null) return true
        val minimum = minimumAge(rating) ?: return !hideUnrated
        return minimum <= maxAge
    }
}

/** The titles a profile limited to [maxAge] may see. */
fun List<MetaPreview>.forKidsProfile(maxAge: Int?, hideUnrated: Boolean = false): List<MetaPreview> =
    if (maxAge == null) this else filter { AgeRatings.allows(it.ageRating, maxAge, hideUnrated) }
