package htlong.xiii.rubiklearning.presentation.navigation

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Cached
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import htlong.xiii.rubiklearning.presentation.components.ComingSoon
import htlong.xiii.rubiklearning.presentation.feature.free.FreeTurnScreen

/** Sáu tab chính, theo đúng cấu trúc của bản web. */
enum class Tab(val route: String, val label: String, val title: String, val icon: ImageVector) {
    LEARN("learn", "Học", "Học giải", Icons.Filled.School),
    LIBRARY("library", "Công thức", "Công thức", Icons.AutoMirrored.Filled.MenuBook),
    PRACTICE("practice", "Luyện", "Luyện tập", Icons.Filled.Style),
    SOLVE("solve", "Giải", "Giải khối", Icons.Filled.CameraAlt),
    TIMER("timer", "Giờ", "Bấm giờ", Icons.Filled.Timer),
    FREE("free", "Xoay", "Xoay tự do", Icons.Filled.Cached),
}

@Composable
fun RubikApp() {
    val nav = rememberNavController()
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    val current by nav.currentBackStackEntryAsState()
    val route = current?.destination?.route

    if (wide) {
        Row(Modifier.fillMaxSize()) {
            NavigationRail {
                Tab.entries.forEach { tab ->
                    NavigationRailItem(
                        selected = route == tab.route,
                        onClick = { nav.goTo(tab) },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = { Text(tab.label) },
                    )
                }
            }
            Scaffold { inner -> Tabs(nav, Modifier.padding(inner)) }
        }
    } else {
        Scaffold(
            bottomBar = {
                NavigationBar {
                    Tab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = { nav.goTo(tab) },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        )
                    }
                }
            },
        ) { inner -> Tabs(nav, Modifier.padding(inner)) }
    }
}

private fun NavHostController.goTo(tab: Tab) = navigate(tab.route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

@Composable
private fun Tabs(nav: NavHostController, modifier: Modifier) {
    NavHost(nav, startDestination = Tab.LEARN.route, modifier = modifier) {
        composable(Tab.LEARN.route) {
            ComingSoon(Tab.LEARN, "Lộ trình Người mới (7 bước) và CFOP, mỗi bài có tình huống mẫu phát trên khối 3D.", "Giai đoạn 3")
        }
        composable(Tab.LIBRARY.route) {
            ComingSoon(Tab.LIBRARY, "Thư viện F2L, OLL, PLL, COLL, WV: lọc theo nhóm, chọn cách xoay, đánh dấu đã thuộc.", "Giai đoạn 3")
        }
        composable(Tab.PRACTICE.route) {
            ComingSoon(Tab.PRACTICE, "Thẻ ghi nhớ kiểu Leitner: công thức chưa nhớ được hỏi lại thường xuyên hơn.", "Giai đoạn 4")
        }
        composable(Tab.SOLVE.route) {
            ComingSoon(Tab.SOLVE, "Tô màu hoặc quét bằng camera, rồi giải theo CFOP bằng các công thức trong thư viện.", "Giai đoạn 5–7")
        }
        composable(Tab.TIMER.route) {
            ComingSoon(Tab.TIMER, "Bấm giờ có chuỗi xáo trộn, lịch sử và ao5 / ao12.", "Giai đoạn 4")
        }
        composable(Tab.FREE.route) { FreeTurnScreen() }
    }
}
