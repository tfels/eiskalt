package de.felsernet.android.eiskalt.inventory

import com.google.firebase.firestore.ServerTimestamp
import de.felsernet.android.eiskalt.base.BaseDataClass
import de.felsernet.android.eiskalt.base.IconInfo
import java.io.Serializable
import java.util.Date

data class ListInfo(
    override var name: String,
    override var id: String = "",
    override var icon: IconInfo? = null,
    var itemCount: Int,
    override var comment: String = "",

    // metadata, set by BaseRepository when saving
    override var createdAt: Date? = Date(),
    override var createdBy: String? = null,
    @get:ServerTimestamp
    override var modifiedAt: Date? = null,
    override var modifiedBy: String? = null
) : Serializable, BaseDataClass {

    // used by Firestore: lists saved before the metadata existed have none (null)
    constructor() : this("", "", null, 0, "", null, null, null, null)
}
