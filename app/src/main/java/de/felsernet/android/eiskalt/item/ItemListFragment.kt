package de.felsernet.android.eiskalt.item

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.ListAdapter
import de.felsernet.android.eiskalt.R
import de.felsernet.android.eiskalt.base.BaseListFragment
import de.felsernet.android.eiskalt.base.BaseViewHolder
import de.felsernet.android.eiskalt.base.DisplayItem
import de.felsernet.android.eiskalt.databinding.FragmentItemListBinding
import java.util.Date

/**
 * Fragment displaying the list of items in a shopping list.
 * Uses ViewModel with Flows for reactive data management.
 */
class ItemListFragment : BaseListFragment<Item>() {

    private var _binding: FragmentItemListBinding? = null

    // This property is only valid between onCreateView and
    // onDestroyView.
    private val binding get() = _binding!!
    override val deleteMessageRes = R.string.item_deleted
    override val adapterLayoutId: Int = R.layout.item_row
    override val adapterViewHolderFactory = { view: View ->
        ItemViewHolder(view, ::onClickObject) { item -> showItemMenu(view, item) }
    }

    // Shared ViewModel for items (survives fragment recreation)
    override val viewModel: ItemViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentItemListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun createAdapter(): ListAdapter<DisplayItem<Item>, BaseViewHolder<Item>> {
        val headerViewHolderFactory = { view: View ->
            ItemHeaderViewHolder(view) { group -> viewModel.toggleGroupExpansion(group.id) }
        }

        return GroupedListAdapter(
            adapterLayoutId,
            adapterViewHolderFactory,
            R.layout.item_header_row,
            headerViewHolderFactory
        )
    }

    override fun initializeViewModel() {
        // Use SafeArgs to get the listName argument
        val args = ItemListFragmentArgs.fromBundle(requireArguments())
        val listInfo = args.listInfo

        // Call the ItemViewModel-specific initialize method with ListInfo
        viewModel.initialize(sharedMessageViewModel, listInfo)
    }

    override fun onClickAdd() {
        // Pass null item for new item creation
        val action = ItemListFragmentDirections.actionItemListFragmentToItemDetailsFragment(null)
        findNavController().navigate(action)
    }

    // edit the item, a recently deleted one (template) opens as a new item
    fun onClickObject(item: Item) {
        if (item.deletedAt != null)
            openDetails(item.copy(id = "", quantity = 1, createdAt = Date(), storedAt = Date(), deletedAt = null))
        else
            openDetails(item)
    }

    private fun openDetails(item: Item) {
        val action = ItemListFragmentDirections.actionItemListFragmentToItemDetailsFragment(item)
        findNavController().navigate(action)
    }

    // long click on an item: menu with further actions
    private fun showItemMenu(anchor: View, item: Item): Boolean {
        PopupMenu(requireContext(), anchor).apply {
            menu.add(R.string.item_copy)
            setOnMenuItemClickListener { copyItem(item); true }
            show()
        }
        return true
    }

    // open the details with a copy of the item, saving it creates a new item
    private fun copyItem(item: Item) {
        val copy = item.copy(
            id = "",
            createdAt = Date(),
            storedAt = Date(),
            deletedAt = null
        )
        openDetails(copy)
    }

    override fun onDestroy() {
        // The ViewModel is shared by all lists: don't show this list when the next one is opened
        // (not called when only the item details are opened, this fragment stays on the back stack then)
        viewModel.clearData()
        super.onDestroy()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
