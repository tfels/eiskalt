package de.felsernet.android.eiskalt.item

import com.google.firebase.firestore.ServerTimestamp
import de.felsernet.android.eiskalt.base.BaseDataClass
import de.felsernet.android.eiskalt.base.IconInfo
import java.io.Serializable
import java.util.Date

data class Item(
    override var name: String,
    var brand: String = "",     // optional
    var variant: String = "",   // optional, e.g. flavour or colour
    var quantity: Int = 1,
    var groupId: String? = null,
    override var icon: IconInfo? = null,
    override var comment: String = "",
    var storedAt: Date? = Date(),   // when the item was stored (e.g. frozen), set by the user, today for a new item

    // metadata, set by BaseRepository when saving
    override var id: String = "",
    override var createdAt: Date? = Date(),
    override var createdBy: String? = null,  // uid of the creator
    @get:ServerTimestamp                     // null is written as the server time
    override var modifiedAt: Date? = null,
    override var modifiedBy: String? = null,
    var deletedAt: Date? = null     // only set in lists/<id>/deleted (recently deleted items)
) : Serializable, BaseDataClass {

    // used by Firestore: items saved before a field existed have none (null)
    constructor() : this("", "", "", 0, null, null, "", null, "", null, null, null, null, null)

    /** A new item with the data of this one (copy or template), it gets its own history */
    fun asNewItem() = copy(
        id = "",
        storedAt = Date(),
        createdAt = Date(),
        createdBy = null,
        modifiedAt = null,
        modifiedBy = null,
        deletedAt = null
    )
}
