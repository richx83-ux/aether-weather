package com.aether.weather.data

/**
 * City-first place labels for UI.
 * Never prefer admin1/region alone when a city/locality [name] exists.
 */
object PlaceLabels {

    /** Primary visible label: city / locality name. */
    fun primary(name: String?, admin1: String? = null, country: String? = null): String {
        val city = name?.trim()?.takeIf { it.isNotEmpty() }
        if (city != null) return city
        return admin1?.trim()?.takeIf { it.isNotEmpty() }
            ?: country?.trim()?.takeIf { it.isNotEmpty() }
            ?: "Unknown"
    }

    /**
     * Search / disambiguation line: "City, Region, Country"
     * (omits duplicate region/country equal to the city).
     */
    fun display(name: String?, admin1: String? = null, country: String? = null): String {
        val city = primary(name, admin1, country)
        val region = admin1?.trim()?.takeIf {
            it.isNotEmpty() && !it.equals(city, ignoreCase = true)
        }
        val ctry = country?.trim()?.takeIf {
            it.isNotEmpty() &&
                !it.equals(city, ignoreCase = true) &&
                !it.equals(region, ignoreCase = true)
        }
        return listOfNotNull(city, region, ctry).joinToString(", ")
    }

    /**
     * Android [android.location.Address] → city-first primary label.
     * Skips adminArea/region unless no city-level field exists.
     */
    fun fromAndroidAddress(locality: String?, subLocality: String?, featureName: String?,
                           thoroughfare: String?, subAdminArea: String?, adminArea: String?,
                           countryName: String?): String? {
        val feature = featureName?.trim()?.takeIf { fn ->
            fn.isNotEmpty() &&
                !fn.equals(thoroughfare, ignoreCase = true) &&
                !fn.equals(adminArea, ignoreCase = true) &&
                !fn.equals(countryName, ignoreCase = true) &&
                !fn.equals(subAdminArea, ignoreCase = true) &&
                !LAT_LON.matches(fn)
        }
        return sequenceOf(locality, subLocality, feature, subAdminArea, adminArea, countryName)
            .mapNotNull { it?.trim()?.takeIf(String::isNotEmpty) }
            .firstOrNull()
    }

    private val LAT_LON = Regex("""^-?\d+(\.\d+)?\s*,\s*-?\d+(\.\d+)?$""")
}
