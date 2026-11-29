package de.felsernet.android.eiskalt.item

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.view.children
import de.felsernet.android.eiskalt.R
import de.felsernet.android.eiskalt.base.BaseViewHolder
import de.felsernet.android.eiskalt.settings.ItemCardStyle
import de.felsernet.android.eiskalt.settings.UserSettingsRepository
import java.text.NumberFormat

/**
 * This represents a row of an item, shown in the ItemCardStyle chosen by the user.
 * Recently deleted items:
 * - are detectable by the value `deletedAt` being set
 * - are templates for new items
 * - are shown grey and can't be swiped away
 * - show no quantity (a new item from a template starts with 1)
 */
class ItemViewHolder(itemView: View,
                     onClick: (item: Item) -> Unit,
                     onLongClick: (item: Item) -> Boolean
) : BaseViewHolder<Item>(itemView, onClick, onLongClick) {

    private var isTemplate = false
    private val imageViewIcon: ImageView = itemView.findViewById(R.id.imageViewIcon)
    private val textViewName: TextView = itemView.findViewById(R.id.textViewName)
    private val textViewDetails: TextView = itemView.findViewById(R.id.textViewDetails)
    private val textViewQuantity: TextView = itemView.findViewById(R.id.textViewQuantity)
    private val greyFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })

    override fun bind(obj: Item) {
        super.bind(obj)
        bindText(obj, UserSettingsRepository.getItemCardStyle())
        isTemplate = obj.deletedAt != null
        textViewQuantity.text = NumberFormat.getIntegerInstance().format(obj.quantity)
        textViewQuantity.visibility = if (isTemplate) View.GONE else View.VISIBLE

        // not on the row itself: its alpha is used by the RecyclerView animations (fade in when unfolded)
        val alpha = if (isTemplate) 0.5f else 1f
        (itemView as ViewGroup).children.forEach { it.alpha = alpha }

        // the views are reused, so always set both states
        if (isTemplate) {
            imageViewIcon.colorFilter = greyFilter
        } else {
            imageViewIcon.clearColorFilter()
        }
    }

    override fun isSwipeAllowed(): Boolean = !isTemplate

    // empty fields are left out
    private fun bindText(item: Item, style: ItemCardStyle) {
        val details = when (style) {
            ItemCardStyle.ONE_LINE -> {
                textViewName.text = joinFields(" ", item.brand, item.name, item.variant)
                ""
            }
            ItemCardStyle.TWO_LINES -> {
                textViewName.text = item.name
                joinFields(" · ", item.brand, item.variant)
            }
        }
        textViewDetails.text = details
        textViewDetails.visibility = if (details.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun joinFields(separator: String, vararg fields: String) =
        fields.filter { it.isNotBlank() }.joinToString(separator)
}
