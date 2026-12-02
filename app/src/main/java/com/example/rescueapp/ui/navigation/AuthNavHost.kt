package com.example.rescueapp.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.rescueapp.core.result.UiText
import com.example.rescueapp.ui.auth.LoginScreen
import com.example.rescueapp.ui.auth.RegisterCompanyScreen
import com.example.rescueapp.ui.auth.RegisterUserScreen

/**
 * Nhóm màn khi chưa đăng nhập. Đăng nhập / đăng ký thành công thì phiên chuyển sang `LoggedIn` và [RescueRoot] thay
 * cả nhóm này bằng khung theo vai trò — back stack xác thực bị bỏ hẳn (bấm Back không quay về màn đăng nhập).
 */
@Composable
fun AuthNavHost(logoutReason: UiText?) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = LoginRoute) {
        composable<LoginRoute> {
            LoginScreen(
                logoutReason = logoutReason,
                onRegisterUser = { navController.navigate(RegisterUserRoute) { launchSingleTop = true } },
                onRegisterCompany = { navController.navigate(RegisterCompanyRoute) { launchSingleTop = true } },
            )
        }
        composable<RegisterUserRoute> { RegisterUserScreen(onBack = { navController.popBackStack() }) }
        composable<RegisterCompanyRoute> { RegisterCompanyScreen(onBack = { navController.popBackStack() }) }
    }
}
