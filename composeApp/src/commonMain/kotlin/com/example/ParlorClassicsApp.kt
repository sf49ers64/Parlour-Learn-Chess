package com.example

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.resources.Res
import com.example.resources.tab_lessons
import com.example.resources.tab_practice
import com.example.resources.tab_rules
import com.example.resources.tab_settings
import com.example.ui.screens.*
import com.example.ui.theme.AllTableFinishes
import com.example.ui.theme.EmeraldBaizeTable
import com.example.ui.theme.ParlorClassicsTheme
import com.example.viewmodel.ParlorTab
import com.example.viewmodel.ParlorViewModel
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private data class ParlorNavItem(
    val tab: ParlorTab,
    val labelRes: StringResource,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val parlorNavItems = listOf(
    ParlorNavItem(ParlorTab.LESSONS, Res.string.tab_lessons, Icons.Rounded.School, Icons.Outlined.School),
    ParlorNavItem(ParlorTab.PRACTICE, Res.string.tab_practice, Icons.Rounded.SportsEsports, Icons.Outlined.SportsEsports),
    ParlorNavItem(
        ParlorTab.REFERENCE,
        Res.string.tab_rules,
        Icons.AutoMirrored.Rounded.MenuBook,
        Icons.AutoMirrored.Outlined.MenuBook
    ),
    ParlorNavItem(ParlorTab.TABLE, Res.string.tab_settings, Icons.Rounded.Tune, Icons.Outlined.Tune)
)

private enum class RootDestination { HALL, LESSON, PRACTICE }

@Composable
fun ParlorClassicsApp(
    viewModel: ParlorViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val finish = AllTableFinishes.find { it.id == uiState.settings.tableFinishId } ?: EmeraldBaizeTable

    val destination = when {
        uiState.activeLesson != null -> RootDestination.LESSON
        uiState.activePracticeBoard != null -> RootDestination.PRACTICE
        else -> RootDestination.HALL
    }

    ParlorClassicsTheme(
        darkTheme = uiState.settings.darkParlorMode,
        tableFinish = finish
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            AnimatedContent(
                targetState = destination,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "parlor_root_transition"
            ) { target ->
                when (target) {
                    RootDestination.LESSON -> {
                        val session = uiState.activeLesson
                        if (session != null) {
                            ActiveLessonScreen(
                                uiState = uiState,
                                session = session,
                                viewModel = viewModel
                            )
                        } else {
                            ParlorHallScaffold(viewModel = viewModel)
                        }
                    }
                    RootDestination.PRACTICE -> {
                        val board = uiState.activePracticeBoard
                        if (board != null) {
                            ActiveGameTableScreen(
                                uiState = uiState,
                                chessState = board,
                                viewModel = viewModel
                            )
                        } else {
                            ParlorHallScaffold(viewModel = viewModel)
                        }
                    }
                    RootDestination.HALL -> ParlorHallScaffold(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun ParlorHallScaffold(
    viewModel: ParlorViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 700.dp

        if (useNavRail) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Spacer(Modifier.height(12.dp))
                    parlorNavItems.forEach { item ->
                        val selected = uiState.selectedTab == item.tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(item.tab) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = stringResource(item.labelRes)
                                )
                            },
                            label = { Text(stringResource(item.labelRes)) },
                            modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}")
                        )
                    }
                }
                ParlorTabBody(
                    viewModel = viewModel,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            var bottomBarVisible by remember { mutableStateOf(true) }
            val hideOnScroll = remember {
                object : NestedScrollConnection {
                    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                        if (available.y < -4f) bottomBarVisible = false
                        else if (available.y > 4f) bottomBarVisible = true
                        return Offset.Zero
                    }
                }
            }
            LaunchedEffect(uiState.selectedTab) { bottomBarVisible = true }

            Scaffold(
                modifier = Modifier.nestedScroll(hideOnScroll),
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    AnimatedVisibility(
                        visible = bottomBarVisible,
                        enter = expandVertically(expandFrom = Alignment.Top),
                        exit = shrinkVertically(shrinkTowards = Alignment.Top)
                    ) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            parlorNavItems.forEach { item ->
                                val selected = uiState.selectedTab == item.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(item.labelRes)) },
                                    modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                ParlorTabBody(
                    viewModel = viewModel,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
            }
        }
    }
}

@Composable
private fun ParlorTabBody(
    viewModel: ParlorViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    AnimatedContent(
        targetState = uiState.selectedTab,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        modifier = modifier,
        label = "parlor_tab_transition"
    ) { tab ->
        when (tab) {
            ParlorTab.LESSONS -> LessonsPathScreen(
                uiState = uiState,
                onOpenLesson = { viewModel.openLesson(it) },
                onContinueRecommended = { viewModel.openRecommendedLesson() },
                onOpenPractice = { viewModel.selectTab(ParlorTab.PRACTICE) }
            )
            ParlorTab.PRACTICE -> PracticeHallScreen(
                uiState = uiState,
                onSelectPlayMode = { viewModel.setPlayMode(it) },
                onSelectDifficulty = { viewModel.setDifficulty(it) },
                onStartPracticeMatch = { viewModel.startPracticeMatch() },
                onGoToLessons = { viewModel.selectTab(ParlorTab.LESSONS) }
            )
            ParlorTab.REFERENCE -> ChessReferenceScreen(
                onStartPractice = { viewModel.startPracticeMatch() },
                onContinueLessons = { viewModel.selectTab(ParlorTab.LESSONS) }
            )
            ParlorTab.TABLE -> TableSettingsScreen(
                uiState = uiState,
                onToggleDarkMode = { viewModel.setDarkParlorMode(it) },
                onSelectFinish = { viewModel.setTableFinish(it) },
                onToggleHaptics = { viewModel.setHapticsEnabled(it) },
                onToggleSfx = { viewModel.setSfxEnabled(it) },
                onToggleMusic = { viewModel.setMusicEnabled(it) },
                onSelectMusicTrack = { viewModel.setMusicTrack(it) },
                onChangeMusicVolume = { viewModel.previewMusicVolume(it) },
                onChangeMusicVolumeFinished = { viewModel.commitMusicVolume() },
                onToggleCoordinates = { viewModel.setShowCoordinates(it) },
                onToggleCommentary = { viewModel.setShowCommentary(it) },
                onResetProgress = { viewModel.resetAllLessonProgress() }
            )
        }
    }
}
