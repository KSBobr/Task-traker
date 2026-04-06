package com.example.task_traker.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = Space::class,
            parentColumns = ["id"],
            childColumns = ["spaceId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Task::class,
            parentColumns = ["id"],
            childColumns = ["parentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("spaceId"), Index("parentId")]
)
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val spaceId: Int,
    val title: String,
    val isCompleted: Boolean = false,
    val parentId: Int? = null
)
