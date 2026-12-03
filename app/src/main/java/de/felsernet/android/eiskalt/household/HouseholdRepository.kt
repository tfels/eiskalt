package de.felsernet.android.eiskalt.household

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import de.felsernet.android.eiskalt.base.BaseRepository
import de.felsernet.android.eiskalt.group.GroupRepository
import de.felsernet.android.eiskalt.inventory.ListRepository
import de.felsernet.android.eiskalt.item.DeletedItemRepository
import de.felsernet.android.eiskalt.item.ItemRepository
import de.felsernet.android.eiskalt.log.AppLog
import de.felsernet.android.eiskalt.settings.UserSettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import java.util.Date

/**
 * The households of the signed-in user and the active one (the one the app works with).
 *
 *   households/{hid}                 name, createdBy, ownerId
 *   households/{hid}/members/{uid}   uid, name, lastVisit
 *
 * The households are found with a collection group query on all memberships with uid == own uid
 * (needs the collection group index on members.uid, see firebase/firestore.indexes.json).
 * The active household is only stored locally, so each device can use another one.
 */
object HouseholdRepository {
    private const val TAG = "household"
    private const val COLLECTION_HOUSEHOLDS = "households"
    private const val COLLECTION_MEMBERS = "members"
    private const val COLLECTION_INVITES = "invites"
    private const val COLLECTION_LISTS = "lists"
    private const val COLLECTION_GROUPS = "groups"
    private const val FIELD_HOUSEHOLD_ID = "householdId"
    private const val FIELD_EMAIL = "email"
    private const val FIELD_INVITED_BY = "invitedBy"
    private const val FIELD_INVITED_BY_NAME = "invitedByName"
    private const val FIELD_HOUSEHOLD_NAME = "householdName"
    private const val FIELD_INVITE_ID = "inviteId"
    private const val FIELD_EXPIRES_AT = "expiresAt"

    // The rules allow at most 7 days, checked against the server time:
    // one day less, so the invite is not rejected if the clock of the device is ahead
    private const val INVITE_VALID_DAYS = 6L
    private const val DAY_MILLIS = 24 * 60 * 60 * 1000L
    private const val FIELD_UID = "uid"
    private const val FIELD_NAME = "name"
    private const val FIELD_OWNER_ID = "ownerId"
    private const val FIELD_CREATED_BY = "createdBy"
    private const val FIELD_LAST_VISIT = "lastVisit"

    // the active household, can be observed (e.g. by the screens waiting for it)
    private val _state = MutableStateFlow<HouseholdState>(HouseholdState.Loading)
    val state: StateFlow<HouseholdState> = _state.asStateFlow()

    /** The household the app works with, null if not loaded (yet) or without household */
    val activeHousehold: Household?
        get() = (_state.value as? HouseholdState.Active)?.household

    /** All households of the user from the last load, sorted by name (e.g. to switch between them) */
    var households: List<Household> = emptyList()
        private set

    // the open invites for the signed-in user, loaded after signing in (see MainActivity)
    private val _myInvites = MutableStateFlow<List<Invite>>(emptyList())
    val myInvites: StateFlow<List<Invite>> = _myInvites.asStateFlow()

    /** "Later" in the invite dialog: don't show it on its own again until the next start */
    var invitesPostponed = false

    /** The changes since the last visit to the active household, null until loaded */
    val changesSinceLastVisit: ChangesSinceLastVisit?
        get() = loadedChanges?.takeIf { it.householdId == activeHousehold?.id }
    private var loadedChanges: ChangesSinceLastVisit? = null

    // the household the changes are loaded for (once after it became active)
    private var changesLoadedFor: String? = null

    /**
     * Load the households of the signed-in user, sorted by name
     */
    suspend fun getMyHouseholds(): List<Household> {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
            ?: throw IllegalStateException("No user signed in")

        val memberships = FirebaseFirestore.getInstance()
            .collectionGroup(COLLECTION_MEMBERS)
            .whereEqualTo(FIELD_UID, uid)
            .get(BaseRepository.readSource()).await()
        BaseRepository.readOperations++

        // the membership households/{hid}/members/{uid} has the household as grandparent
        return memberships.documents
            .mapNotNull { it.reference.parent.parent }
            .mapNotNull { householdRef ->
                val snapshot = householdRef.get(BaseRepository.readSource()).await()
                BaseRepository.readOperations++
                // a membership left over in a deleted household (e.g. another member while it was deleted)
                if (snapshot.exists()) parse(snapshot) else null
            }
            .sortedBy { it.name.lowercase() }
    }

    /**
     * Load the households of the signed-in user and choose the active one (see ActiveHousehold),
     * which is remembered locally. The result is provided as state (Active, None, Choose or Error),
     * a failure is logged.
     */
    suspend fun loadActiveHousehold() {
        _state.value = HouseholdState.Loading
        try {
            households = getMyHouseholds()
            val household = ActiveHousehold.choose(households, UserSettingsRepository.getActiveHouseholdId())
            UserSettingsRepository.saveActiveHouseholdId(household?.id)
            _state.value = when {
                household != null -> HouseholdState.Active(household)
                households.isEmpty() -> HouseholdState.None
                else -> HouseholdState.Choose
            }
            AppLog.i(TAG, when {
                household != null -> "Active household: \"${household.name}\""
                households.isEmpty() -> "Not a member of any household"
                else -> "Member of ${households.size} households, the user has to choose one"
            })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLog.e(TAG, "Failed to load the households", e)
            _state.value = HouseholdState.Error(e)
        }
    }

    /**
     * Switch to another household of the user, remembered locally (the screens reload their data)
     */
    fun switchTo(household: Household) {
        UserSettingsRepository.saveActiveHouseholdId(household.id)
        _state.value = HouseholdState.Active(household)
        AppLog.i(TAG, "Switched to household: \"${household.name}\"")
    }

    /**
     * Load the members of a household, sorted by name
     */
    suspend fun getMembers(householdId: String): List<HouseholdMember> {
        val snapshot = householdDocument(householdId).collection(COLLECTION_MEMBERS).get().await()
        BaseRepository.readOperations++
        return snapshot.documents
            .map { HouseholdMember(uid = it.id, name = it.getString(FIELD_NAME) ?: it.id) }
            .sortedBy { it.name.lowercase() }
    }

    /**
     * When the signed-in user last saw the changes in the household, null if never
     */
    suspend fun getLastVisit(householdId: String): Date? {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
            ?: throw IllegalStateException("No user signed in")
        val snapshot = householdDocument(householdId).collection(COLLECTION_MEMBERS).document(uid)
            .get(BaseRepository.readSource()).await()
        BaseRepository.readOperations++
        return snapshot.getDate(FIELD_LAST_VISIT, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    }

    /**
     * Save now (server time) as the last visit of the signed-in user.
     * Not awaited: offline it is written when the device is online again.
     */
    fun saveLastVisit(householdId: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
            ?: throw IllegalStateException("No user signed in")
        householdDocument(householdId).collection(COLLECTION_MEMBERS).document(uid)
            .update(FIELD_LAST_VISIT, FieldValue.serverTimestamp())
            .addOnFailureListener { AppLog.e(TAG, "Failed to save the last visit", it) }
        BaseRepository.writeOperations++
    }

    /**
     * The changes in the active household after the given time, newest first.
     * Based on modifiedAt/modifiedBy, so only the last change of each entry is known.
     * Deleted lists and groups are gone and can't be reported.
     * Reads the lists and groups, and per list its items and recently deleted items.
     */
    suspend fun getChangesSince(since: Date, includeOwn: Boolean = false): List<HouseholdChange> {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
            ?: throw IllegalStateException("No user signed in")
        val changes = mutableListOf<HouseholdChange>()

        fun action(createdAt: Date?) =
            if (createdAt?.after(since) == true) HouseholdChange.Action.CREATED else HouseholdChange.Action.MODIFIED

        val listRepository = ListRepository()
        listRepository.getModifiedSince(since).mapTo(changes) {
            HouseholdChange(HouseholdChange.Kind.LIST, action(it.createdAt), it.name, null, it.modifiedAt, it.modifiedBy)
        }
        GroupRepository.getInstance().getModifiedSince(since).mapTo(changes) {
            HouseholdChange(HouseholdChange.Kind.GROUP, action(it.createdAt), it.name, null, it.modifiedAt, it.modifiedBy)
        }
        for (listInfo in listRepository.getAll()) {
            ItemRepository(listInfo).getModifiedSince(since).mapTo(changes) {
                HouseholdChange(HouseholdChange.Kind.ITEM, action(it.createdAt), it.name, listInfo.name, it.modifiedAt, it.modifiedBy)
            }
            DeletedItemRepository(listInfo).getModifiedSince(since).mapTo(changes) {
                HouseholdChange(HouseholdChange.Kind.ITEM, HouseholdChange.Action.DELETED, it.name, listInfo.name, it.modifiedAt, it.modifiedBy)
            }
        }
        return changes
            .filter { includeOwn || it.by != uid }
            .sortedByDescending { it.at }
    }

    /**
     * Once after a household became active: load the changes by other members since the last visit
     * and save now as the new last visit. Returns null if loaded already or on the first visit.
     * Call it only online: offline the cache may miss changes, and the last visit would only get
     * the server time when synced, so the changes made until then would never be shown.
     */
    suspend fun loadChangesSinceLastVisit(household: Household): ChangesSinceLastVisit? {
        if (changesLoadedFor == household.id)
            return null
        changesLoadedFor = household.id
        try {
            val lastVisit = getLastVisit(household.id)
            val changes = lastVisit?.let { ChangesSinceLastVisit(household.id, it, getChangesSince(it)) }
            saveLastVisit(household.id)
            loadedChanges = changes
            return changes
        } catch (e: Exception) {
            changesLoadedFor = null
            throw e
        }
    }

    /**
     * Rename the active household (every member may do this).
     * The new name is also used in the state and the list of households.
     */
    suspend fun renameActiveHousehold(name: String) {
        val household = activeHousehold ?: throw IllegalStateException("No active household")
        householdDocument(household.id).update(FIELD_NAME, name).await()
        BaseRepository.writeOperations++

        val renamed = household.copy(name = name)
        households = households.map { if (it.id == renamed.id) renamed else it }.sortedBy { it.name.lowercase() }
        _state.value = HouseholdState.Active(renamed)
        AppLog.i(TAG, "Renamed the household to: \"$name\"")
    }

    /**
     * Create a new household with the user as owner and first member, in one batch as required
     * by the rules (only registered users, i.e. members/{uid} exists, may create households).
     * Afterwards the new household is the active one.
     */
    suspend fun createHousehold(name: String) {
        val user = FirebaseAuth.getInstance().currentUser
            ?: throw IllegalStateException("No user signed in")
        val db = FirebaseFirestore.getInstance()

        val household = db.collection(COLLECTION_HOUSEHOLDS).document()
        val batch = db.batch()
        batch.set(household, mapOf(
            FIELD_NAME to name,
            FIELD_CREATED_BY to user.uid,
            FIELD_OWNER_ID to user.uid
        ))
        batch.set(household.collection(COLLECTION_MEMBERS).document(user.uid), mapOf(
            FIELD_UID to user.uid,
            FIELD_NAME to displayName(user)
        ))
        batch.commit().await()
        BaseRepository.writeOperations++
        AppLog.i(TAG, "Created the household \"$name\"")

        // switch to the new household
        UserSettingsRepository.saveActiveHouseholdId(household.id)
        loadActiveHousehold()
    }

    /**
     * Number of members of a household, always counted by the server (fails offline)
     */
    suspend fun countMembers(householdId: String): Int {
        val snapshot = householdDocument(householdId).collection(COLLECTION_MEMBERS)
            .count().get(AggregateSource.SERVER).await()
        BaseRepository.readOperations++
        return snapshot.count.toInt()
    }

    /**
     * Number of lists in the active household (a household is only deleted without lists)
     */
    suspend fun countListsOfActiveHousehold(): Int {
        val household = activeHousehold ?: throw IllegalStateException("No active household")
        val snapshot = householdDocument(household.id).collection(COLLECTION_LISTS)
            .count().get(AggregateSource.SERVER).await()
        BaseRepository.readOperations++
        return snapshot.count.toInt()
    }

    /**
     * Delete the active household, only by the owner as last member and without lists (checked by the
     * caller, the rules can't count). Its groups and open invites are deleted with it, all in one batch
     * with the own membership. Afterwards the households are loaded again (see state).
     */
    suspend fun deleteActiveHousehold() {
        val household = activeHousehold ?: throw IllegalStateException("No active household")
        val uid = FirebaseAuth.getInstance().currentUser?.uid
            ?: throw IllegalStateException("No user signed in")
        val db = FirebaseFirestore.getInstance()
        val householdRef = householdDocument(household.id)

        val groups = householdRef.collection(COLLECTION_GROUPS).get().await()
        BaseRepository.readOperations ++;
        val invites = db.collection(COLLECTION_INVITES).whereEqualTo(FIELD_HOUSEHOLD_ID, household.id).get().await()
        BaseRepository.readOperations ++;

        // the rules check against the state before the batch: the own membership still counts
        val batch = db.batch()
        groups.documents.forEach { batch.delete(it.reference) }
        invites.documents.forEach { batch.delete(it.reference) }
        batch.delete(householdRef.collection(COLLECTION_MEMBERS).document(uid))
        batch.delete(householdRef)
        batch.commit().await()
        BaseRepository.writeOperations++
        AppLog.i(TAG, "Deleted the household \"${household.name}\"")

        loadActiveHousehold()
    }

    /**
     * Leave the active household (not allowed for the owner, who has to hand over the ownership first).
     * Afterwards the households are loaded again: the remaining one, a choice or none (see state).
     */
    suspend fun leaveActiveHousehold() {
        val household = activeHousehold ?: throw IllegalStateException("No active household")
        val uid = FirebaseAuth.getInstance().currentUser?.uid
            ?: throw IllegalStateException("No user signed in")

        householdDocument(household.id).collection(COLLECTION_MEMBERS).document(uid).delete().await()
        BaseRepository.writeOperations++
        AppLog.i(TAG, "Left the household: \"${household.name}\"")
        loadActiveHousehold()
    }

    /**
     * Remove another member from the active household (only the owner may do this)
     */
    suspend fun removeMember(member: HouseholdMember) {
        val household = activeHousehold ?: throw IllegalStateException("No active household")
        householdDocument(household.id).collection(COLLECTION_MEMBERS).document(member.uid).delete().await()
        BaseRepository.writeOperations++
        AppLog.i(TAG, "Removed \"${member.name}\" from the household \"${household.name}\"")
    }

    /**
     * Make another member the owner of the active household (only the owner may do this).
     * The new owner is also used in the state and the list of households.
     */
    suspend fun handOverOwnership(member: HouseholdMember) {
        val household = activeHousehold ?: throw IllegalStateException("No active household")
        householdDocument(household.id).update(FIELD_OWNER_ID, member.uid).await()
        BaseRepository.writeOperations++

        val handedOver = household.copy(ownerId = member.uid)
        households = households.map { if (it.id == handedOver.id) handedOver else it }
        _state.value = HouseholdState.Active(handedOver)
        AppLog.i(TAG, "Made \"${member.name}\" the owner of the household \"${household.name}\"")
    }

    /**
     * Load the invites to a household (open and expired ones), sorted by e-mail address
     */
    suspend fun getInvites(householdId: String): List<Invite> {
        val snapshot = FirebaseFirestore.getInstance().collection(COLLECTION_INVITES)
            .whereEqualTo(FIELD_HOUSEHOLD_ID, householdId)
            .get().await()
        BaseRepository.readOperations++
        return snapshot.documents
            .mapNotNull { parseInvite(it) }
            .sortedBy { it.email }
    }

    /**
     * Delete the expired invites of all households of the user (from the last load), so the
     * e-mail addresses of invited users are not kept longer than needed (see the privacy policy).
     * Done by the app, as a TTL policy in Firestore would need a billing plan.
     * A failure is only logged, the next start tries again.
     */
    suspend fun deleteExpiredInvites() {
        try {
            val db = FirebaseFirestore.getInstance()
            val expired = households.flatMap { getInvites(it.id) }.filter { it.isDueForDeletion() }
            if (expired.isEmpty()) return

            val batch = db.batch()
            expired.forEach { batch.delete(db.collection(COLLECTION_INVITES).document(it.id)) }
            batch.commit().await()
            BaseRepository.writeOperations++
            AppLog.i(TAG, "Deleted ${expired.size} expired invites")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLog.e(TAG, "Failed to delete the expired invites", e)
        }
    }

    /**
     * Load the open (not expired) invites for the signed-in user (by the e-mail address of the account),
     * the one expiring first first
     */
    suspend fun getMyInvites(): List<Invite> {
        val email = FirebaseAuth.getInstance().currentUser?.email?.lowercase() ?: return emptyList()

        val snapshot = FirebaseFirestore.getInstance().collection(COLLECTION_INVITES)
            .whereEqualTo(FIELD_EMAIL, email)
            .get().await()
        BaseRepository.readOperations++
        return snapshot.documents
            .mapNotNull { parseInvite(it) }
            .filter { !it.isExpired() }
            .sortedBy { it.expiresAt }
    }

    /**
     * Load the open invites for the signed-in user into myInvites, a failure is only logged
     */
    suspend fun loadMyInvites() {
        try {
            _myInvites.value = getMyInvites()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLog.e(TAG, "Failed to load the own invites", e)
        }
    }

    /**
     * Join the household of the invite, in one batch as required by the rules: the membership
     * (with the invite id), the invite is used up (deleted) and, for the first household,
     * the user is registered (members/{uid}). Afterwards the new household is the active one.
     */
    suspend fun acceptInvite(invite: Invite) {
        val user = FirebaseAuth.getInstance().currentUser
            ?: throw IllegalStateException("No user signed in")
        val db = FirebaseFirestore.getInstance()

        // the user may read its own registration (and only that one)
        val registration = db.collection(COLLECTION_MEMBERS).document(user.uid)
        val registered = registration.get().await().exists()
        BaseRepository.readOperations++

        val batch = db.batch()
        batch.set(householdDocument(invite.householdId).collection(COLLECTION_MEMBERS).document(user.uid), mapOf(
            FIELD_UID to user.uid,
            FIELD_NAME to displayName(user),
            FIELD_INVITE_ID to invite.id
        ))
        batch.delete(db.collection(COLLECTION_INVITES).document(invite.id))
        if (!registered) {
            batch.set(registration, mapOf(
                FIELD_NAME to displayName(user),
                FIELD_EMAIL to user.email?.lowercase(),
                FIELD_HOUSEHOLD_ID to invite.householdId
            ))
        }
        batch.commit().await()
        BaseRepository.writeOperations++
        AppLog.i(TAG, "Joined the household \"${invite.householdName}\"" + if (registered) "" else " and registered")

        // switch to the new household
        UserSettingsRepository.saveActiveHouseholdId(invite.householdId)
        loadActiveHousehold()
        loadMyInvites()
    }

    /**
     * Decline (delete) an invite for the signed-in user
     */
    suspend fun declineInvite(invite: Invite) {
        FirebaseFirestore.getInstance().collection(COLLECTION_INVITES).document(invite.id).delete().await()
        BaseRepository.writeOperations++
        AppLog.i(TAG, "Declined the invite to the household \"${invite.householdName}\"")
        loadMyInvites()
    }

    /**
     * Invite the user with the e-mail address (checked and normalized, see InviteEmail)
     * to the active household, valid for INVITE_VALID_DAYS.
     * The invited user can't read the household or the inviting user, so their names are
     * part of the invite (the rules check that the household name is the current one).
     * @return the new invite object (e.g. to share it)
     */
    suspend fun createInvite(email: String): Invite {
        val household = activeHousehold ?: throw IllegalStateException("No active household")
        val user = FirebaseAuth.getInstance().currentUser
            ?: throw IllegalStateException("No user signed in")

        val expiresAt = Date(System.currentTimeMillis() + INVITE_VALID_DAYS * DAY_MILLIS)
        val document = FirebaseFirestore.getInstance().collection(COLLECTION_INVITES).add(mapOf(
            FIELD_HOUSEHOLD_ID to household.id,
            FIELD_HOUSEHOLD_NAME to household.name,
            FIELD_EMAIL to email,
            FIELD_INVITED_BY to user.uid,
            FIELD_INVITED_BY_NAME to displayName(user),
            FIELD_EXPIRES_AT to expiresAt
        )).await()
        BaseRepository.writeOperations++
        AppLog.i(TAG, "Invited \"$email\" to the household \"${household.name}\"")
        return Invite(document.id, household.id, email, expiresAt, household.name, displayName(user))
    }

    /**
     * Revoke (delete) an invite
     */
    suspend fun revokeInvite(invite: Invite) {
        FirebaseFirestore.getInstance().collection(COLLECTION_INVITES).document(invite.id).delete().await()
        BaseRepository.writeOperations++
        AppLog.i(TAG, "Revoked the invite for \"${invite.email}\"")
    }

    /**
     * Forget the active household, e.g. after signing out (another user may sign in)
     */
    fun reset() {
        households = emptyList()
        _myInvites.value = emptyList()
        invitesPostponed = false
        loadedChanges = null
        changesLoadedFor = null
        _state.value = HouseholdState.Loading
    }

    // the name of the user shown to others (e.g. in invites): the name of the Google account,
    // or the part of the e-mail address before the @ (at most 100 characters, as in the rules)
    private fun displayName(user: FirebaseUser): String {
        val name = user.displayName?.trim().orEmpty()
            .ifEmpty { user.email?.substringBefore('@').orEmpty() }
            .ifEmpty { user.uid }
        return name.take(100)
    }

    // null for a document without the required fields
    private fun parseInvite(doc: DocumentSnapshot): Invite? {
        return Invite(
            id = doc.id,
            householdId = doc.getString(FIELD_HOUSEHOLD_ID) ?: return null,
            email = doc.getString(FIELD_EMAIL) ?: return null,
            expiresAt = doc.getTimestamp(FIELD_EXPIRES_AT)?.toDate() ?: return null,
            householdName = doc.getString(FIELD_HOUSEHOLD_NAME).orEmpty(),
            invitedByName = doc.getString(FIELD_INVITED_BY_NAME).orEmpty()
        )
    }

    private fun householdDocument(householdId: String) =
        FirebaseFirestore.getInstance().collection(COLLECTION_HOUSEHOLDS).document(householdId)

    private fun parse(snapshot: DocumentSnapshot) = Household(
        id = snapshot.id,
        name = snapshot.getString(FIELD_NAME) ?: "",
        ownerId = snapshot.getString(FIELD_OWNER_ID) ?: ""
    )
}
