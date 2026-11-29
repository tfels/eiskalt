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
import java.text.NumberFormat

/**
 * This represents a row of an item.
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
    private val textViewQuantity: TextView = itemView.findViewById(R.id.textViewQuantity)
    private val greyFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })

    override fun bind(obj: Item) {
        super.bind(obj)
        textViewName.text = displayText(obj)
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

    // all item fields in one line, e.g. "Brand Product Variant", empty fields are left out
    private fun displayText(item: Item): String {
        val text = listOf(item.brand, item.name, item.variant).filter { it.isNotBlank() }.joinToString(" ")
        return text
    }
}
