package me.merrall.graeme.gymtracker.data

import androidx.room.Dao
import androidx.room.Insert

@Dao
interface ExerciseSetDao {
    @Insert
    suspend fun insertAll(sets: List<ExerciseSet>)
}
