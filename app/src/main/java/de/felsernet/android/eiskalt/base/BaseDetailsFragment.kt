package de.felsernet.android.eiskalt.base

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.addCallback
import androidx.annotation.StringRes
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import de.felsernet.android.eiskalt.R
import de.felsernet.android.eiskalt.common.SharedMessageViewModel
import de.felsernet.android.eiskalt.household.HouseholdRepository
import de.felsernet.android.eiskalt.icon.IconSelectorAdapter
import de.felsernet.android.eiskalt.log.AppLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/**
 * Base fragment for details screens (add/edit) handling common patterns:
 * - Save button handling
 * - Back button callback with save
 */
abstract class BaseDetailsFragment<T: BaseDataClass> : Fragment() {
    // Shared ViewModels survives fragment recreation
    protected val sharedMessageViewModel: SharedMessageViewModel by activityViewModels()
    abstract val viewModel: BaseViewModel<T>
    @get:StringRes
    protected abstract val newObjectTitleRes: Int
    private lateinit var currentObject: T

    // implementations might override ui element variables to prevent auto detection,
    // or modify in setupSpecificGuiElements to prevent initialization
    protected open var buttonSave: Button? = null
    protected open var buttonCancel: Button? = null
    protected open var editTextName: EditText? = null
    protected open var textViewId: TextView? = null
    protected open var recyclerViewIcons: RecyclerView? = null
    protected open var editTextComment: EditText? = null
    protected open var textViewCreatedAt: TextView? = null
    protected open var textViewModifiedAt: TextView? = null
    protected open var textViewModifiedAtLabel: TextView? = null

    protected open val iconFilePrefix: String = ""

    abstract fun getCurrentObject(): T
    abstract fun getSpecificChanges(obj: T)
    abstract fun setupSpecificGuiElements(obj: T)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.keepAboveKeyboard()

        currentObject = getCurrentObject()

        // Set the title
        val title = currentObject.name.ifEmpty { getString(newObjectTitleRes) }
        (activity as? androidx.appcompat.app.AppCompatActivity)?.supportActionBar?.title = title

        // Look for common UI elements if not overridden in derived class
        editTextName = editTextName ?: view.findViewById(R.id.editTextName)
        textViewId = textViewId ?: view.findViewById(R.id.textViewId)
        recyclerViewIcons = recyclerViewIcons ?: view.findViewById(R.id.recyclerViewIcons)
        editTextComment = editTextComment ?: view.findViewById(R.id.editTextComment)
        buttonSave = buttonSave ?: view.findViewById(R.id.buttonSave)
        buttonCancel = buttonCancel ?: view.findViewById(R.id.buttonCancel)
        textViewCreatedAt = textViewCreatedAt ?: view.findViewById(R.id.textViewCreatedAt)
        textViewModifiedAt = textViewModifiedAt ?: view.findViewById(R.id.textViewModifiedAt)
        textViewModifiedAtLabel = textViewModifiedAtLabel ?: view.findViewById(R.id.textViewModifiedAtLabel)

        // let the derived class initialize its ui
        setupSpecificGuiElements(currentObject)

        // initialize ui elements if they are valid
        editTextName?.setText(currentObject.name)
        textViewId?.text = currentObject.id.ifEmpty { getString(R.string.details_new_id) }
        setupIconSelector()
        editTextComment?.setText(currentObject.comment)
        showHistory(currentObject, null)
        loadMemberNames(currentObject)
        buttonSave?.setOnClickListener {
            saveChanges()
            // Navigation is handled after successful save
        }
        // close without saving, e.g. an item opened from a template that is not needed
        buttonCancel?.setOnClickListener {
            findNavController().navigateUp()
        }

        // Back (and the up arrow, see MainActivity) saves like the Save button: the screen is only
        // left after a successful save (navigateBack), so invalid input is not lost and the
        // screen is not left twice
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner) {
            saveChanges()
        }

        // Collect all flows in a single repeatOnLifecycle block
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.navigateBack.collect {
                        findNavController().navigateUp()
                    }
                }
                // collect concurrently so both collectors run
                launch {
                    sharedMessageViewModel.errorMessage.collect { message ->
                        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
                    }
                }
                launch {
                    sharedMessageViewModel.successMessage.collect { message ->
                        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    // Forget the views of the destroyed view: when the fragment comes back (e.g. from the settings)
    // onViewCreated has to look up the new ones, otherwise saving would read the old input
    override fun onDestroyView() {
        super.onDestroyView()
        buttonSave = null
        buttonCancel = null
        editTextName = null
        textViewId = null
        recyclerViewIcons = null
        editTextComment = null
        textViewCreatedAt = null
        textViewModifiedAt = null
        textViewModifiedAtLabel = null
    }

    protected fun formatDate(date: Date): String = DateFormat.getDateInstance(DateFormat.MEDIUM).format(date)

    // names: uid -> name of the household members, null while not loaded (only the dates are shown)
    private fun showHistory(obj: T, names: Map<String, String>?) {
        // objects created before the history existed have no creation date
        textViewCreatedAt?.text = historyText(obj.createdAt, obj.createdBy, names)
            ?: getString(R.string.details_created_unknown)

        val modified = historyText(obj.modifiedAt, obj.modifiedBy, names)
        textViewModifiedAt?.text = modified
        val visibility = if (modified != null) View.VISIBLE else View.GONE
        textViewModifiedAt?.visibility = visibility
        textViewModifiedAtLabel?.visibility = visibility
    }

    private fun historyText(date: Date?, uid: String?, names: Map<String, String>?): String? {
        val dateText = date?.let { formatDate(it) } ?: return null
        if (uid == null || names == null)
            return dateText
        val name = names[uid] ?: getString(R.string.details_history_former_member)
        return getString(R.string.details_history_by, dateText, name)
    }

    // the names are only additional information: without them the dates are still shown
    private fun loadMemberNames(obj: T) {
        val household = HouseholdRepository.activeHousehold ?: return
        if (textViewCreatedAt == null || (obj.createdBy == null && obj.modifiedBy == null))
            return

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val names = HouseholdRepository.getMembers(household.id).associate { it.uid to it.name }
                showHistory(obj, names)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLog.w("db", "Failed to load the household members", e)
            }
        }
    }

    // setup the recyclerView for selecting an item
    protected fun setupIconSelector() {
        if(recyclerViewIcons == null)
            return

        val iconAdapter = IconSelectorAdapter(iconFilePrefix)

        recyclerViewIcons!!.apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
            adapter = iconAdapter
        }

        // Set current selection if an icon is already set
        iconAdapter.setSelectedIcon(currentObject.icon)
    }

    private fun saveChanges() {
        currentObject.name = editTextName?.text.toString().trim()
        currentObject.comment = editTextComment?.text?.toString()?.trim().orEmpty()
        currentObject.icon = (recyclerViewIcons?.adapter as? IconSelectorAdapter)?.getSelectedIcon()

        getSpecificChanges(currentObject)

        // Save via ViewModel (validation handled in ViewModel)
        viewModel.saveObject(currentObject)
    }
}
