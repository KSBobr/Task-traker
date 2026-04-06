package com.example.task_traker.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.task_traker.data.Space
import com.example.task_traker.data.Task
import com.example.task_traker.data.TaskDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class TaskViewModel(private val taskDao: TaskDao) : ViewModel() {

    val allSpaces: Flow<List<Space>> = taskDao.getAllSpaces()

    fun getTasksBySpace(spaceId: Int): Flow<List<Task>> = taskDao.getTasksBySpace(spaceId)

    fun addSpace(name: String, color: Int) {
        viewModelScope.launch {
            // Log.d("TaskTracker", "Добавление пространства: $name")
            taskDao.insertSpace(Space(name = name, color = color))
        }
    }

    fun updateSpace(space: Space) {
        viewModelScope.launch {
            // Log.d("TaskTracker", "Обновление пространства: ${space.name}")
            taskDao.updateSpace(space)
        }
    }

    fun deleteSpace(space: Space) {
        viewModelScope.launch {
            // Log.d("TaskTracker", "Удаление пространства: ${space.name}")
            taskDao.deleteSpace(space)
        }
    }

    fun addTask(spaceId: Int, title: String, parentId: Int? = null) {
        viewModelScope.launch {
            // Log.d("TaskTracker", "Добавление задачи: $title, parentId: $parentId")
            taskDao.insertTask(Task(spaceId = spaceId, title = title, parentId = parentId))
        }
    }

    fun updateTask(task: Task) {
        viewModelScope.launch {
            // Log.d("TaskTracker", "Обновление задачи: ${task.title}")
            taskDao.updateTask(task)
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            // Log.d("TaskTracker", "Удаление задачи: ${task.title}")
            taskDao.deleteTask(task)
        }
    }

    fun toggleTaskStatus(task: Task) {
        viewModelScope.launch {
            val updatedTask = task.copy(isCompleted = !task.isCompleted)
            // Log.d("TaskTracker", "Переключение статуса задачи '${task.title}': ${updatedTask.isCompleted}")
            taskDao.updateTask(updatedTask)

            // Логика для подзадач
            if (updatedTask.parentId != null) {
                if (updatedTask.isCompleted) {
                    checkAndCompleteParent(updatedTask.parentId)
                } else {
                    // Если подзадача снята, снимаем галочку и с родителя
                    uncompleteParent(updatedTask.parentId)
                }
            }
        }
    }

    private suspend fun checkAndCompleteParent(parentId: Int) {
        val subtasks = taskDao.getSubtasks(parentId)
        // Log.d("TaskTracker", "Проверка подзадач для родителя $parentId: выполнено ${subtasks.count { it.isCompleted }}/${subtasks.size}")
        if (subtasks.isNotEmpty() && subtasks.all { it.isCompleted }) {
            val parentTask = taskDao.getTaskById(parentId)
            if (parentTask != null && !parentTask.isCompleted) {
                val updatedParent = parentTask.copy(isCompleted = true)
                // Log.d("TaskTracker", "Авто-завершение родителя: ${parentTask.title}")
                taskDao.updateTask(updatedParent)
                if (updatedParent.parentId != null) {
                    checkAndCompleteParent(updatedParent.parentId)
                }
            }
        }
    }

    private suspend fun uncompleteParent(parentId: Int) {
        val parentTask = taskDao.getTaskById(parentId)
        if (parentTask != null && parentTask.isCompleted) {
            val updatedParent = parentTask.copy(isCompleted = false)
            // Log.d("TaskTracker", "Авто-отмена завершения родителя: ${parentTask.title}")
            taskDao.updateTask(updatedParent)
            // Рекурсивно снимаем выполнение у основной задачи
            if (updatedParent.parentId != null) {
                uncompleteParent(updatedParent.parentId)
            }
        }
    }
}
