package de.felsernet.android.eiskalt.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * Local cache of the per-user data (SharedPreferences), so the values are available immediately,
 * offline and without being signed in.
 * Only used by [UserSettingsRepository], which keeps it in sync with the DB; don't use it directly.
 */
object UserSettingsCache {
    private const val PREFS_NAME = "EiskaltPrefs"
    private const val KEY_LAST_VIEWED_LIST = "last_viewed_list"
    private const val KEY_SYNC_LAST_VIEWED_LIST = "sync_last_viewed_list"
    private const val KEY_ITEM_CARD_STYLE = "item_card_style"
    private const val KEY_COLLAPSED_GROUPS_PREFIX = "collapsed_groups_"   // + list id
    private const val KEY_ACTIVE_HOUSEHOLD = "active_household"

    private lateinit var sharedPreferences: SharedPreferences

    fun initialize(context: Context) {
        sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun saveLastViewedList(listId: String) {
        sharedPreferences.edit { putString(KEY_LAST_VIEWED_LIST, listId) }
    }

    fun getLastViewedList(): String? {
        return sharedPreferences.getString(KEY_LAST_VIEWED_LIST, null)
    }

    fun clearLastViewedList() {
        sharedPreferences.edit { remove(KEY_LAST_VIEWED_LIST) }
    }

    /** Local cache of the user setting (stored in the DB): store the last viewed list in the DB */
    fun setSyncLastViewedList(enabled: Boolean) {
        sharedPreferences.edit { putBoolean(KEY_SYNC_LAST_VIEWED_LIST, enabled) }
    }

    fun isSyncLastViewedList(): Boolean {
        return sharedPreferences.getBoolean(KEY_SYNC_LAST_VIEWED_LIST, false)
    }

    /** How an item is shown on this device, see ItemCardStyle (only stored locally, not in the DB) */
    fun setItemCardStyle(value: String) {
        sharedPreferences.edit { putString(KEY_ITEM_CARD_STYLE, value) }
    }

    fun getItemCardStyle(): String? {
        return sharedPreferences.getString(KEY_ITEM_CARD_STYLE, null)
    }

    /** Local cache of the folded groups of a list (stored in the DB) */
    fun saveCollapsedGroups(listId: String, groupIds: Set<String>) {
        sharedPreferences.edit { putStringSet(KEY_COLLAPSED_GROUPS_PREFIX + listId, groupIds) }
    }

    fun getCollapsedGroups(listId: String): Set<String> {
        // copy, the returned set must not be modified
        return sharedPreferences.getStringSet(KEY_COLLAPSED_GROUPS_PREFIX + listId, null)?.toSet() ?: emptySet()
    }

    /** The household used on this device (only stored locally, not in the DB) */
    fun saveActiveHousehold(householdId: String) {
        sharedPreferences.edit { putString(KEY_ACTIVE_HOUSEHOLD, householdId) }
    }

    fun getActiveHousehold(): String? {
        return sharedPreferences.getString(KEY_ACTIVE_HOUSEHOLD, null)
    }

    fun clearActiveHousehold() {
        sharedPreferences.edit { remove(KEY_ACTIVE_HOUSEHOLD) }
    }
}
