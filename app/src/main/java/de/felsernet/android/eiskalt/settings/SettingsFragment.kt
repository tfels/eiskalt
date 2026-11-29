package de.felsernet.android.eiskalt.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.addCallback
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import de.felsernet.android.eiskalt.R
import de.felsernet.android.eiskalt.databinding.FragmentSettingsBinding

/**
 * A simple [Fragment] subclass as the settings destination in the navigation.
 */
class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null

    // This property is only valid between onCreateView and
    // onDestroyView.
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Show the current settings (from the local cache)
        val settings = UserSettingsRepository.getCachedSettings()
        binding.switchSyncLastViewedList.isChecked = settings.syncLastViewedList
        setupItemCardStyleDropdown(UserSettingsRepository.getItemCardStyle())

        binding.buttonSave.setOnClickListener { saveAndClose() }

        // Back (and the up arrow, see MainActivity) saves like the details screens do
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner) { saveAndClose() }

        binding.buttonCancel.setOnClickListener {
            findNavController().navigateUp()
        }
    }

    private fun saveAndClose() {
        val userSettings = UserSettingsRepository.UserSettings(
            syncLastViewedList = binding.switchSyncLastViewedList.isChecked
        )
        UserSettingsRepository.saveSettings(userSettings)
        UserSettingsRepository.saveItemCardStyle(selectedItemCardStyle())
        findNavController().navigateUp()
    }

    // the text shown in the dropdown for each ItemCardStyle
    private fun labelOf(style: ItemCardStyle) = getString(when (style) {
        ItemCardStyle.ONE_LINE -> R.string.settings_item_card_style_one_line
        ItemCardStyle.TWO_LINES -> R.string.settings_item_card_style_two_lines
    })

    // filter = false: otherwise the dropdown would only offer the entries matching the shown text
    private fun setupItemCardStyleDropdown(current: ItemCardStyle) {
        binding.dropdownItemCardStyle.setSimpleItems(ItemCardStyle.entries.map { labelOf(it) }.toTypedArray())
        binding.dropdownItemCardStyle.setText(labelOf(current), false)
    }

    // read from the shown text, so it is also correct after the screen was recreated (e.g. rotation)
    private fun selectedItemCardStyle() =
        ItemCardStyle.entries.firstOrNull { labelOf(it) == binding.dropdownItemCardStyle.text.toString() }
            ?: ItemCardStyle.DEFAULT

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
