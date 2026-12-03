package de.felsernet.android.eiskalt.household

import android.app.Dialog
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.lifecycleScope
import de.felsernet.android.eiskalt.R
import de.felsernet.android.eiskalt.databinding.DialogChangesBinding
import de.felsernet.android.eiskalt.log.AppLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/**
 * The changes in the active household since the last visit or of the last days,
 * optionally including the own changes
 */
class ChangesDialogFragment : DialogFragment() {

    private val dateTime = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
    private var loadJob: Job? = null

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val binding = DialogChangesBinding.inflate(layoutInflater)

        // the periods in days, 0 = since the last visit (only if it is known: not on the first visit or offline)
        val lastVisit = HouseholdRepository.changesSinceLastVisit?.lastVisit
        val periods = listOfNotNull(lastVisit?.let { 0 }, 1, 7, 30)
        binding.spinnerPeriod.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item,
            periods.map { days ->
                if (days == 0 && lastVisit != null) getString(R.string.changes_period_last_visit, dateTime.format(lastVisit))
                else resources.getQuantityString(R.plurals.changes_period_days, days, days)
            }
        ).apply { setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }

        // the spinner reports its first selection itself, this loads the changes initially
        fun reload() {
            val days = periods[binding.spinnerPeriod.selectedItemPosition]
            val since = if (days == 0 && lastVisit != null) lastVisit else Date(System.currentTimeMillis() - days * DAY_MILLIS)
            load(binding, since)
        }
        binding.spinnerPeriod.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) = reload()
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        binding.checkBoxOwn.setOnCheckedChangeListener { _, _ -> reload() }

        return AlertDialog.Builder(requireContext())
            .setTitle(R.string.action_changes)
            .setView(binding.root)
            .setPositiveButton(android.R.string.ok, null)
            .create()
    }

    override fun onStart() {
        super.onStart()
        // e.g. after the process was restarted
        if (HouseholdRepository.activeHousehold == null)
            dismissAllowingStateLoss()
    }

    private fun load(binding: DialogChangesBinding, since: Date) {
        val household = HouseholdRepository.activeHousehold ?: return
        loadJob?.cancel()
        binding.textViewChanges.setText(R.string.changes_loading)
        loadJob = lifecycleScope.launch {
            try {
                val changes = HouseholdRepository.getChangesSince(since, binding.checkBoxOwn.isChecked)
                val names = HouseholdRepository.getMembers(household.id).associate { it.uid to it.name }
                binding.textViewChanges.text = changes.joinToString("\n\n") { change ->
                    val at = change.at?.let { dateTime.format(it) } ?: ""
                    "$at\n${describe(change, names)}"
                }.ifEmpty { getString(R.string.changes_none) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLog.e("household", "Failed to load the changes", e)
                binding.textViewChanges.text = getString(R.string.changes_load_error, e.message)
            }
        }
    }

    private fun describe(change: HouseholdChange, names: Map<String, String>): String {
        val by = names[change.by] ?: getString(R.string.changes_former_member)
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
        return getString(id, by, change.name, change.listName ?: "")
    }

    companion object {
        const val TAG = "ChangesDialog"
        private const val DAY_MILLIS = 24 * 60 * 60 * 1000L

        /**
         * Show the dialog, unless it is shown already
         */
        fun show(fragmentManager: FragmentManager) {
            if (fragmentManager.findFragmentByTag(TAG) == null)
                ChangesDialogFragment().show(fragmentManager, TAG)
        }
    }
}
