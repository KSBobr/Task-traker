package com.example.task_traker.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM spaces")
    fun getAllSpaces(): Flow<List<Space>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpace(space: Space)

    @Update
    suspend fun updateSpace(space: Space)

    @Delete
    suspend fun deleteSpace(space: Space)

    @Query("SELECT * FROM tasks WHERE spaceId = :spaceId")
    fun getTasksBySpace(spaceId: Int): Flow<List<Task>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: Task)

    @Update
    suspend fun updateTask(task: Task)

    @Delete
    suspend fun deleteTask(task: Task)

    @Query("SELECT * FROM tasks WHERE parentId = :parentId")
    suspend fun getSubtasks(parentId: Int): List<Task>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTaskById(id: Int): Task?
}
