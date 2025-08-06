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
    val exercisesWithSets = remember { mutableStateListOf<ExerciseWithSets>() }
    val suggestions by workoutViewModel.exerciseNameSuggestions.collectAsState()

    var exerciseName by remember { mutableStateOf("") }
    var sets by remember { mutableStateOf("") }
    var reps by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("") }
    var isDetailedView by remember { mutableStateOf(false) }
    val detailedSets = remember { mutableStateListOf<Pair<String, String>>() }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(workoutId) {
        if (workoutId != 0L) {
            val existingExercises = workoutViewModel.getExercisesForWorkout(workoutId)
            exercisesWithSets.clear()
            exercisesWithSets.addAll(existingExercises)
        }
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
                Button(onClick = {
                    val numSets = sets.toIntOrNull() ?: 0
                    if (numSets > 0) {
                        detailedSets.clear()
                        repeat(numSets) {
                            detailedSets.add(reps to weight)
                        }
                        isDetailedView = true
                    }
                }) {
                    Text("Break up sets")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    val newExercise = Exercise(workoutId = workoutId, name = exerciseName)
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
                        exercisesWithSets.add(ExerciseWithSets(newExercise, newSets))
                        // Reset fields
                        exerciseName = ""
                        sets = ""
                        reps = ""
                        weight = ""
                        isDetailedView = false
                        detailedSets.clear()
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
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(text = exerciseWithSets.exercise.name, fontWeight = FontWeight.Medium)
                            exerciseWithSets.sets.forEach { set ->
                                Text(text = "  - ${set.reps} reps at ${set.weight} kg")
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    coroutineScope.launch {
                        var finalWorkoutId = workoutId
                        if (finalWorkoutId == 0L) {
                            finalWorkoutId = workoutViewModel.createNewWorkout()
                        }
                        val newExercises = exercisesWithSets.filter { it.exercise.id == 0L }
                        newExercises.forEach {
                            it.exercise.workoutId = finalWorkoutId
                            workoutViewModel.saveExerciseWithSets(it)
                        }
                        navController.popBackStack()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Workout")
            }
        }
    }
}
