package de.felsernet.android.eiskalt.item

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

    // metadata
    override var id: String = "",
    var createdAt: Date? = Date(),  // a new item is created today, can be changed by the user
    var deletedAt: Date? = null     // only set in lists/<id>/deleted (recently deleted items)
) : Serializable, BaseDataClass {

    // used by Firestore: items saved before the creation date existed have none (null)
    constructor() : this("", "", "", 0, null, null, "", "", null, null)
}
