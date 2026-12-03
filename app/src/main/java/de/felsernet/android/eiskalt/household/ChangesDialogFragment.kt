package de.felsernet.android.eiskalt.household

import android.app.Dialog
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import de.felsernet.android.eiskalt.R
import java.text.DateFormat

/**
 * The changes by other members since the last visit (HouseholdRepository.changesSinceLastVisit)
 */
class ChangesDialogFragment : DialogFragment() {

    private var loaded = false

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val activity = requireActivity()
        // null e.g. after the process was restarted, closed in onStart
        val changes = HouseholdRepository.changesSinceLastVisit
            ?: return AlertDialog.Builder(activity).create()
        loaded = true

        val dateTime = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
        val message = changes.changes.joinToString("\n\n") { change ->
            val at = change.at?.let { dateTime.format(it) } ?: ""
            "$at\n${describe(change, changes.memberNames)}"
        }.ifEmpty { getString(R.string.changes_none) }

        return AlertDialog.Builder(activity)
            .setTitle(getString(R.string.changes_title, dateTime.format(changes.lastVisit)))
            .setMessage(message)
            .setPositiveButton(android.R.string.ok, null)
            .create()
    }

    override fun onStart() {
        super.onStart()
        if (!loaded)
            dismissAllowingStateLoss()
    }

    private fun describe(change: HouseholdChange, names: Map<String, String>): String {
        val by = names[change.by] ?: getString(R.string.changes_former_member)
        val list = change.listName ?: ""
        val id = when (change.kind) {
            HouseholdChange.Kind.LIST ->
                if (change.action == HouseholdChange.Action.CREATED) R.string.changes_list_created
                else R.string.changes_list_modified
            HouseholdChange.Kind.GROUP ->
                if (change.action == HouseholdChange.Action.CREATED) R.string.changes_group_created
                else R.string.changes_group_modified
            HouseholdChange.Kind.ITEM -> when (change.action) {
                HouseholdChange.Action.CREATED -> R.string.changes_item_created
                HouseholdChange.Action.MODIFIED -> R.string.changes_item_modified
                HouseholdChange.Action.DELETED -> R.string.changes_item_deleted
            }
        }
        return getString(id, by, change.name, list)
    }

    companion object {
        const val TAG = "ChangesDialog"

        /**
         * Show the dialog, unless it is shown already
         */
        fun show(fragmentManager: FragmentManager) {
            if (fragmentManager.findFragmentByTag(TAG) == null)
                ChangesDialogFragment().show(fragmentManager, TAG)
        }
    }
}
