package com.example.task_traker.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [Space::class, Task::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
}
