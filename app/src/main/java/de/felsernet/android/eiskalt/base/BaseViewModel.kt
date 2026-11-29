package de.felsernet.android.eiskalt.base

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestoreException
import de.felsernet.android.eiskalt.household.HouseholdRepository
import de.felsernet.android.eiskalt.common.SharedMessageViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Base ViewModel class providing common state management for entities.
 * Handles StateFlow for list data and SharedFlow for navigation events.
 * AndroidViewModel, so the strings can be taken from the resources.
 *
 * @param T The data type this ViewModel manages, must implement BaseDataClass
 */
abstract class BaseViewModel<T : BaseDataClass>(application: Application) : AndroidViewModel(application) {

    // StateFlow for the list of entities (reactive UI updates)
    protected val _list = MutableStateFlow<List<T>>(emptyList())
    val list = _list.asStateFlow()

    // StateFlow for the display list (includes grouping/headers if needed)
    protected val _displayList = MutableStateFlow<List<DisplayItem<T>>>(emptyList())
    val displayList = _displayList.asStateFlow()

    // SharedFlow for one-time events
    protected val _navigateBack = MutableSharedFlow<Unit>()
    val navigateBack = _navigateBack.asSharedFlow()
    protected val _dataLoaded = MutableSharedFlow<Unit>()
    val dataLoaded = _dataLoaded.asSharedFlow()

    // true while loadData() is running
    protected val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    protected lateinit var sharedMessageViewModel: SharedMessageViewModel
    protected abstract val repository: BaseRepository<T>
    protected abstract val messages: Messages

    /**
     * The messages of the database operations of a data type, as complete sentences
     * (assembling them from the type name can't be translated, e.g. the German genders).
     * %1$s = name of the object, %2$s = error (loadError: %1$s = error)
     */
    data class Messages(
        @param:StringRes val loadError: Int,
        @param:StringRes val nameEmpty: Int,
        @param:StringRes val saveError: Int,
        @param:StringRes val deleteDone: Int,
        @param:StringRes val deleteError: Int,
    )

    /**
     * Get a (formatted) string from the resources
     */
    protected fun getString(@StringRes resId: Int, vararg formatArgs: Any?): String {
        return getApplication<Application>().getString(resId, *formatArgs)
    }

    /**
     * The data of the active household can't be accessed anymore, e.g. the user was removed from it
     * while the app was running: load the households again, the screens then show the new state
     * (no household, a choice or the remaining household)
     */
    protected fun reloadHouseholdIfAccessDenied(e: Exception) {
        if (e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED)
            viewModelScope.launch { HouseholdRepository.loadActiveHousehold() }
    }

    /**
     * Initialize the ViewModel with required dependencies
     */
    open fun initialize(sharedMessageViewModel: SharedMessageViewModel) {
        this.sharedMessageViewModel = sharedMessageViewModel
    }

    /**
     * Rebuild the display list from the raw list.
     * Default implementation just wraps each item in a DisplayItem.Content.
     * Subclasses can override this to implement grouping.
     */
    protected open fun rebuildDisplayList() {
        _displayList.value = _list.value.map { DisplayItem.Content(it) }
    }

    /**
     * Load list of objects from DB
     */
    open fun loadData() {
        _isLoading.value = true
        viewModelScope.launch {
            try {
                _list.value = repository.getAll().sortedByName()
                rebuildDisplayList()
                _dataLoaded.emit(Unit)
            } catch (e: FirebaseFirestoreException) {
                sharedMessageViewModel.showErrorMessage("db", getString(messages.loadError, e.message), e)
                reloadHouseholdIfAccessDenied(e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Forget the loaded data, e.g. when a shared ViewModel is used for another list next time,
     * so the old content is not shown until the new one is loaded
     */
    fun clearData() {
        _list.value = emptyList()
        _displayList.value = emptyList()
    }

    /**
     * Get an object from the list by id
     */
    fun getById(id: String) : T? {
        return _list.value.find { it.id == id }
    }

    /**
     * Remove an object from the list immediately for UI feedback (e.g. swipe to delete)
     */
    fun deleteFromList(obj: T) {
        _list.value = _list.value.deleteById(obj)
        rebuildDisplayList()
    }

    /**
     * Restore an object to the list (e.g. after UNDO)
     */
    fun undoDeleteFromList(obj: T) : Boolean {
        if (!_list.value.any { it.id == obj.id }) {
            _list.value = _list.value.insertSorted(obj)
            rebuildDisplayList()
            return true
        }
        return false
    }

    /**
     * Save the given object to DB
     */
    fun saveObject(obj: T) {
        if (obj.name.isBlank()) {
            sharedMessageViewModel.showErrorMessage("input", getString(messages.nameEmpty))
            return
        }

        viewModelScope.launch {
            try {
                if (obj.id.isNotEmpty()) {
                    repository.update(obj)
                    _list.value = _list.value.replaceSorted(obj)
                } else {
                    repository.save(obj)
                    _list.value = _list.value.insertSorted(obj)
                    onCreated(obj)
                }
                onSaved(obj)
                rebuildDisplayList()

                _navigateBack.emit(Unit)
            } catch (e: Exception) {
                sharedMessageViewModel.showErrorMessage("db", getString(messages.saveError, obj.name, e.message), e)
                reloadHouseholdIfAccessDenied(e)
            }
        }
    }

    /**
     * Delete an object from the DB
     * Override _deleteFunc if you need to change behaviour
     */
    fun deleteFromDb(obj: T) {
        viewModelScope.launch {
            try {
                when (val result = _deleteFunc(obj)) {
                    is DeleteResult.Ok -> {
                        onDeleted(obj)
                        sharedMessageViewModel.showSuccessMessage("db", getString(messages.deleteDone, obj.name))
                    }
                    is DeleteResult.Error -> {
                        sharedMessageViewModel.showErrorMessage("db", result.message)
                        undoDeleteFromList(obj)
                    }
                }
            } catch (e: Exception) {
                sharedMessageViewModel.showErrorMessage("db", getString(messages.deleteError, obj.name, e.message), e)
                undoDeleteFromList(obj)
                reloadHouseholdIfAccessDenied(e)
            }
        }
    }

    /**
     * Called after a new object was saved to the DB
     */
    protected open fun onCreated(obj: T) {}

    /**
     * Called after a new or changed object was saved to the DB
     */
    protected open fun onSaved(obj: T) {}

    /**
     * Called after an object was deleted from the DB (e.g. to remember it)
     */
    protected open fun onDeleted(obj: T) {}

    sealed class DeleteResult {
        object Ok : DeleteResult()
        data class Error(val message: String) : DeleteResult()
    }

    @Suppress("FunctionName")
    protected open suspend fun _deleteFunc(obj: T): DeleteResult {
        repository.delete(obj.id, obj.name)
        return DeleteResult.Ok
    }

}
