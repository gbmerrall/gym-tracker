package me.merrall.graeme.gymtracker.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction

@Dao
interface ExerciseDao {
    @Insert
    suspend fun insertExercise(exercise: Exercise): Long

    @Delete
    suspend fun deleteExercise(exercise: Exercise)

    @Transaction
    @Query("SELECT * FROM exercises WHERE workoutId = :workoutId")
    suspend fun getExercisesForWorkout(workoutId: Long): List<ExerciseWithSets>

    @Query("SELECT DISTINCT name FROM exercises WHERE name LIKE :query || '%'")
    suspend fun getDistinctExerciseNames(query: String): List<String>

    @Transaction
    @Query("""
        SELECT * FROM exercises
        WHERE name = :name
        ORDER BY (SELECT date FROM workouts WHERE id = exercises.workoutId) DESC
        LIMIT 1
    """)
    suspend fun getMostRecentExercise(name: String): ExerciseWithSets?
}
