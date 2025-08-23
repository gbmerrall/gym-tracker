package me.merrall.graeme.gymtracker.viewmodel

import me.merrall.graeme.gymtracker.data.*
import kotlinx.coroutines.flow.Flow
import java.util.Date

class WorkoutRepository(
    private val workoutDao: WorkoutDao,
    private val exerciseDao: ExerciseDao,
    private val exerciseSetDao: ExerciseSetDao
) {

    val allWorkouts: Flow<List<Workout>> = workoutDao.getAllWorkouts()

    suspend fun createNewWorkout(name: String? = null): Long {
        val newWorkout = Workout(date = Date(), name = name)
        return workoutDao.insertWorkout(newWorkout)
    }

    suspend fun saveExerciseWithSets(exerciseWithSets: ExerciseWithSets) {
        val exerciseId = exerciseDao.insertExercise(exerciseWithSets.exercise)
        val setsWithExerciseId = exerciseWithSets.sets.map { it.copy(exerciseId = exerciseId) }
        exerciseSetDao.insertAll(setsWithExerciseId)
    }

    suspend fun getExercisesForWorkout(workoutId: Long): List<ExerciseWithSets> {
        return exerciseDao.getExercisesForWorkout(workoutId)
    }

    fun getWorkoutWithExercisesFlow(workoutId: Long): Flow<WorkoutWithExercises?> {
        return workoutDao.getWorkoutWithExercisesFlow(workoutId)
    }

    suspend fun createWorkoutFromPrevious(workoutId: Long): Long {
        val previousWorkout = workoutDao.getWorkoutWithExercises(workoutId)
        val newWorkoutId = createNewWorkout(previousWorkout.workout.name)

        previousWorkout.exercises.forEach { exerciseWithSets ->
            val newExercise = Exercise(
                workoutId = newWorkoutId,
                name = exerciseWithSets.exercise.name
            )
            val exerciseId = exerciseDao.insertExercise(newExercise)
            val newSets = exerciseWithSets.sets.map {
                it.copy(id = 0, exerciseId = exerciseId)
            }
            exerciseSetDao.insertAll(newSets)
        }
        return newWorkoutId
    }

    suspend fun getDistinctExerciseNames(query: String): List<String> {
        return exerciseDao.getDistinctExerciseNames(query)
    }

    suspend fun getMostRecentExercise(name: String): ExerciseWithSets? {
        return exerciseDao.getMostRecentExercise(name)
    }

    suspend fun deleteWorkout(workout: Workout) {
        workoutDao.deleteWorkout(workout)
    }

    suspend fun deleteExercise(exercise: Exercise) {
        exerciseDao.deleteExercise(exercise)
    }

    suspend fun getAllWorkoutsWithExercises(): List<WorkoutWithExercises> {
        return workoutDao.getAllWorkoutsWithExercises()
    }
}
