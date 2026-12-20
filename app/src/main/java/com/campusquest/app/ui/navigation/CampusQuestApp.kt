package com.campusquest.app.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.campusquest.app.ui.screens.ClueJournalScreen
import com.campusquest.app.ui.screens.HomeScreen
import com.campusquest.app.ui.screens.QrScannerScreen
import com.campusquest.app.ui.screens.QuestMapScreen
import com.campusquest.app.ui.screens.ResultsHistoryScreen
import com.campusquest.app.ui.screens.TaskDetailScreen
import com.campusquest.app.ui.viewmodel.CampusQuestViewModel
import com.campusquest.app.ui.viewmodel.CampusQuestViewModelFactory

object Routes {
    const val HOME = "home"
    const val MAP = "map"
    const val SCANNER = "scanner"
    const val JOURNAL = "journal"
    const val RESULTS = "results"
    const val TASK_DETAIL = "task/{taskId}"

    fun taskDetail(taskId: String): String = "task/$taskId"
}

private data class BottomNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val inSessionTabs = listOf(
    BottomNavItem(Routes.MAP, "Görevler", Icons.Outlined.Map),
    BottomNavItem(Routes.SCANNER, "QR Tara", Icons.Outlined.QrCodeScanner),
    BottomNavItem(Routes.JOURNAL, "İpuçları", Icons.AutoMirrored.Outlined.MenuBook),
    BottomNavItem(Routes.RESULTS, "Sonuçlar", Icons.Outlined.EmojiEvents)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampusQuestApp(
    viewModel: CampusQuestViewModel = viewModel(
        factory = CampusQuestViewModelFactory(LocalContext.current)
    )
) {
    val uiState by viewModel.uiState.collectAsState()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME

    // Navigate automatically when QR/manual scan activates a task
    LaunchedEffect(uiState.pendingTaskNavigationId) {
        val taskId = uiState.pendingTaskNavigationId ?: return@LaunchedEffect
        navController.navigate(Routes.taskDetail(taskId)) {
            launchSingleTop = true
        }
        viewModel.consumeTaskNavigation()
    }

    // Navigate to results when scenario is completed
    LaunchedEffect(uiState.pendingResultsNavigation) {
        if (uiState.pendingResultsNavigation) {
            navController.navigate(Routes.RESULTS) {
                launchSingleTop = true
            }
            viewModel.consumeResultsNavigation()
        }
    }

    val showBottomBar = uiState.activeSession != null && currentRoute != Routes.HOME
    val screenTitle = when {
        currentRoute == Routes.HOME -> "Kampüs Avı"
        currentRoute == Routes.MAP -> "Görev Haritası"
        currentRoute == Routes.SCANNER -> "QR Tarama"
        currentRoute == Routes.JOURNAL -> "İpucu Günlüğü"
        currentRoute == Routes.RESULTS -> "Sonuçlar ve Geçmiş"
        currentRoute.startsWith("task/") -> "Görev Detayı"
        else -> "Kampüs Avı"
    }

    Scaffold(
        topBar = {
            if (currentRoute != Routes.HOME) {
                TopAppBar(
                    title = {
                        Text(
                            text = screenTitle,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(Routes.HOME) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            inclusive = false
                                        }
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Geri"
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                navController.navigate(Routes.HOME) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        inclusive = false
                                    }
                                    launchSingleTop = true
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Home,
                                contentDescription = "Ana Sayfa"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
        },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    inSessionTabs.forEach { tab ->
                        val selected = currentRoute == tab.route ||
                            (tab.route == Routes.MAP && currentRoute.startsWith("task/"))
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(Routes.MAP) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(imageVector = tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(innerPadding),
            enterTransition = {
                if (initialState.destination.route == Routes.SCANNER ||
                    targetState.destination.route == Routes.SCANNER
                ) {
                    EnterTransition.None
                } else {
                    fadeIn(animationSpec = tween(150))
                }
            },
            exitTransition = {
                if (initialState.destination.route == Routes.SCANNER ||
                    targetState.destination.route == Routes.SCANNER
                ) {
                    ExitTransition.None
                } else {
                    fadeOut(animationSpec = tween(150))
                }
            },
            popEnterTransition = {
                if (initialState.destination.route == Routes.SCANNER ||
                    targetState.destination.route == Routes.SCANNER
                ) {
                    EnterTransition.None
                } else {
                    fadeIn(animationSpec = tween(150))
                }
            },
            popExitTransition = {
                if (initialState.destination.route == Routes.SCANNER ||
                    targetState.destination.route == Routes.SCANNER
                ) {
                    ExitTransition.None
                } else {
                    fadeOut(animationSpec = tween(150))
                }
            }
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    uiState = uiState,
                    onSelectScenario = viewModel::selectScenario,
                    onStartNewGame = {
                        viewModel.startNewGame()
                        navController.navigate(Routes.MAP) {
                            launchSingleTop = true
                        }
                    },
                    onResumeGame = {
                        viewModel.resumeGame()
                        navController.navigate(Routes.MAP) {
                            launchSingleTop = true
                        }
                    },
                    onOpenHistory = {
                        navController.navigate(Routes.RESULTS) {
                            launchSingleTop = true
                        }
                    },
                    onRetry = viewModel::refreshData
                )
            }

            composable(Routes.MAP) {
                val activeSession = uiState.activeSession ?: uiState.resumableSession
                if (activeSession != null) {
                    QuestMapScreen(
                        scenario = uiState.selectedScenario,
                        session = activeSession,
                        onOpenTask = { taskId ->
                            val status = activeSession.taskProgressMap[taskId]?.status
                            if (status == com.campusquest.app.domain.model.TaskStatus.READY) {
                                navController.navigate(Routes.SCANNER) {
                                    launchSingleTop = true
                                }
                            } else {
                                navController.navigate(Routes.taskDetail(taskId)) {
                                    launchSingleTop = true
                                }
                            }
                        },
                        onOpenScanner = {
                            navController.navigate(Routes.SCANNER) {
                                launchSingleTop = true
                            }
                        }
                    )
                } else {
                    HomeScreen(
                        uiState = uiState,
                        onSelectScenario = viewModel::selectScenario,
                        onStartNewGame = {
                            viewModel.startNewGame()
                            navController.navigate(Routes.MAP)
                        },
                        onResumeGame = {
                            viewModel.resumeGame()
                            navController.navigate(Routes.MAP)
                        },
                        onOpenHistory = { navController.navigate(Routes.RESULTS) },
                        onRetry = viewModel::refreshData
                    )
                }
            }

            composable(route = Routes.SCANNER) {
                QrScannerScreen(
                    isActiveDestination = currentRoute == Routes.SCANNER,
                    banner = uiState.banner,
                    onPayloadDetected = viewModel::handleStationPayload,
                    onManualCodeSubmitted = viewModel::submitManualStationCode,
                    onDismissBanner = viewModel::dismissBanner
                )
            }

            composable(
                route = Routes.TASK_DETAIL,
                arguments = listOf(navArgument("taskId") { type = NavType.StringType })
            ) { entry ->
                val taskId = entry.arguments?.getString("taskId").orEmpty()
                val activeSession = uiState.activeSession ?: uiState.resumableSession
                if (activeSession != null) {
                    TaskDetailScreen(
                        scenario = uiState.selectedScenario,
                        session = activeSession,
                        taskId = taskId,
                        banner = uiState.banner,
                        isActionInProgress = uiState.isActionInProgress,
                        onSubmitAnswer = viewModel::submitAnswer,
                        onRequestHint = viewModel::requestHint,
                        onOpenScanner = {
                            navController.navigate(Routes.SCANNER) {
                                launchSingleTop = true
                            }
                        },
                        onDismissBanner = viewModel::dismissBanner
                    )
                }
            }

            composable(Routes.JOURNAL) {
                val activeSession = uiState.activeSession ?: uiState.resumableSession
                ClueJournalScreen(
                    clues = activeSession?.discoveredClues.orEmpty(),
                    activityLog = uiState.activityLog
                )
            }

            composable(Routes.RESULTS) {
                val inspected = uiState.viewedHistorySession
                    ?: uiState.activeSession
                    ?: uiState.sessionHistory.firstOrNull()
                ResultsHistoryScreen(
                    scenario = uiState.selectedScenario,
                    inspectedSession = inspected,
                    sessionHistory = uiState.sessionHistory,
                    onSelectSession = viewModel::viewSessionInResults,
                    onResumeSession = { sessionId ->
                        viewModel.resumeSession(sessionId)
                        navController.navigate(Routes.MAP) {
                            launchSingleTop = true
                        }
                    },
                    onStartNewGame = {
                        viewModel.startNewGame()
                        navController.navigate(Routes.MAP) {
                            launchSingleTop = true
                        }
                    },
                    onGoHome = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                inclusive = false
                            }
                            launchSingleTop = true
                        }
                    }
                )
            }
        }
    }
}
