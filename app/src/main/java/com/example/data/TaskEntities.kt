package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class TaskSortOrder {
    MY_ORDER,
    DATE,
    STARRED
}

@Entity(tableName = "task_lists")
data class TaskListEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val sortOrder: String = TaskSortOrder.MY_ORDER.name,
    val position: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
) {
    val sortOrderEnum: TaskSortOrder
        get() = TaskSortOrder.entries.firstOrNull { it.name == sortOrder } ?: TaskSortOrder.MY_ORDER
}

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = TaskListEntity::class,
            parentColumns = ["id"],
            childColumns = ["listId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["listId"])]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val listId: Long,
    val title: String,
    val details: String = "",
    val isCompleted: Boolean = false,
    val isStarred: Boolean = false,
    val dueDateMillis: Long? = null,
    val position: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val starredAt: Long? = null
)
