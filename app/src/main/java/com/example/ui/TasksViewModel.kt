package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.TaskEntity
import com.example.data.TaskListEntity
import com.example.data.TaskRepository
import com.example.data.TaskSortOrder
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SelectedTab {
    data object Starred : SelectedTab
    data class UserList(val listId: Long) : SelectedTab
}

sealed interface SnackbarMessage {
    data class TaskCompleted(val taskId: Long) : SnackbarMessage
    data class TaskDeleted(val task: TaskEntity) : SnackbarMessage
    data object CompletedCleared : SnackbarMessage
}

data class QuickAddRequest(
    val defaultListId: Long,
    val defaultStarred: Boolean = false
)

data class TasksUiState(
    val isLoading: Boolean = true,
    val taskLists: List<TaskListEntity> = emptyList(),
    val selectedTab: SelectedTab = SelectedTab.Starred,
    val allTasks: List<TaskEntity> = emptyList(),
    val activeTasks: List<TaskEntity> = emptyList(),
    val completedTasks: List<TaskEntity> = emptyList(),
    val listNameById: Map<Long, String> = emptyMap(),
    val isCompletedExpanded: Boolean = false,
    val editingTask: TaskEntity? = null,
    val quickAddRequest: QuickAddRequest? = null
) {
    val currentList: TaskListEntity?
        get() = when (val tab = selectedTab) {
            is SelectedTab.UserList -> taskLists.firstOrNull { it.id == tab.listId }
            SelectedTab.Starred -> null
        }

    val canDeleteCurrentList: Boolean
        get() = currentList != null && taskLists.size > 1
}

class TasksViewModel(
    private val repository: TaskRepository
) : ViewModel() {

    private val _selectedTab = MutableStateFlow<SelectedTab?>(null)
    private val _isCompletedExpanded = MutableStateFlow(false)
    private val _editingTaskId = MutableStateFlow<Long?>(null)
    private val _quickAddRequest = MutableStateFlow<QuickAddRequest?>(null)

    private val _snackbarMessages = MutableSharedFlow<SnackbarMessage>(extraBufferCapacity = 4)
    val snackbarMessages: SharedFlow<SnackbarMessage> = _snackbarMessages.asSharedFlow()

    init {
        viewModelScope.launch {
            val defaultListId = repository.ensureDefaultListExists()
            if (_selectedTab.value == null) {
                _selectedTab.value = SelectedTab.UserList(defaultListId)
            }
        }
    }

    private data class NavigationState(
        val selectedTab: SelectedTab?,
        val isCompletedExpanded: Boolean,
        val editingTaskId: Long?,
        val quickAddRequest: QuickAddRequest?
    )

    private val navStateFlow = combine(
        _selectedTab,
        _isCompletedExpanded,
        _editingTaskId,
        _quickAddRequest
    ) { tab, expanded, editingId, quickAdd ->
        NavigationState(tab, expanded, editingId, quickAdd)
    }

    val uiState: StateFlow<TasksUiState> = combine(
        repository.taskLists,
        repository.allTasks,
        navStateFlow
    ) { lists, allTasks, nav ->
        val resolvedTab: SelectedTab = when (val tab = nav.selectedTab) {
            null -> lists.firstOrNull()?.let { SelectedTab.UserList(it.id) } ?: SelectedTab.Starred
            SelectedTab.Starred -> SelectedTab.Starred
            is SelectedTab.UserList -> {
                if (lists.any { it.id == tab.listId }) {
                    tab
                } else {
                    lists.firstOrNull()?.let { SelectedTab.UserList(it.id) } ?: SelectedTab.Starred
                }
            }
        }

        val currentList = (resolvedTab as? SelectedTab.UserList)?.let { tab ->
            lists.firstOrNull { it.id == tab.listId }
        }

        val filtered = when (resolvedTab) {
            SelectedTab.Starred -> allTasks.filter { it.isStarred }
            is SelectedTab.UserList -> allTasks.filter { it.listId == resolvedTab.listId }
        }

        val activeRaw = filtered.filter { !it.isCompleted }
        val completedRaw = filtered.filter { it.isCompleted }
            .sortedByDescending { it.completedAt ?: it.createdAt }

        val activeSorted = sortActiveTasks(
            tasks = activeRaw,
            sortOrder = if (resolvedTab is SelectedTab.Starred) {
                TaskSortOrder.STARRED
            } else {
                currentList?.sortOrderEnum ?: TaskSortOrder.MY_ORDER
            }
        )

        val editingTask = nav.editingTaskId?.let { id ->
            allTasks.firstOrNull { it.id == id }
        }

        TasksUiState(
            isLoading = false,
            taskLists = lists,
            selectedTab = resolvedTab,
            allTasks = allTasks,
            activeTasks = activeSorted,
            completedTasks = completedRaw,
            listNameById = lists.associate { it.id to it.name },
            isCompletedExpanded = nav.isCompletedExpanded,
            editingTask = editingTask,
            quickAddRequest = nav.quickAddRequest
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = TasksUiState(isLoading = true)
    )

    private fun sortActiveTasks(
        tasks: List<TaskEntity>,
        sortOrder: TaskSortOrder
    ): List<TaskEntity> {
        return when (sortOrder) {
            TaskSortOrder.MY_ORDER -> tasks.sortedByDescending { it.createdAt }
            TaskSortOrder.DATE -> tasks.sortedWith(
                compareBy<TaskEntity> { it.dueDateMillis == null }
                    .thenBy { it.dueDateMillis ?: Long.MAX_VALUE }
                    .thenByDescending { it.createdAt }
            )
            TaskSortOrder.STARRED -> tasks.sortedWith(
                compareByDescending<TaskEntity> { it.isStarred }
                    .thenByDescending { it.starredAt ?: 0L }
                    .thenByDescending { it.createdAt }
            )
        }
    }

    fun selectTab(tab: SelectedTab) {
        _selectedTab.value = tab
        _isCompletedExpanded.value = false
    }

    fun toggleCompletedSection() {
        _isCompletedExpanded.value = !_isCompletedExpanded.value
    }

    fun openTaskDetail(taskId: Long) {
        _editingTaskId.value = taskId
    }

    fun closeTaskDetail() {
        _editingTaskId.value = null
    }

    fun openQuickAdd(preferredListId: Long? = null) {
        viewModelScope.launch {
            val defaultId = preferredListId
                ?: (uiState.value.selectedTab as? SelectedTab.UserList)?.listId
                ?: uiState.value.taskLists.firstOrNull()?.id
                ?: repository.ensureDefaultListExists()
            val defaultStarred = preferredListId == null && uiState.value.selectedTab is SelectedTab.Starred
            _quickAddRequest.value = QuickAddRequest(
                defaultListId = defaultId,
                defaultStarred = defaultStarred
            )
        }
    }

    fun dismissQuickAdd() {
        _quickAddRequest.value = null
    }

    fun handleWidgetLaunch(
        openQuickAdd: Boolean,
        listId: Long?,
        taskId: Long?
    ) {
        viewModelScope.launch {
            val defaultListId = repository.ensureDefaultListExists()
            when {
                taskId != null && taskId > 0L -> {
                    if (listId != null && listId > 0L) {
                        _selectedTab.value = SelectedTab.UserList(listId)
                    }
                    _editingTaskId.value = taskId
                }
                openQuickAdd -> {
                    val targetListId = if (listId != null && listId > 0L) listId else defaultListId
                    _selectedTab.value = if (listId == -1L) {
                        SelectedTab.Starred
                    } else {
                        SelectedTab.UserList(targetListId)
                    }
                    _quickAddRequest.value = QuickAddRequest(
                        defaultListId = targetListId,
                        defaultStarred = listId == -1L
                    )
                }
                listId != null -> {
                    _selectedTab.value = if (listId == -1L) {
                        SelectedTab.Starred
                    } else {
                        SelectedTab.UserList(listId)
                    }
                }
            }
        }
    }

    fun createList(name: String) {
        viewModelScope.launch {
            val newId = repository.createTaskList(name)
            if (newId > 0L) {
                _selectedTab.value = SelectedTab.UserList(newId)
                _isCompletedExpanded.value = false
            }
        }
    }

    fun renameCurrentList(newName: String) {
        val current = uiState.value.currentList ?: return
        viewModelScope.launch {
            repository.renameTaskList(current, newName)
        }
    }

    fun updateCurrentListSortOrder(sortOrder: TaskSortOrder) {
        val current = uiState.value.currentList ?: return
        viewModelScope.launch {
            repository.updateSortOrder(current, sortOrder)
        }
    }

    fun deleteCurrentList() {
        val current = uiState.value.currentList ?: return
        viewModelScope.launch {
            val remaining = uiState.value.taskLists.firstOrNull { it.id != current.id }
            val deleted = repository.deleteTaskList(current.id)
            if (deleted && remaining != null) {
                _selectedTab.value = SelectedTab.UserList(remaining.id)
            }
        }
    }

    fun deleteCompletedInCurrentList() {
        val current = uiState.value.currentList ?: return
        viewModelScope.launch {
            repository.deleteCompletedTasks(current.id)
            _isCompletedExpanded.value = false
            _snackbarMessages.tryEmit(SnackbarMessage.CompletedCleared)
        }
    }

    fun addTask(
        listId: Long,
        title: String,
        details: String,
        dueDateMillis: Long?,
        isStarred: Boolean
    ) {
        viewModelScope.launch {
            val id = repository.addTask(
                listId = listId,
                title = title,
                details = details,
                dueDateMillis = dueDateMillis,
                isStarred = isStarred
            )
            if (id > 0L) {
                _quickAddRequest.value = null
            }
        }
    }

    fun toggleTaskCompleted(task: TaskEntity) {
        val nextCompleted = !task.isCompleted
        viewModelScope.launch {
            repository.toggleTaskCompleted(task.id, nextCompleted)
            if (nextCompleted) {
                _snackbarMessages.tryEmit(SnackbarMessage.TaskCompleted(task.id))
            }
        }
    }

    fun undoTaskCompleted(taskId: Long) {
        viewModelScope.launch {
            repository.toggleTaskCompleted(taskId, false)
        }
    }

    fun toggleTaskStarred(task: TaskEntity) {
        viewModelScope.launch {
            repository.toggleTaskStarred(task.id, !task.isStarred)
        }
    }

    fun updateTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.updateTask(task)
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            if (_editingTaskId.value == task.id) {
                _editingTaskId.value = null
            }
            repository.deleteTask(task.id)
            _snackbarMessages.tryEmit(SnackbarMessage.TaskDeleted(task))
        }
    }

    fun restoreDeletedTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.addTask(
                listId = task.listId,
                title = task.title,
                details = task.details,
                dueDateMillis = task.dueDateMillis,
                isStarred = task.isStarred
            )
        }
    }

    class Factory(private val repository: TaskRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TasksViewModel(repository) as T
        }
    }
}
