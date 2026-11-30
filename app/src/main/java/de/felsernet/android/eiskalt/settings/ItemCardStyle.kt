package de.felsernet.android.eiskalt.settings

/**
 * How an item is shown in the item list (local setting of the device).
 * Stored by its value, so the enum names can change;
 * an unknown value (e.g. from a newer app version) falls back to the default.
 */
enum class ItemCardStyle(val value: String) {
    /** all fields in one line: "Brand Product Variant" */
    ONE_LINE("oneLine"),

    /** the product, below it brand and variant */
    TWO_LINES("twoLines");

    companion object {
        val DEFAULT = ONE_LINE

        fun fromString(value: String?): ItemCardStyle =
            entries.firstOrNull { it.value == value } ?: DEFAULT
    }
}
