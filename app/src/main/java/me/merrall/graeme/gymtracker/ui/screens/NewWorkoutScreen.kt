package me.merrall.graeme.gymtracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import me.merrall.graeme.gymtracker.data.Exercise
import me.merrall.graeme.gymtracker.data.ExerciseSet
import me.merrall.graeme.gymtracker.data.ExerciseWithSets
import me.merrall.graeme.gymtracker.viewmodel.WorkoutViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewWorkoutScreen(navController: NavController, workoutViewModel: WorkoutViewModel, workoutId: Long) {
    val coroutineScope = rememberCoroutineScope()
    var currentWorkoutId by remember(workoutId) { mutableStateOf(workoutId) }
    val exercisesWithSets by workoutViewModel.getExercisesForWorkoutFlow(currentWorkoutId).collectAsState(initial = emptyList())
    val suggestions by workoutViewModel.exerciseNameSuggestions.collectAsState()
    val keyboardController = LocalSoftwareKeyboardController.current

    var exerciseName by remember { mutableStateOf("") }
    var sets by remember { mutableStateOf("") }
    var reps by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("") }
    var isDetailedView by remember { mutableStateOf(false) }
    val detailedSets = remember { mutableStateListOf<Pair<String, String>>() }
    val focusRequester = remember { FocusRequester() }
    var showDeleteConfirmation by remember { mutableStateOf<Exercise?>(null) }
    var isNoteVisible by remember { mutableStateOf(false) }
    var noteText by remember { mutableStateOf("") }

    if (showDeleteConfirmation != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = null },
            title = { Text("Delete Exercise") },
            text = { Text("Are you sure you want to delete this exercise?") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmation?.let {
                            workoutViewModel.deleteExercise(it)
                        }
                        showDeleteConfirmation = null
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                Button(onClick = { showDeleteConfirmation = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(title = { Text("Log Workout") })
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            Column {
                OutlinedTextField(
                    value = exerciseName,
                    onValueChange = {
                        exerciseName = it
                        workoutViewModel.searchExerciseNames(it)
                    },
                    label = { Text("Exercise Name") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
                if (suggestions.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        items(suggestions) { suggestion ->
                            DropdownMenuItem(
                                text = { Text(suggestion) },
                                onClick = {
                                    coroutineScope.launch {
                                        exerciseName = suggestion
                                        workoutViewModel.searchExerciseNames("") // Clear suggestions
                                        val mostRecent = workoutViewModel.getMostRecentExercise(suggestion)
                                        if (mostRecent != null) {
                                            mostRecent.exercise.notes?.let {
                                                noteText = it
                                                isNoteVisible = true
                                            }
                                            val mostRecentSets = mostRecent.sets
                                            if (mostRecentSets.isNotEmpty()) {
                                                sets = mostRecentSets.size.toString()
                                                val firstSet = mostRecentSets.first()
                                                val allSetsSame = mostRecentSets.all { it.reps == firstSet.reps && it.weight == firstSet.weight }
                                                if (allSetsSame) {
                                                    reps = firstSet.reps.toString()
                                                    weight = firstSet.weight.toString()
                                                    isDetailedView = false
                                                } else {
                                                    detailedSets.clear()
                                                    detailedSets.addAll(mostRecentSets.map { it.reps.toString() to it.weight.toString() })
                                                    isDetailedView = true
                                                }
                                            }
                                        }
                                        focusRequester.requestFocus()
                                    }
                                }
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            if (isDetailedView) {
                // Detailed view with individual sets
                Button(onClick = { isDetailedView = false }) {
                    Text("Use Simple View")
                }
                LazyColumn(modifier = Modifier.heightIn(max = 200.dp)) {
                    items(detailedSets.size) { index ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = detailedSets[index].first,
                                onValueChange = { updatedReps ->
                                    detailedSets[index] = detailedSets[index].copy(first = updatedReps)
                                },
                                label = { Text("Reps") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedTextField(
                                value = detailedSets[index].second,
                                onValueChange = { updatedWeight ->
                                    detailedSets[index] = detailedSets[index].copy(second = updatedWeight)
                                },
                                label = { Text("Weight (kg)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { detailedSets.removeAt(index) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Set")
                            }
                        }
                    }
                }
                IconButton(onClick = {
                    detailedSets.add("" to "")
                }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Set")
                }
            } else {
                // Simple view
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedTextField(
                        value = sets,
                        onValueChange = { sets = it },
                        label = { Text("Sets") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedTextField(
                        value = reps,
                        onValueChange = { reps = it },
                        label = { Text("Reps") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedTextField(
                        value = weight,
                        onValueChange = { weight = it },
                        label = { Text("Weight (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row {
                    Button(
                        onClick = {
                            val numSets = sets.toIntOrNull() ?: 0
                            if (numSets > 0) {
                                detailedSets.clear()
                                repeat(numSets) {
                                    detailedSets.add(reps to weight)
                                }
                                isDetailedView = true
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Break up sets")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { isNoteVisible = !isNoteVisible },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isNoteVisible) "Hide Note" else "Add Note")
                    }
                }
                if (isNoteVisible) {
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Notes") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    keyboardController?.hide()
                    coroutineScope.launch {
                        var finalWorkoutId = currentWorkoutId
                        if (finalWorkoutId == 0L) {
                            finalWorkoutId = workoutViewModel.createNewWorkout()
                            currentWorkoutId = finalWorkoutId
                        }

                        val newExercise = Exercise(
                            workoutId = finalWorkoutId,
                            name = exerciseName,
                            notes = noteText.takeIf { it.isNotBlank() }
                        )
                        val newSets = if (isDetailedView) {
                            detailedSets.map {
                                ExerciseSet(
                                    exerciseId = 0, // Temp ID
                                    reps = it.first.toIntOrNull() ?: 0,
                                    weight = it.second.toDoubleOrNull() ?: 0.0
                                )
                            }
                        } else {
                            val numSets = sets.toIntOrNull() ?: 0
                            List(numSets) {
                                ExerciseSet(
                                    exerciseId = 0, // Temp ID
                                    reps = reps.toIntOrNull() ?: 0,
                                    weight = weight.toDoubleOrNull() ?: 0.0
                                )
                            }
                        }
                        if (newSets.isNotEmpty()) {
                            workoutViewModel.saveExerciseWithSets(ExerciseWithSets(newExercise, newSets))
                            // Reset fields
                            exerciseName = ""
                            sets = ""
                            reps = ""
                            weight = ""
                            isDetailedView = false
                            detailedSets.clear()
                            isNoteVisible = false
                            noteText = ""
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Add Exercise")
            }
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Logged Exercises:",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            LazyColumn(modifier = Modifier.weight(1f)) {
                items(exercisesWithSets) { exerciseWithSets ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onLongPress = {
                                        showDeleteConfirmation = exerciseWithSets.exercise
                                    }
                                )
                            }
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(text = exerciseWithSets.exercise.name, fontWeight = FontWeight.Medium)
                            exerciseWithSets.exercise.notes?.let {
                                Text(text = it)
                            }
                            exerciseWithSets.sets.forEach { set ->
                                Text(text = "  - ${set.reps} reps at ${set.weight} kg")
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    navController.popBackStack()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Workout")
            }
        }
    }
}
