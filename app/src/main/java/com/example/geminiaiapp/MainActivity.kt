package com.example.geminiaiapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.geminiaiapp.ui.detail.DetailScreen
import com.example.geminiaiapp.ui.detail.DetailViewModel
import com.example.geminiaiapp.ui.home.HomeScreen
import com.example.geminiaiapp.ui.theme.GeminiAiAppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GeminiAiAppTheme {
                AppNavHost()
            }
        }
    }
}

private object Routes {
    const val HOME = "home"
    const val DETAIL = "detail/{${DetailViewModel.MEMO_ID_ARG}}"
    fun detail(memoId: Long) = "detail/$memoId"
}

@Composable
private fun AppNavHost() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(
                onOpenMemo = { memoId ->
                    navController.navigate(Routes.detail(memoId)) { launchSingleTop = true }
                }
            )
        }
        composable(
            route = Routes.DETAIL,
            arguments = listOf(navArgument(DetailViewModel.MEMO_ID_ARG) { type = NavType.LongType })
        ) {
            DetailScreen(
                onBack = {
                    // 連打や削除直後の二重呼び出しでホームまで pop しないようにガードする
                    if (navController.currentDestination?.route == Routes.DETAIL) {
                        navController.popBackStack()
                    }
                }
            )
        }
    }
}
