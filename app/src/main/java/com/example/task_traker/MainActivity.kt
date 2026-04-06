package com.example.task_traker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.room.Room
import com.example.task_traker.data.AppDatabase
import com.example.task_traker.data.Space
import com.example.task_traker.data.Task
import com.example.task_traker.ui.ColorPicker
import com.example.task_traker.ui.SpaceCard
import com.example.task_traker.ui.TaskItem
import com.example.task_traker.ui.TaskViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val db = Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java, "task-database"
        ).build()
        
        val viewModelFactory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return TaskViewModel(db.taskDao()) as T
            }
        }

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainScreen(viewModelFactory)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(factory: ViewModelProvider.Factory) {
    val viewModel: TaskViewModel = viewModel(factory = factory)
    val spaces by viewModel.allSpaces.collectAsState(initial = emptyList())
    var selectedSpace by remember { mutableStateOf<Space?>(null) }
    
    var showSpaceDialog by remember { mutableStateOf<Space?>(null) } 
    var showTaskDialog by remember { mutableStateOf<Int?>(null) } 
    var taskToEdit by remember { mutableStateOf<Task?>(null) }
    var spaceToDelete by remember { mutableStateOf<Space?>(null) }

    if (showSpaceDialog != null) {
        EditSpaceDialog(
            space = if (showSpaceDialog!!.id == 0) null else showSpaceDialog,
            onDismiss = { showSpaceDialog = null },
            onConfirm = { name, color ->
                if (showSpaceDialog!!.id == 0) {
                    viewModel.addSpace(name, color.toArgb())
                } else {
                    viewModel.updateSpace(showSpaceDialog!!.copy(name = name, color = color.toArgb()))
                }
                showSpaceDialog = null
            }
        )
    }

    if (spaceToDelete != null) {
        AlertDialog(
            onDismissRequest = { spaceToDelete = null },
            title = { Text("Удалить пространство?") },
            text = { Text("Все задачи в этом пространстве будут удалены.") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteSpace(spaceToDelete!!)
                    spaceToDelete = null
                }, colors = ButtonDefaults.buttonColors(containerColor = Color.Red)) {
                    Text("Удалить", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { spaceToDelete = null }) { Text("Отмена") }
            }
        )
    }

    if (showTaskDialog != null) {
        AddTaskDialog(
            isSubtask = showTaskDialog != -1,
            onDismiss = { showTaskDialog = null },
            onConfirm = { title ->
                val parentId = if (showTaskDialog == -1) null else showTaskDialog
                selectedSpace?.let { viewModel.addTask(it.id, title, parentId) }
                showTaskDialog = null
            }
        )
    }

    if (taskToEdit != null) {
        EditTaskDialog(
            task = taskToEdit!!,
            onDismiss = { taskToEdit = null },
            onConfirm = { newTitle ->
                viewModel.updateTask(taskToEdit!!.copy(title = newTitle))
                taskToEdit = null
            }
        )
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(selectedSpace?.name ?: "Hierarchical Task Tracker") },
                navigationIcon = {
                    if (selectedSpace != null) {
                        TextButton(onClick = { selectedSpace = null }) {
                            Text("Назад")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                if (selectedSpace == null) {
                    showSpaceDialog = Space(name = "", color = Color.Blue.toArgb())
                } else {
                    showTaskDialog = -1
                }
            }) {
                Icon(Icons.Default.Add, contentDescription = "Add")
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            if (selectedSpace == null) {
                SpaceList(
                    spaces = spaces,
                    onSpaceClick = { selectedSpace = it },
                    onLongClick = { showSpaceDialog = it },
                    onDeleteClick = { spaceToDelete = it }
                )
            } else {
                TaskList(
                    viewModel = viewModel, 
                    space = selectedSpace!!,
                    onAddSubtask = { parentId -> showTaskDialog = parentId },
                    onEditTask = { task -> taskToEdit = task }
                )
            }
        }
    }
}

@Composable
fun EditSpaceDialog(space: Space?, onDismiss: () -> Unit, onConfirm: (String, Color) -> Unit) {
    var name by remember { mutableStateOf(space?.name ?: "") }
    var selectedColor by remember { mutableStateOf(if (space != null && space.id != 0) Color(space.color) else Color(0xFF2196F3)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (space == null) "Создать пространство" else "Редактировать пространство") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Название") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text("Выберите цвет:")
                ColorPicker(selectedColor) { selectedColor = it }
            }
        },
        confirmButton = {
            Button(onClick = { if (name.isNotBlank()) onConfirm(name, selectedColor) }) {
                Text(if (space == null) "Создать" else "Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
fun AddTaskDialog(isSubtask: Boolean, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var title by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isSubtask) "Добавить подзадачу" else "Добавить задачу") },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Заголовок") },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = { if (title.isNotBlank()) onConfirm(title) }) {
                Text("Добавить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
fun EditTaskDialog(task: Task, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var title by remember { mutableStateOf(task.title) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Редактировать задачу") },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Название") },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = { if (title.isNotBlank()) onConfirm(title) }) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
fun SpaceList(
    spaces: List<Space>, 
    onSpaceClick: (Space) -> Unit, 
    onLongClick: (Space) -> Unit,
    onDeleteClick: (Space) -> Unit
) {
    LazyColumn {
        items(spaces) { space ->
            Box(modifier = Modifier.fillMaxWidth()) {
                SpaceCard(
                    name = space.name, 
                    color = space.color, 
                    onClick = { onSpaceClick(space) },
                    onLongClick = { onLongClick(space) }
                )
                IconButton(
                    onClick = { onDeleteClick(space) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Удалить", tint = Color.White)
                }
            }
        }
    }
}

@Composable
fun TaskList(
    viewModel: TaskViewModel, 
    space: Space, 
    onAddSubtask: (Int) -> Unit,
    onEditTask: (Task) -> Unit
) {
    val tasks by viewModel.getTasksBySpace(space.id).collectAsState(initial = emptyList())
    
    val displayTasks = remember(tasks) {
        val rootTasks = tasks.filter { it.parentId == null }
        val result = mutableListOf<Task>()
        rootTasks.forEach { root ->
            result.add(root)
            result.addAll(tasks.filter { it.parentId == root.id })
        }
        result
    }

    LazyColumn {
        items(displayTasks) { task ->
            TaskItem(
                task = task,
                onToggle = { viewModel.toggleTaskStatus(it) },
                onDelete = { viewModel.deleteTask(it) },
                onAddSubtask = { onAddSubtask(it.id) },
                onLongClick = { onEditTask(it) }
            )
        }
    }
}
