package com.example.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.core.di.AppContainer
import com.example.core.theme.CyanAccent
import com.example.core.theme.DeepNavy
import com.example.core.theme.ElectricPurple
import com.example.core.theme.MidnightBlack
import com.example.core.theme.PureWhite
import com.example.core.theme.SoftGray
import com.example.core.ui.GlassNavItem
import com.example.core.ui.GlassNavigationBar
import com.example.core.ui.LiquidGlassBackground
import com.example.domain.model.AppSettings
import com.example.presentation.authentication.SplashScreen
import com.example.presentation.authentication.UserProfileScreen
import com.example.presentation.authentication.WelcomeAndAuthScreen
import com.example.presentation.chat.MainChatScreen
import com.example.presentation.dashboard.DashboardScreen
import com.example.presentation.settings.AboutDeveloperScreen
import com.example.presentation.settings.BubbleCustomizationScreen
import com.example.presentation.settings.GestureControlScreen
import com.example.presentation.settings.QuickToolsManagerScreen
import com.example.presentation.settings.SettingsScreen
import com.example.presentation.settings.ThemeStudioScreen
import com.example.presentation.tools.ToolsHubScreen
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute {
    @Serializable
    data object Dashboard : AppRoute

    @Serializable
    data class Chat(val conversationId: String? = null) : AppRoute

    @Serializable
    data class Tools(val tab: String = "auto_solve") : AppRoute

    @Serializable
    data object BubbleCustom : AppRoute

    @Serializable
    data object Profile : AppRoute

    @Serializable
    data object Settings : AppRoute

    @Serializable
    data object ThemeStudio : AppRoute

    @Serializable
    data object GestureControl : AppRoute

    @Serializable
    data object QuickTools : AppRoute

    @Serializable
    data object AboutDeveloper : AppRoute
}

@Composable
fun AppNavigation(container: AppContainer) {
    var splashCompleted by remember { mutableStateOf(false) }
    val currentUserId by container.localAuthRepository.currentUserId.collectAsStateWithLifecycle()

    if (!splashCompleted) {
        SplashScreen(container = container, onFinished = { splashCompleted = true })
        return
    }

    val userId = currentUserId
    if (userId.isNullOrBlank()) {
        WelcomeAndAuthScreen(container = container, onAuthSuccess = {})
        return
    }

    // Bind authenticated repositories & UI strictly to active userId
    key(userId) {
        val settings by container.settingsDataStore.settingsFlow
            .collectAsStateWithLifecycle(initialValue = AppSettings())
        val serviceStatus by container.serviceStatus.collectAsStateWithLifecycle()

        val currentUserProfile by remember(userId) {
            container.localAuthRepository.observeUser(userId)
        }.collectAsStateWithLifecycle(initialValue = null)

        val conversations by remember(userId) {
            container.chatRepository.observeConversations(userId)
        }.collectAsStateWithLifecycle(initialValue = emptyList())

        val scans by remember(userId) {
            container.scanRepository.observeScans(userId)
        }.collectAsStateWithLifecycle(initialValue = emptyList())

        val translations by remember(userId) {
            container.translatorRepository.observeTranslations(userId)
        }.collectAsStateWithLifecycle(initialValue = emptyList())

        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val destination = backStackEntry?.destination

        val topNavItems = remember {
            listOf(
                GlassNavItem("dashboard", "Beranda", Icons.Outlined.Dashboard, Icons.Rounded.Dashboard),
                GlassNavItem("chat", "AI Chat", Icons.Outlined.AutoAwesome, Icons.Rounded.AutoAwesome),
                GlassNavItem("tools", "Alat", Icons.Outlined.Handyman, Icons.Rounded.Handyman),
                GlassNavItem("bubble", "Bubble", Icons.Outlined.Style, Icons.Rounded.Style)
            )
        }

        val selectedTopId = when {
            destination?.hasRoute<AppRoute.Chat>() == true -> "chat"
            destination?.hasRoute<AppRoute.Tools>() == true -> "tools"
            destination?.hasRoute<AppRoute.BubbleCustom>() == true -> "bubble"
            destination?.hasRoute<AppRoute.Dashboard>() == true -> "dashboard"
            else -> null
        }

        val showTopNavigation = selectedTopId != null

        fun navigateTopLevel(id: String) {
            val target: AppRoute = when (id) {
                "chat" -> AppRoute.Chat()
                "tools" -> AppRoute.Tools()
                "bubble" -> AppRoute.BubbleCustom
                else -> AppRoute.Dashboard
            }
            navController.navigate(target) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        LiquidGlassBackground {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavigationRail = maxWidth >= 840.dp

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        if (showTopNavigation && !useNavigationRail) {
                            GlassNavigationBar(
                                items = topNavItems,
                                selectedId = selectedTopId.orEmpty(),
                                onSelect = ::navigateTopLevel
                            )
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (showTopNavigation && useNavigationRail) {
                            NavigationRail(
                                containerColor = DeepNavy.copy(alpha = 0.85f),
                                contentColor = PureWhite,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(88.dp)
                                    .background(MidnightBlack.copy(alpha = 0.4f))
                            ) {
                                topNavItems.forEach { item ->
                                    val isSelected = item.id == selectedTopId
                                    NavigationRailItem(
                                        selected = isSelected,
                                        onClick = { navigateTopLevel(item.id) },
                                        icon = {
                                            Icon(
                                                imageVector = if (isSelected) item.selectedIcon else item.icon,
                                                contentDescription = item.label
                                            )
                                        },
                                        label = {
                                            Text(item.label, style = MaterialTheme.typography.labelSmall)
                                        },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = CyanAccent,
                                            selectedTextColor = PureWhite,
                                            indicatorColor = ElectricPurple.copy(alpha = 0.35f),
                                            unselectedIconColor = SoftGray,
                                            unselectedTextColor = SoftGray
                                        )
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            NavHost(
                                navController = navController,
                                startDestination = AppRoute.Dashboard
                            ) {
                                composable<AppRoute.Dashboard> {
                                    DashboardScreen(
                                        container = container,
                                        currentUser = currentUserProfile,
                                        settings = settings,
                                        serviceStatus = serviceStatus,
                                        conversations = conversations,
                                        scans = scans,
                                        onOpenProfile = { navController.navigate(AppRoute.Profile) },
                                        onOpenChat = { convId ->
                                            navController.navigate(AppRoute.Chat(conversationId = convId)) {
                                                launchSingleTop = true
                                            }
                                        },
                                        onOpenTools = { tabKey ->
                                            navController.navigate(AppRoute.Tools(tab = tabKey)) {
                                                launchSingleTop = true
                                            }
                                        },
                                        onOpenBubbleCustomization = { navigateTopLevel("bubble") },
                                        onOpenThemeStudio = { navController.navigate(AppRoute.ThemeStudio) },
                                        onOpenGestureControl = { navController.navigate(AppRoute.GestureControl) },
                                        onOpenQuickTools = { navController.navigate(AppRoute.QuickTools) },
                                        onOpenSettings = { navController.navigate(AppRoute.Settings) }
                                    )
                                }

                                composable<AppRoute.Chat> { entry ->
                                    val route = entry.toRoute<AppRoute.Chat>()
                                    MainChatScreen(
                                        container = container,
                                        userId = userId,
                                        settings = settings,
                                        conversations = conversations,
                                        initialConversationId = route.conversationId
                                    )
                                }

                                composable<AppRoute.Tools> { entry ->
                                    val route = entry.toRoute<AppRoute.Tools>()
                                    ToolsHubScreen(
                                        container = container,
                                        initialTab = route.tab,
                                        settings = settings,
                                        scans = scans,
                                        translations = translations,
                                        onNavigateToChat = {
                                            navigateTopLevel("chat")
                                        }
                                    )
                                }

                                composable<AppRoute.BubbleCustom> {
                                    BubbleCustomizationScreen(
                                        container = container,
                                        settings = settings,
                                        onOpenThemeStudio = { navController.navigate(AppRoute.ThemeStudio) },
                                        onOpenGestureControl = { navController.navigate(AppRoute.GestureControl) },
                                        onOpenQuickTools = { navController.navigate(AppRoute.QuickTools) }
                                    )
                                }

                                composable<AppRoute.Profile> {
                                    UserProfileScreen(
                                        container = container,
                                        user = currentUserProfile,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable<AppRoute.Settings> {
                                    SettingsScreen(
                                        container = container,
                                        settings = settings,
                                        onBack = { navController.popBackStack() },
                                        onOpenProfile = { navController.navigate(AppRoute.Profile) },
                                        onOpenThemeStudio = { navController.navigate(AppRoute.ThemeStudio) },
                                        onOpenGestureControl = { navController.navigate(AppRoute.GestureControl) },
                                        onOpenQuickTools = { navController.navigate(AppRoute.QuickTools) },
                                        onOpenAbout = { navController.navigate(AppRoute.AboutDeveloper) },
                                        onSignOutComplete = {}
                                    )
                                }

                                composable<AppRoute.ThemeStudio> {
                                    ThemeStudioScreen(
                                        container = container,
                                        settings = settings,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable<AppRoute.GestureControl> {
                                    GestureControlScreen(
                                        container = container,
                                        settings = settings,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable<AppRoute.QuickTools> {
                                    QuickToolsManagerScreen(
                                        container = container,
                                        settings = settings,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable<AppRoute.AboutDeveloper> {
                                    AboutDeveloperScreen(
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
