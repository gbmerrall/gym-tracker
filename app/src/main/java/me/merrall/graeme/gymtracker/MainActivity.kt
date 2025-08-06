package me.merrall.graeme.gymtracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import me.merrall.graeme.gymtracker.data.AppDatabase
import me.merrall.graeme.gymtracker.ui.screens.AboutScreen
import me.merrall.graeme.gymtracker.ui.screens.NewWorkoutScreen
import me.merrall.graeme.gymtracker.ui.screens.StartScreen
import me.merrall.graeme.gymtracker.ui.theme.GymTrackerTheme
import me.merrall.graeme.gymtracker.viewmodel.WorkoutRepository
import me.merrall.graeme.gymtracker.viewmodel.WorkoutViewModel
import me.merrall.graeme.gymtracker.viewmodel.WorkoutViewModelFactory

class MainActivity : ComponentActivity() {

    private val database by lazy { AppDatabase.getDatabase(this) }
    private val repository by lazy { WorkoutRepository(database.workoutDao(), database.exerciseDao(), database.exerciseSetDao()) }
    private val workoutViewModel: WorkoutViewModel by viewModels {
        WorkoutViewModelFactory(repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GymTrackerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    GymTrackerApp(workoutViewModel)
                }
            }
        }
    }
}

@Composable
fun GymTrackerApp(workoutViewModel: WorkoutViewModel) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "start_screen") {
        composable("start_screen") {
            StartScreen(navController = navController, workoutViewModel = workoutViewModel)
        }
        composable(
            "new_workout_screen/{workoutId}",
            arguments = listOf(navArgument("workoutId") { type = NavType.LongType })
        ) { backStackEntry ->
            val workoutId = backStackEntry.arguments?.getLong("workoutId") ?: 0L
            NewWorkoutScreen(
                navController = navController,
                workoutViewModel = workoutViewModel,
                workoutId = workoutId
            )
        }
        composable("about_screen") {
            AboutScreen()
        }
    }
}