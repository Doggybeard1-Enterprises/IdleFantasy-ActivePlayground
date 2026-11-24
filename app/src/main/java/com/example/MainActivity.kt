package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.GameViewModel
import com.example.ui.components.CollectSummaryDialog
import com.example.ui.screens.ActivitiesScreen
import com.example.ui.screens.ArenaScreen
import com.example.ui.screens.GuildScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.IdleFantasyTheme
import com.example.ui.theme.MistGrey
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh

object NavRoutes {
    const val ARENA = "arena"
    const val ACTIVITIES = "activities"
    const val GUILD = "guild"
    const val VAULT = "vault"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as IdleFantasyApplication
        val factory = GameViewModel.provideFactory(
            repository = app.container.gameRepository,
            assistEngine = app.container.activeAssistEngine
        )

        setContent {
            IdleFantasyTheme {
                val viewModel: GameViewModel = viewModel(factory = factory)
                IdleFantasyAppShell(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun IdleFantasyAppShell(viewModel: GameViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: NavRoutes.ARENA
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    // Request POST_NOTIFICATIONS runtime permission cleanly on Android 13+ for AlarmManager alerts
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { /* Handled gracefully by SessionCompletionReceiver permission check */ }
    )
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(uiState.bannerMessage) {
        val msg = uiState.bannerMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBannerMessage()
        }
    }

    uiState.collectSummary?.let { summary ->
        CollectSummaryDialog(
            summary = summary,
            onDismiss = viewModel::dismissCollectSummary
        )
    }

    val navItems = listOf(
        Triple(NavRoutes.ARENA, "Arena", Icons.Default.Bolt),
        Triple(NavRoutes.ACTIVITIES, "Activities", Icons.Default.Explore),
        Triple(NavRoutes.GUILD, "Guild", Icons.Default.Shield),
        Triple(NavRoutes.VAULT, "Vault", Icons.Default.Inventory2)
    )

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(NavRoutes.ARENA) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        modifier = Modifier.navigationBarsPadding()
                    ) {
                        navItems.forEach { (route, label, icon) ->
                            val selected = currentRoute == route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(route) },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (route == NavRoutes.ARENA && uiState.pendingClaims.isNotEmpty()) {
                                                Badge { Text("${uiState.pendingClaims.size}") }
                                            }
                                        }
                                    ) {
                                        Icon(imageVector = icon, contentDescription = label)
                                    }
                                },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = BurnishedGold,
                                    selectedTextColor = BurnishedGold,
                                    indicatorColor = ObsidianSurfaceHigh,
                                    unselectedIconColor = MistGrey,
                                    unselectedTextColor = MistGrey
                                ),
                                modifier = Modifier.testTag("nav_$route")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = ObsidianSurface) {
                        navItems.forEach { (route, label, icon) ->
                            val selected = currentRoute == route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(route) },
                                icon = { Icon(imageVector = icon, contentDescription = label) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("nav_$route")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = NavRoutes.ARENA,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(NavRoutes.ARENA) {
                        ArenaScreen(
                            uiState = uiState,
                            onTimingBarAttempt = viewModel::onTimingBarAttempt,
                            onBonusNodeTap = viewModel::onBonusNodeTap,
                            onParryAttempt = viewModel::onParryAttempt,
                            onWeakPointTap = viewModel::onWeakPointTap,
                            onCombatAbility = viewModel::onCombatAbility,
                            onCollectSession = viewModel::onCollectSession,
                            onCancelSession = viewModel::onCancelSession,
                            onBrowseActivities = { navigateTo(NavRoutes.ACTIVITIES) }
                        )
                    }
                    composable(NavRoutes.ACTIVITIES) {
                        ActivitiesScreen(
                            uiState = uiState,
                            onEnqueueActivity = viewModel::onEnqueueActivity,
                            onGoToArena = { navigateTo(NavRoutes.ARENA) }
                        )
                    }
                    composable(NavRoutes.GUILD) {
                        GuildScreen(
                            uiState = uiState,
                            onUpgradeQueueMaster = viewModel::onUpgradeQueueMaster,
                            onHireInnWorker = viewModel::onHireInnWorker,
                            onSelectAutoQueue = viewModel::onSetAutoQueueActivity,
                            onToggleIronman = viewModel::onToggleIronmanMode
                        )
                    }
                    composable(NavRoutes.VAULT) {
                        VaultScreen(
                            uiState = uiState,
                            onEatFood = viewModel::onEatFood,
                            onSellItem = viewModel::onSellItem
                        )
                    }
                }
            }
        }
    }
}
