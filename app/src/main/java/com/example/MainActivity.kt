package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.GameItemEntity
import com.example.data.local.OjDatabase
import com.example.data.repository.RewardRepository
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.AuthSessionState
import com.example.ui.viewmodel.MainViewModel

sealed class AppRoute(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    data object Home : AppRoute("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home)
    data object Arena : AppRoute("arena", "Arena", Icons.Rounded.SportsEsports, Icons.Outlined.SportsEsports)
    data object Redeem : AppRoute("redeem", "Redeem", Icons.Rounded.CardGiftcard, Icons.Outlined.CardGiftcard)
    data object Reports : AppRoute("reports", "Reports", Icons.Rounded.Assessment, Icons.Outlined.Assessment)
    data object Admin : AppRoute("admin", "Admin", Icons.Rounded.AdminPanelSettings, Icons.Outlined.AdminPanelSettings)

    companion object {
        val all = listOf(Home, Arena, Redeem, Reports, Admin)
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OjRedeemTheme {
                OjRedeemApp()
            }
        }
    }
}

@Composable
fun OjRedeemApp() {
    val context = LocalContext.current
    val repository = remember(context.applicationContext) {
        RewardRepository(context.applicationContext, OjDatabase.getInstance(context.applicationContext))
    }
    val viewModel: MainViewModel = viewModel(factory = MainViewModel.Factory(repository))

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val otpChallenge by viewModel.otpChallenge.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = ObsidianBg,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (val state = authState) {
                AuthSessionState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = NeonCyan)
                    }
                }

                AuthSessionState.Unauthenticated -> {
                    AuthScreen(
                        otpChallenge = otpChallenge,
                        onRequestOtp = viewModel::requestOtp,
                        onSignInOrRegister = viewModel::signInOrRegister
                    )
                }

                is AuthSessionState.Authenticated -> {
                    AuthenticatedShell(
                        user = state.user,
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedShell(
    user: com.example.data.local.UserAccountEntity,
    viewModel: MainViewModel
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val games by viewModel.games.collectAsStateWithLifecycle()
    val allGamesAdmin by viewModel.allGamesAdmin.collectAsStateWithLifecycle()
    val missions by viewModel.missionsWithProgress.collectAsStateWithLifecycle()
    val achievements by viewModel.achievements.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val redemptions by viewModel.redemptions.collectAsStateWithLifecycle()
    val dailyReport by viewModel.dailyReport.collectAsStateWithLifecycle()
    val monthlyReport by viewModel.monthlyReport.collectAsStateWithLifecycle()
    val isAdminUnlocked by viewModel.isAdminUnlocked.collectAsStateWithLifecycle()
    val isAdminConfigured by viewModel.isAdminPasscodeConfigured.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val allRedemptionsAdmin by viewModel.allRedemptionsAdmin.collectAsStateWithLifecycle()
    val giftCards by viewModel.allGiftCards.collectAsStateWithLifecycle()
    val allMissionsAdmin by viewModel.allMissionsAdmin.collectAsStateWithLifecycle()
    val fraudAlerts by viewModel.fraudAlerts.collectAsStateWithLifecycle()

    var activeMiniGame by remember { mutableStateOf<GameItemEntity?>(null) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        val navigateTo: (AppRoute) -> Unit = { dest ->
            navController.navigate(dest.route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }

        Scaffold(
            containerColor = ObsidianBg,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = CarbonSurface,
                        tonalElevation = 0.dp
                    ) {
                        AppRoute.all.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(item) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag("nav_${item.route}"),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ObsidianBg,
                                    selectedTextColor = NeonCyan,
                                    indicatorColor = NeonCyan,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            }
        ) { scaffoldPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(scaffoldPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = CarbonSurface) {
                        Spacer(modifier = Modifier.height(12.dp))
                        AppRoute.all.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(item) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag("rail_${item.route}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = AppRoute.Home.route,
                        modifier = Modifier.widthIn(max = 760.dp)
                    ) {
                        composable(AppRoute.Home.route) {
                            DashboardScreen(
                                user = user,
                                dailyReport = dailyReport,
                                games = games,
                                missions = missions,
                                recentTransactions = transactions,
                                onPlayGame = { activeMiniGame = it },
                                onClaimMission = { viewModel.claimMission(user.uid, it) },
                                onDailyCheckIn = { viewModel.performDailyCheckIn(user.uid) },
                                onNavigateToRedeem = { navigateTo(AppRoute.Redeem) },
                                onNavigateToArena = { navigateTo(AppRoute.Arena) },
                                onSignOut = viewModel::signOut
                            )
                        }
                        composable(AppRoute.Arena.route) {
                            GamingHubScreen(
                                user = user,
                                games = games,
                                achievements = achievements,
                                onPlayGame = { activeMiniGame = it },
                                onClaimCampaign = { g, code -> viewModel.claimVerifiedCampaign(user.uid, g, code) }
                            )
                        }
                        composable(AppRoute.Redeem.route) {
                            RedeemScreen(
                                user = user,
                                redemptions = redemptions,
                                transactions = transactions,
                                onSubmitRedemption = { plan, method, dest, holder, ifsc, onSuccess ->
                                    viewModel.submitRedemption(user.uid, plan, method, dest, holder, ifsc, onSuccess)
                                }
                            )
                        }
                        composable(AppRoute.Reports.route) {
                            ReportsScreen(
                                dailyReport = dailyReport,
                                monthlyReport = monthlyReport
                            )
                        }
                        composable(AppRoute.Admin.route) {
                            AdminPanelScreen(
                                isPasscodeConfigured = isAdminConfigured,
                                isUnlocked = isAdminUnlocked,
                                allUsers = allUsers,
                                allRedemptions = allRedemptionsAdmin,
                                giftCards = giftCards,
                                games = allGamesAdmin,
                                missions = allMissionsAdmin,
                                fraudAlerts = fraudAlerts,
                                dailyReport = dailyReport,
                                monthlyReport = monthlyReport,
                                onClaimPasscode = viewModel::claimAndUnlockAdmin,
                                onUnlock = viewModel::unlockAdmin,
                                onLock = viewModel::lockAdmin,
                                onProcessWithdrawal = viewModel::adminProcessWithdrawal,
                                onAddGiftCard = viewModel::adminAddGiftCard,
                                onSaveGame = viewModel::adminSaveGame,
                                onDeleteGame = viewModel::adminDeleteGame,
                                onCreateMission = viewModel::adminCreateMission,
                                onDeleteMission = viewModel::adminDeleteMission,
                                onToggleFreezeUser = viewModel::adminToggleUserFreeze,
                                onAdjustUserCoins = viewModel::adminAdjustCoins,
                                onResolveAlert = viewModel::adminResolveFraudAlert
                            )
                        }
                    }
                }
            }
        }
    }

    activeMiniGame?.let { game ->
        MiniGameArenaDialog(
            game = game,
            onDismiss = { activeMiniGame = null },
            onCompleteVerified = { score, duration, token ->
                viewModel.completeGameRound(user.uid, game, score, duration, token)
                activeMiniGame = null
            }
        )
    }
}
