package com.ilham.app.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ilham.app.R
import com.ilham.app.prayer.PrayerViewModel
import com.ilham.app.adhkar.AdhkarViewModel
import com.ilham.app.duas.DuaViewModel
import com.ilham.app.hadith.HadithViewModel
import com.ilham.app.ui.hadith.HadithDetailScreen
import com.ilham.app.ui.hadith.HadithListScreen
import com.ilham.app.ui.duas.DuaCategoryScreen
import com.ilham.app.ui.duas.DuasSegmentScreen
import com.ilham.app.ui.duas.DuasSegmentsScreen
import com.ilham.app.quran.MushafViewModel
import com.ilham.app.ui.adhkar.AdhkarDetailScreen
import com.ilham.app.ui.adhkar.AdhkarListScreen
import com.ilham.app.ui.mushaf.MushafListScreen
import com.ilham.app.ui.mushaf.MushafSurahScreen

private const val QURAN_LIST_ROUTE = "quran/list"
private const val QURAN_SURAH_ROUTE = "quran/surah/{surah}"
private const val ADHKAR_LIST_ROUTE = "adhkar/list"
private const val ADHKAR_ITEM_ROUTE = "adhkar/item/{id}"
private const val HADITH_LIST_ROUTE = "hadith/list"
private const val HADITH_ITEM_ROUTE = "hadith/item/{sr}"
private const val DUAS_LIST_ROUTE = "duas/list"
private const val DUAS_SEGMENT_ROUTE = "duas/segment/{segment}"
private const val DUAS_CATEGORY_ROUTE = "duas/category/{segment}/{category}"

private enum class Section(val route: String, @StringRes val title: Int, val icon: ImageVector) {
    PRAYER("prayer", R.string.prayer_title, Icons.Outlined.AccessTime),
    QURAN("quran", R.string.quran_title, Icons.Outlined.MenuBook),
    ADHKAR("adhkar", R.string.adhkar_title, Icons.Outlined.WbSunny),
    DUAS("duas", R.string.duas_title, Icons.Outlined.VolunteerActivism),
    HADITH("hadith", R.string.hadith_title, Icons.Outlined.FormatQuote),
    MEMORIZATION("memorization", R.string.memorization_title, Icons.Outlined.Headphones),
    CHALLENGE("challenge", R.string.challenge_title, Icons.Outlined.EmojiEvents),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IlhamApp() {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val snackbar = remember { SnackbarHostState() }
    val prayerViewModel: PrayerViewModel = viewModel()
    val mushafViewModel: MushafViewModel = viewModel()
    val adhkarViewModel: AdhkarViewModel = viewModel()
    val duaViewModel: DuaViewModel = viewModel()
    val hadithViewModel: HadithViewModel = viewModel()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.app_name), fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.primary,
                ),
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                Section.entries.forEach { section ->
                    val selected = backStack?.destination?.hierarchy?.any { it.route == section.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(section.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(section.icon, contentDescription = null, modifier = Modifier.size(22.dp)) },
                        label = { Text(stringResource(section.title), fontSize = 10.sp, maxLines = 1) },
                        alwaysShowLabel = true,
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Section.PRAYER.route,
            modifier = Modifier.padding(padding),
        ) {
            composable(Section.PRAYER.route) { PrayerScreen(prayerViewModel, snackbar) }
            navigation(startDestination = QURAN_LIST_ROUTE, route = Section.QURAN.route) {
                composable(QURAN_LIST_ROUTE) {
                    MushafListScreen(mushafViewModel) { surah -> navController.navigate("quran/surah/$surah") }
                }
                composable(
                    QURAN_SURAH_ROUTE,
                    arguments = listOf(navArgument("surah") { type = NavType.IntType }),
                ) { entry ->
                    MushafSurahScreen(
                        viewModel = mushafViewModel,
                        surahNumber = entry.arguments?.getInt("surah") ?: 1,
                        onBack = { navController.popBackStack() },
                        onOpenSurah = { surah ->
                            navController.navigate("quran/surah/$surah") { popUpTo(QURAN_LIST_ROUTE) }
                        },
                    )
                }
            }
            navigation(startDestination = ADHKAR_LIST_ROUTE, route = Section.ADHKAR.route) {
                composable(ADHKAR_LIST_ROUTE) {
                    AdhkarListScreen(adhkarViewModel) { id -> navController.navigate("adhkar/item/$id") }
                }
                composable(
                    ADHKAR_ITEM_ROUTE,
                    arguments = listOf(navArgument("id") { type = NavType.StringType }),
                ) { entry ->
                    AdhkarDetailScreen(
                        viewModel = adhkarViewModel,
                        dhikrId = entry.arguments?.getString("id").orEmpty(),
                        onBack = { navController.popBackStack() },
                    )
                }
            }
            navigation(startDestination = DUAS_LIST_ROUTE, route = Section.DUAS.route) {
                composable(DUAS_LIST_ROUTE) {
                    DuasSegmentsScreen(duaViewModel) { segment -> navController.navigate("duas/segment/$segment") }
                }
                composable(
                    DUAS_SEGMENT_ROUTE,
                    arguments = listOf(navArgument("segment") { type = NavType.IntType }),
                ) { entry ->
                    DuasSegmentScreen(
                        viewModel = duaViewModel,
                        segmentId = entry.arguments?.getInt("segment") ?: 0,
                        onBack = { navController.popBackStack() },
                        onOpenCategory = { category ->
                            val segment = entry.arguments?.getInt("segment") ?: 0
                            navController.navigate("duas/category/$segment/$category")
                        },
                    )
                }
                composable(
                    DUAS_CATEGORY_ROUTE,
                    arguments = listOf(
                        navArgument("segment") { type = NavType.IntType },
                        navArgument("category") { type = NavType.IntType },
                    ),
                ) { entry ->
                    DuaCategoryScreen(
                        viewModel = duaViewModel,
                        segmentId = entry.arguments?.getInt("segment") ?: 0,
                        categoryId = entry.arguments?.getInt("category") ?: 0,
                        onBack = { navController.popBackStack() },
                    )
                }
            }
            navigation(startDestination = HADITH_LIST_ROUTE, route = Section.HADITH.route) {
                composable(HADITH_LIST_ROUTE) {
                    HadithListScreen(hadithViewModel) { sr -> navController.navigate("hadith/item/$sr") }
                }
                composable(
                    HADITH_ITEM_ROUTE,
                    arguments = listOf(navArgument("sr") { type = NavType.StringType }),
                ) { entry ->
                    HadithDetailScreen(
                        viewModel = hadithViewModel,
                        srNo = entry.arguments?.getString("sr").orEmpty(),
                        onBack = { navController.popBackStack() },
                    )
                }
            }
            Section.entries.filter { it != Section.PRAYER && it != Section.QURAN && it != Section.ADHKAR && it != Section.DUAS && it != Section.HADITH }.forEach { section ->
                composable(section.route) { PlaceholderScreen(section.title, section.icon) }
            }
        }
    }
}

@Composable
private fun PlaceholderScreen(@StringRes title: Int, icon: ImageVector) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(18.dp))
        Text(stringResource(title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Text(stringResource(R.string.placeholder_message), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}
