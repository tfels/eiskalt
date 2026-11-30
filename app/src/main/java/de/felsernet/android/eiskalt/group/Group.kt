package de.felsernet.android.eiskalt.group

import com.google.firebase.firestore.ServerTimestamp
import de.felsernet.android.eiskalt.base.BaseDataClass
import de.felsernet.android.eiskalt.base.IconInfo
import java.io.Serializable
import java.util.Date

data class Group(
    override var name: String,
    override var id: String = "",
    override var icon: IconInfo? = null,
    override var comment: String = "",

    // metadata, set by BaseRepository when saving
    override var createdAt: Date? = Date(),
    override var createdBy: String? = null,
    @get:ServerTimestamp
    override var modifiedAt: Date? = null,
    override var modifiedBy: String? = null
) : Serializable, BaseDataClass {

    // used by Firestore: groups saved before the metadata existed have none (null)
    constructor() : this("", "", null, "", null, null, null, null)
}
