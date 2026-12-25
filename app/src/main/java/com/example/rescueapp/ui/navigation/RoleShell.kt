package com.example.rescueapp.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.rescueapp.R
import com.example.rescueapp.core.model.Role
import com.example.rescueapp.core.session.Session
import com.example.rescueapp.core.ui.ConfirmDialog
import com.example.rescueapp.ui.account.AccountScreen
import com.example.rescueapp.ui.admin.companies.AdminCompaniesScreen
import com.example.rescueapp.ui.admin.reviews.AdminReviewsScreen
import com.example.rescueapp.ui.admin.stats.AdminStatsScreen
import com.example.rescueapp.ui.admin.users.AdminUsersScreen
import com.example.rescueapp.ui.company.CompanyStatusBanner
import com.example.rescueapp.ui.company.catalog.FleetScreen
import com.example.rescueapp.ui.company.profile.CompanyProfileScreen
import com.example.rescueapp.ui.company.requests.CompanyRequestDetailScreen
import com.example.rescueapp.ui.company.requests.CompanyRequestsScreen
import com.example.rescueapp.ui.company.stats.CompanyStatsScreen
import com.example.rescueapp.ui.qaTag
import com.example.rescueapp.ui.qaTagRoot
import com.example.rescueapp.ui.user.assistant.AssistantScreen
import com.example.rescueapp.ui.user.company.CompanyPublicScreen
import com.example.rescueapp.ui.user.create.CreateRequestScreen
import com.example.rescueapp.ui.user.history.HistoryScreen
import com.example.rescueapp.ui.user.home.UserHomeScreen
import com.example.rescueapp.ui.user.tracking.RequestTrackingScreen
import kotlin.reflect.KClass

/** Một tab của thanh điều hướng dưới. */
private data class Tab(val route: Any, val routeClass: KClass<*>, @StringRes val label: Int, val icon: ImageVector?,
                       val tag: String, @DrawableRes val iconRes: Int = 0) {
    constructor(route: Any, routeClass: KClass<*>, @StringRes label: Int, @DrawableRes iconRes: Int, tag: String) :
        this(route, routeClass, label, null, tag, iconRes)
}

private fun tabsFor(role: Role): List<Tab> = when (role) {
    Role.USER -> listOf(
        Tab(UserHomeRoute, UserHomeRoute::class, R.string.tab_home, Icons.Filled.Home, "nav_tab_home"),
        Tab(UserHistoryRoute, UserHistoryRoute::class, R.string.tab_history, Icons.Filled.DateRange, "nav_tab_history"),
        Tab(AccountRoute, AccountRoute::class, R.string.tab_account, Icons.Filled.AccountCircle, "nav_tab_account"),
    )
    Role.COMPANY -> listOf(
        Tab(CompanyRequestsRoute, CompanyRequestsRoute::class, R.string.tab_requests, Icons.Filled.Notifications,
            "nav_tab_requests"),
        Tab(CompanyFleetRoute(), CompanyFleetRoute::class, R.string.tab_services_vehicles, Icons.Filled.Build,
            "nav_tab_fleet"),
        Tab(CompanyStatsRoute, CompanyStatsRoute::class, R.string.tab_stats, R.drawable.ic_bar_chart, "nav_tab_stats"),
        Tab(AccountRoute, AccountRoute::class, R.string.tab_account, Icons.Filled.AccountCircle, "nav_tab_account"),
    )
    Role.ADMIN -> listOf(
        Tab(AdminCompaniesRoute, AdminCompaniesRoute::class, R.string.tab_companies, Icons.AutoMirrored.Filled.List,
            "nav_tab_companies"),
        Tab(AdminUsersRoute, AdminUsersRoute::class, R.string.tab_users, Icons.Filled.Person, "nav_tab_users"),
        Tab(AdminReviewsRoute, AdminReviewsRoute::class, R.string.tab_reviews, Icons.Filled.Star, "nav_tab_reviews"),
        Tab(AdminStatsRoute, AdminStatsRoute::class, R.string.tab_stats, R.drawable.ic_bar_chart, "nav_tab_stats"),
    )
}

/**
 * Khung màn hình sau khi đăng nhập, theo vai trò: thanh tab dưới (USER 3 tab, COMPANY 4 tab, ADMIN 4 tab + nút đăng
 * xuất ở menu thanh trên). Chuyển tab dùng `popUpTo(start) { saveState }` + `launchSingleTop` + `restoreState`: mỗi
 * tab giữ trạng thái riêng, back stack không chồng tab trùng, Back ở tab khác về tab đầu rồi thoát app.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoleShell(session: Session, onLogout: () -> Unit) {
    val navController = rememberNavController()
    val tabs = remember(session.role) { tabsFor(session.role) }
    val backStackEntry by navController.currentBackStackEntryAsState()
    // Thanh tab chỉ hiện ở màn tab; màn con (tạo / theo dõi yêu cầu) chiếm trọn màn hình
    val onTab = backStackEntry?.destination?.let { destination ->
        tabs.any { tab -> destination.hierarchy.any { it.hasRoute(tab.routeClass) } }
    } ?: true
    var showLogoutConfirm by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            if (session.role == Role.ADMIN) {
                AdminTopBar(onLogout = { showLogoutConfirm = true })
            }
        },
        bottomBar = {
            if (onTab) NavigationBar {
                tabs.forEach { tab ->
                    val selected = backStackEntry?.destination?.hierarchy?.any { it.hasRoute(tab.routeClass) } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            if (tab.icon != null) Icon(tab.icon, contentDescription = null)
                            else Icon(painterResource(tab.iconRes), contentDescription = null)
                        },
                        label = { Text(stringResource(tab.label)) },
                        modifier = Modifier.qaTag(tab.tag),
                    )
                }
            }
        },
        modifier = Modifier.qaTag("shell_${session.role.name.lowercase()}"),
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
        ) {
            if (session.role == Role.COMPANY) {
                CompanyStatusBanner(session.companyStatus, session.companyStatusNote)
            }
            NavHost(navController = navController, startDestination = tabs.first().route) {
                composable<UserHomeRoute> {
                    UserHomeScreen(
                        onOpenAssistant = { navController.navigate(AssistantRoute) { launchSingleTop = true } },
                        onCreateRequest = { navController.navigate(CreateRequestRoute()) { launchSingleTop = true } },
                        onOpenRequest = { navController.navigate(RequestTrackingRoute(it)) { launchSingleTop = true } },
                        onOpenCompany = { navController.navigate(CompanyPublicRoute(it)) { launchSingleTop = true } },
                    )
                }
                composable<UserHistoryRoute> {
                    HistoryScreen(onOpenRequest = { navController.navigate(RequestTrackingRoute(it)) })
                }
                composable<CreateRequestRoute> {
                    CreateRequestScreen(
                        onClose = { navController.popBackStack() },
                        // Gửi xong: màn tạo bị bỏ khỏi back stack — Back từ màn theo dõi về trang chủ
                        onSubmitted = { id ->
                            navController.navigate(RequestTrackingRoute(id)) { popUpTo<UserHomeRoute>() }
                        },
                        // Mở thẳng màn theo dõi: trang chủ có thể đang cuộn xuống danh sách công ty, khuất thẻ yêu cầu
                        onViewOpenRequest = { id ->
                            if (id == null) navController.popBackStack<UserHomeRoute>(inclusive = false)
                            else navController.navigate(RequestTrackingRoute(id)) { popUpTo<UserHomeRoute>() }
                        },
                    )
                }
                composable<AssistantRoute> {
                    AssistantScreen(
                        onClose = { navController.popBackStack() },
                        onOpenForm = { companyId, prefill ->
                            navController.navigate(
                                CreateRequestRoute(preferredCompanyId = companyId, assistantPrefill = prefill),
                            ) { launchSingleTop = true }
                        },
                    )
                }
                composable<CompanyPublicRoute> {
                    CompanyPublicScreen(
                        onBack = { navController.popBackStack() },
                        onRequest = { id ->
                            navController.navigate(CreateRequestRoute(preferredCompanyId = id)) { launchSingleTop = true }
                        },
                    )
                }
                composable<RequestTrackingRoute> {
                    RequestTrackingScreen(
                        onBack = { navController.popBackStack() },
                        onResend = { fromId ->
                            navController.navigate(CreateRequestRoute(prefillFromRequestId = fromId)) {
                                popUpTo<UserHomeRoute>()
                            }
                        },
                    )
                }
                composable<CompanyRequestsRoute> {
                    CompanyRequestsScreen(onOpenRequest = {
                        navController.navigate(CompanyRequestDetailRoute(it)) { launchSingleTop = true }
                    })
                }
                composable<CompanyRequestDetailRoute> {
                    CompanyRequestDetailScreen(
                        onBack = { navController.popBackStack() },
                        // Lối tắt khi không có xe sẵn sàng: sang tab "Dịch vụ & xe", mục Xe cứu hộ
                        onManageVehicles = {
                            navController.navigate(CompanyFleetRoute(showVehicles = true)) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                            }
                        },
                    )
                }
                composable<CompanyFleetRoute> { entry ->
                    FleetScreen(showVehiclesFirst = entry.toRoute<CompanyFleetRoute>().showVehicles)
                }
                composable<CompanyStatsRoute> { CompanyStatsScreen() }
                composable<AdminCompaniesRoute> { AdminCompaniesScreen() }
                composable<AdminUsersRoute> { AdminUsersScreen() }
                composable<AdminReviewsRoute> { AdminReviewsScreen() }
                composable<AdminStatsRoute> { AdminStatsScreen() }
                composable<AccountRoute> {
                    if (session.role == Role.COMPANY) CompanyProfileScreen() else AccountScreen()
                }
            }
        }
    }

    if (showLogoutConfirm) {
        ConfirmDialog(
            title = stringResource(R.string.logout_confirm_title),
            message = stringResource(R.string.logout_confirm_message),
            confirmLabel = stringResource(R.string.action_logout),
            onConfirm = {
                showLogoutConfirm = false
                onLogout()
            },
            onDismiss = { showLogoutConfirm = false },
            tag = "admin_dialog_logout",
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminTopBar(onLogout: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    TopAppBar(
        title = { Text(stringResource(R.string.admin_title)) },
        actions = {
            IconButton(onClick = { menuOpen = true }, modifier = Modifier.qaTag("admin_button_menu")) {
                Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.action_more))
            }
            // Menu là cửa sổ Popup riêng: qaTagRoot ở gốc không với tới, phải gắn lại ở đây
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                modifier = Modifier.qaTagRoot(),
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_logout)) },
                    onClick = {
                        menuOpen = false
                        onLogout()
                    },
                    modifier = Modifier.qaTag("admin_menu_logout"),
                )
            }
        },
    )
}
