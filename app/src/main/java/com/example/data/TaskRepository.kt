package com.example.data

import android.content.Context
import com.example.widget.TasksWidgetUpdater
import kotlinx.coroutines.flow.Flow

class TaskRepository(
    private val context: Context,
    private val taskDao: TaskDao
) {
    val taskLists: Flow<List<TaskListEntity>> = taskDao.observeTaskLists()
    val allTasks: Flow<List<TaskEntity>> = taskDao.observeAllTasks()

    fun observeTaskById(taskId: Long): Flow<TaskEntity?> = taskDao.observeTaskById(taskId)

    suspend fun ensureDefaultListExists(defaultName: String = "My Tasks"): Long {
        val existing = taskDao.getTaskListsSuspend()
        if (existing.isNotEmpty()) {
            return existing.first().id
        }
        val id = taskDao.insertTaskList(
            TaskListEntity(
                name = defaultName,
                position = 0
            )
        )
        TasksWidgetUpdater.notifyAllWidgets(context)
        return id
    }

    suspend fun createTaskList(name: String): Long {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return -1L
        val count = taskDao.getTaskListCount()
        val id = taskDao.insertTaskList(
            TaskListEntity(
                name = trimmed,
                position = count
            )
        )
        TasksWidgetUpdater.notifyAllWidgets(context)
        return id
    }

    suspend fun renameTaskList(list: TaskListEntity, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        taskDao.updateTaskList(list.copy(name = trimmed))
        TasksWidgetUpdater.notifyAllWidgets(context)
    }

    suspend fun updateSortOrder(list: TaskListEntity, sortOrder: TaskSortOrder) {
        taskDao.updateTaskList(list.copy(sortOrder = sortOrder.name))
        TasksWidgetUpdater.notifyAllWidgets(context)
    }

    suspend fun deleteTaskList(listId: Long): Boolean {
        val count = taskDao.getTaskListCount()
        if (count <= 1) return false
        taskDao.deleteTaskListById(listId)
        TasksWidgetUpdater.notifyAllWidgets(context)
        return true
    }

    suspend fun addTask(
        listId: Long,
        title: String,
        details: String = "",
        dueDateMillis: Long? = null,
        isStarred: Boolean = false
    ): Long {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return -1L
        val now = System.currentTimeMillis()
        val id = taskDao.insertTask(
            TaskEntity(
                listId = listId,
                title = trimmed,
                details = details.trim(),
                dueDateMillis = dueDateMillis,
                isStarred = isStarred,
                createdAt = now,
                starredAt = if (isStarred) now else null
            )
        )
        TasksWidgetUpdater.notifyAllWidgets(context)
        return id
    }

    suspend fun updateTask(task: TaskEntity) {
        val trimmed = task.title.trim()
        if (trimmed.isEmpty()) return
        taskDao.updateTask(
            task.copy(
                title = trimmed,
                details = task.details.trim()
            )
        )
        TasksWidgetUpdater.notifyAllWidgets(context)
    }

    suspend fun toggleTaskCompleted(taskId: Long, completed: Boolean) {
        taskDao.setTaskCompleted(
            taskId = taskId,
            completed = completed,
            completedAt = if (completed) System.currentTimeMillis() else null
        )
        TasksWidgetUpdater.notifyAllWidgets(context)
    }

    suspend fun toggleTaskStarred(taskId: Long, starred: Boolean) {
        taskDao.setTaskStarred(
            taskId = taskId,
            starred = starred,
            starredAt = if (starred) System.currentTimeMillis() else null
        )
        TasksWidgetUpdater.notifyAllWidgets(context)
    }

    suspend fun deleteTask(taskId: Long) {
        taskDao.deleteTaskById(taskId)
        TasksWidgetUpdater.notifyAllWidgets(context)
    }

    suspend fun deleteCompletedTasks(listId: Long) {
        taskDao.deleteCompletedTasksInList(listId)
        TasksWidgetUpdater.notifyAllWidgets(context)
    }
}
