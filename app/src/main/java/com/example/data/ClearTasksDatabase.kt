package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [TaskListEntity::class, TaskEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ClearTasksDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao

    companion object {
        @Volatile
        private var INSTANCE: ClearTasksDatabase? = null

        fun getInstance(context: Context): ClearTasksDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ClearTasksDatabase::class.java,
                    "clear_tasks_db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
