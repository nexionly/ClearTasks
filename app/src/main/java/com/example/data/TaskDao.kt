package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM task_lists ORDER BY position ASC, createdAt ASC")
    fun observeTaskLists(): Flow<List<TaskListEntity>>

    @Query("SELECT * FROM task_lists ORDER BY position ASC, createdAt ASC")
    suspend fun getTaskListsSuspend(): List<TaskListEntity>

    @Query("SELECT * FROM task_lists ORDER BY position ASC, createdAt ASC")
    fun getTaskListsBlocking(): List<TaskListEntity>

    @Query("SELECT * FROM task_lists WHERE id = :listId LIMIT 1")
    fun getTaskListByIdBlocking(listId: Long): TaskListEntity?

    @Query("SELECT COUNT(*) FROM task_lists")
    suspend fun getTaskListCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTaskList(taskList: TaskListEntity): Long

    @Update
    suspend fun updateTaskList(taskList: TaskListEntity)

    @Query("DELETE FROM task_lists WHERE id = :listId")
    suspend fun deleteTaskListById(listId: Long)

    @Query("DELETE FROM task_lists")
    suspend fun deleteAllTaskLists()

    @Query("SELECT * FROM tasks ORDER BY position ASC, createdAt DESC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY position ASC, createdAt DESC")
    suspend fun getAllTasksSuspend(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    fun observeTaskById(taskId: Long): Flow<TaskEntity?>

    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    suspend fun getTaskById(taskId: Long): TaskEntity?

    @Query("SELECT * FROM tasks WHERE listId = :listId AND isCompleted = 0 ORDER BY createdAt DESC")
    fun getActiveTasksForListBlocking(listId: Long): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE isStarred = 1 AND isCompleted = 0 ORDER BY starredAt DESC, createdAt DESC")
    fun getActiveStarredTasksBlocking(): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: Long)

    @Query("DELETE FROM tasks WHERE listId = :listId AND isCompleted = 1")
    suspend fun deleteCompletedTasksInList(listId: Long)

    @Query("UPDATE tasks SET isCompleted = :completed, completedAt = :completedAt WHERE id = :taskId")
    suspend fun setTaskCompleted(taskId: Long, completed: Boolean, completedAt: Long?)

    @Query("UPDATE tasks SET isStarred = :starred, starredAt = :starredAt WHERE id = :taskId")
    suspend fun setTaskStarred(taskId: Long, starred: Boolean, starredAt: Long?)

    @Query("UPDATE tasks SET listId = :newListId WHERE id = :taskId")
    suspend fun moveTaskToList(taskId: Long, newListId: Long)
}
