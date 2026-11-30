package de.felsernet.android.eiskalt.item

import com.google.firebase.auth.FirebaseAuth
import de.felsernet.android.eiskalt.base.BaseRepository
import de.felsernet.android.eiskalt.inventory.ListInfo
import java.util.Date

class ItemRepository(private val listInfo: ListInfo) : BaseRepository<Item>("lists/${listInfo.id}/items", Item::class.java) {

    override suspend fun save(obj: Item) {
        val toWrite = stamped(obj, isNew = obj.id.isBlank())
        super.save(toWrite)
        obj.id = toWrite.id
    }

    override suspend fun update(obj: Item) {
        super.update(stamped(obj, isNew = false))
    }

    /**
     * Sets who created and changed the item. The given item gets the device time as change time
     * (shown until the server time is read), the returned copy for writing gets null (the server time).
     */
    private fun stamped(obj: Item, isNew: Boolean): Item {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
            ?: throw IllegalStateException("No user signed in")

        if (isNew) {
            obj.createdAt = Date()
            obj.createdBy = uid
        }
        obj.modifiedAt = Date()
        obj.modifiedBy = uid
        return obj.copy(modifiedAt = null)
    }
}
