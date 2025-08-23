package me.merrall.graeme.gymtracker.viewmodel

import android.content.ContentValues
import android.content.Context
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import me.merrall.graeme.gymtracker.data.Exercise
import me.merrall.graeme.gymtracker.data.ExerciseWithSets
import me.merrall.graeme.gymtracker.data.Workout
import java.io.OutputStreamWriter

class WorkoutViewModel(private val repository: WorkoutRepository) : ViewModel() {

    val allWorkouts = repository.allWorkouts

    private val _exerciseNameSuggestions = MutableStateFlow<List<String>>(emptyList())
    val exerciseNameSuggestions: StateFlow<List<String>> = _exerciseNameSuggestions

    suspend fun createNewWorkout(): Long {
        return repository.createNewWorkout()
    }

    fun saveExerciseWithSets(exerciseWithSets: ExerciseWithSets) {
        viewModelScope.launch {
            repository.saveExerciseWithSets(exerciseWithSets)
        }
    }

    suspend fun getExercisesForWorkout(workoutId: Long): List<ExerciseWithSets> {
        return repository.getExercisesForWorkout(workoutId)
    }

    fun getExercisesForWorkoutFlow(workoutId: Long): Flow<List<ExerciseWithSets>> {
        if (workoutId == 0L) {
            return flowOf(emptyList())
        }
        return repository.getWorkoutWithExercisesFlow(workoutId).map { it?.exercises ?: emptyList() }
    }

    suspend fun createWorkoutFromPrevious(workoutId: Long): Long {
        return repository.createWorkoutFromPrevious(workoutId)
    }

    fun searchExerciseNames(query: String) {
        viewModelScope.launch {
            _exerciseNameSuggestions.value = if (query.isNotBlank()) {
                repository.getDistinctExerciseNames(query)
            } else {
                emptyList()
            }
        }
    }

    suspend fun getMostRecentExercise(name: String): ExerciseWithSets? {
        return repository.getMostRecentExercise(name)
    }

    fun deleteWorkout(workout: Workout) {
        viewModelScope.launch {
            repository.deleteWorkout(workout)
        }
    }

    fun deleteExercise(exercise: Exercise) {
        viewModelScope.launch {
            repository.deleteExercise(exercise)
        }
    }

    fun exportData(context: Context) {
        viewModelScope.launch {
            val workouts = repository.getAllWorkoutsWithExercises()
            val csvData = StringBuilder()
            csvData.append("Workout Date,Workout Name,Exercise Name,Set,Reps,Weight\n")
            workouts.forEach { workoutWithExercises ->
                workoutWithExercises.exercises.forEach { exerciseWithSets ->
                    exerciseWithSets.sets.forEachIndexed { index, exerciseSet ->
                        csvData.append("\"${workoutWithExercises.workout.date}\",")
                        csvData.append("\"${workoutWithExercises.workout.name ?: ""}\",")
                        csvData.append("\"${exerciseWithSets.exercise.name}\",")
                        csvData.append("${index + 1},")
                        csvData.append("${exerciseSet.reps},")
                        csvData.append("${exerciseSet.weight}\n")
                    }
                }
            }

            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "gym_tracker_export.csv")
                put(MediaStore.MediaColumns.MIME_TYPE, "text/csv")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Files.getContentUri("external"), contentValues)
            uri?.let {
                resolver.openOutputStream(it)?.use { outputStream ->
                    OutputStreamWriter(outputStream).use { writer ->
                        writer.write(csvData.toString())
                    }
                }
            }
        }
    }
}

class WorkoutViewModelFactory(private val repository: WorkoutRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(WorkoutViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return WorkoutViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
