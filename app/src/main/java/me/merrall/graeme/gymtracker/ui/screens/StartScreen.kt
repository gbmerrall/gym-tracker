package me.merrall.graeme.gymtracker.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import me.merrall.graeme.gymtracker.ui.theme.SurfaceLight
import me.merrall.graeme.gymtracker.viewmodel.WorkoutViewModel
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StartScreen(navController: NavController, workoutViewModel: WorkoutViewModel) {
    val allWorkouts by workoutViewModel.allWorkouts.collectAsState(initial = emptyList())
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val dateFormatter = SimpleDateFormat("E MMM dd, yyyy", Locale.getDefault())
    var isDeleteMode by remember { mutableStateOf(false) }
    var isMenuExpanded by remember { mutableStateOf(false) }

    val requestPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            workoutViewModel.exportData(context)
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Gym Tracker") },
                actions = {
                    IconButton(onClick = { isMenuExpanded = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More Options")
                    }
                    DropdownMenu(
                        expanded = isMenuExpanded,
                        onDismissRequest = { isMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Export Data") },
                            onClick = {
                                when (PackageManager.PERMISSION_GRANTED) {
                                    ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.WRITE_EXTERNAL_STORAGE
                                    ) -> {
                                        workoutViewModel.exportData(context)
                                    }
                                    else -> {
                                        requestPermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                                    }
                                }
                                isMenuExpanded = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (isDeleteMode) "Done Deleting" else "Delete Workouts") },
                            enabled = allWorkouts.isNotEmpty(),
                            onClick = {
                                isDeleteMode = !isDeleteMode
                                isMenuExpanded = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("About") },
                            onClick = {
                                navController.navigate("about_screen")
                                isMenuExpanded = false
                            }
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        LaunchedEffect(allWorkouts) {
            if (allWorkouts.isEmpty()) {
                isDeleteMode = false
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp), // Added horizontal padding for the whole column
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Button(onClick = {
                navController.navigate("new_workout_screen/0")
            },
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp) // Make button wider and add padding
            ) {
                Text("Create New Workout")
            }
            Spacer(modifier = Modifier.height(16.dp))

            if (allWorkouts.isNotEmpty()) {
                Text("Previous Workouts:", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 8.dp))
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    items(allWorkouts) { workout ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = SurfaceLight
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(all = 12.dp), // Increased padding inside the card
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        navController.navigate("new_workout_screen/${workout.id}")
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    val dateString = dateFormatter.format(workout.date)
                                    Text(workout.name ?: "Workout on $dateString")
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                IconButton(onClick = {
                                    coroutineScope.launch {
                                        val newWorkoutId = workoutViewModel.createWorkoutFromPrevious(workout.id)
                                        navController.navigate("new_workout_screen/$newWorkoutId")
                                    }
                                }) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Clone Workout")
                                }
                                if (isDeleteMode) {
                                    IconButton(onClick = {
                                        workoutViewModel.deleteWorkout(workout)
                                    }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete Workout")
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Text("No previous workouts found.")
            }
        }
    }
}