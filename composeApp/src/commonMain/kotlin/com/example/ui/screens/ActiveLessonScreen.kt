package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.platform.PlatformBackHandler
import com.example.resources.Res
import com.example.resources.cd_back_button
import com.example.resources.cd_rules_button
import com.example.ui.boards.ChessBoardView
import com.example.ui.theme.*
import com.example.viewmodel.ActiveLessonSession
import com.example.viewmodel.LessonFeedbackTone
import com.example.viewmodel.ParlorUiState
import com.example.viewmodel.ParlorViewModel
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveLessonScreen(
    uiState: ParlorUiState,
    session: ActiveLessonSession,
    viewModel: ParlorViewModel,
    modifier: Modifier = Modifier
) {
    val tableFinish = LocalTableFinish.current
    val haptic = LocalHapticFeedback.current
    val settings = uiState.settings
    val lesson = session.lesson
    val isPersistedComplete = lesson.id in settings.completedLessonIds
    val nextLesson = ChessCurriculum.nextAfter(lesson.id)
    val prevLesson = ChessCurriculum.previousBefore(lesson.id)

    fun triggerHaptic() {
        if (settings.hapticsEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    PlatformBackHandler {
        viewModel.closeLesson()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Lesson ${lesson.number} of ${uiState.totalLessonsCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrassGoldBright
                        )
                        Text(
                            text = lesson.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmIvory,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = { viewModel.closeLesson() },
                        modifier = Modifier.testTag("lesson_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(Res.string.cd_back_button),
                            tint = WarmIvory
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            triggerHaptic()
                            viewModel.restartActiveLesson()
                        },
                        modifier = Modifier.testTag("lesson_restart_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Restart lesson",
                            tint = WarmIvory
                        )
                    }
                    IconButton(
                        onClick = { viewModel.toggleReferenceSheet(true) },
                        modifier = Modifier.testTag("lesson_reference_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = stringResource(Res.string.cd_rules_button),
                            tint = BrassGoldBright
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ParlorEspresso.copy(alpha = 0.92f)
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(tableFinish.feltTop, tableFinish.feltBottom, ParlorEspresso)
                    )
                )
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Lesson progress strip
                    LessonHeaderStatusStrip(
                        lesson = lesson,
                        completed = isPersistedComplete || session.isLessonCompletedInSession,
                        solvedExercises = session.exerciseSolvedIds.size,
                        totalExercises = lesson.exercises.size,
                        quizSolved = session.quizSolved
                    )

                    // Prof Barnaby's live instruction card
                    ProfBarnabyCoachCard(
                        message = session.coachMessage,
                        tone = session.coachTone
                    )

                    // Part 1: Lesson Explanation
                    LessonConceptsCard(lesson = lesson)

                    // Part 2: Interactive Step-Through Demonstration
                    LessonDemonstrationCard(
                        session = session,
                        showCoordinates = settings.showCoordinates || lesson.number == 1,
                        onPrevStep = {
                            triggerHaptic()
                            viewModel.previousDemoStep()
                        },
                        onNextStep = {
                            triggerHaptic()
                            viewModel.nextDemoStep()
                        }
                    )

                    // Part 3: Guided Interactive Chessboard Exercise
                    LessonExerciseCard(
                        session = session,
                        showCoordinates = settings.showCoordinates || session.currentExercise.forceCoordinates,
                        onSelectExercise = { idx ->
                            triggerHaptic()
                            viewModel.selectExercise(idx)
                        },
                        onSquareTap = { pos ->
                            triggerHaptic()
                            viewModel.onLessonBoardSquareTap(pos)
                        },
                        onSelectPromotion = { type ->
                            triggerHaptic()
                            viewModel.onLessonPromotionSelected(type)
                        },
                        onDismissPromotion = { viewModel.dismissLessonPromotion() },
                        onRequestHint = {
                            triggerHaptic()
                            viewModel.requestLessonHint()
                        },
                        onResetExercise = {
                            triggerHaptic()
                            viewModel.resetCurrentExercise()
                        }
                    )

                    // Part 4: Knowledge Check
                    LessonKnowledgeCheckCard(
                        session = session,
                        onSelectOption = { idx ->
                            triggerHaptic()
                            viewModel.answerLessonQuiz(idx)
                        }
                    )

                    // Part 5: Lesson Footer & Progression Controls
                    LessonProgressionFooter(
                        lesson = lesson,
                        completed = isPersistedComplete || session.isLessonCompletedInSession,
                        prevLesson = prevLesson,
                        nextLesson = nextLesson,
                        onPrevLesson = { viewModel.openPreviousLesson() },
                        onNextLesson = { viewModel.openNextLesson() },
                        onBackToPath = { viewModel.closeLesson() },
                        onStartPractice = { viewModel.startPracticeMatch() }
                    )

                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }

    if (uiState.showReferenceSheet) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.toggleReferenceSheet(false) },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .navigationBarsPadding()
            ) {
                ChessReferenceContentCard()
            }
        }
    }
}

@Composable
private fun LessonHeaderStatusStrip(
    lesson: ChessLesson,
    completed: Boolean,
    solvedExercises: Int,
    totalExercises: Int,
    quizSolved: Boolean
) {
    Surface(
        color = ParlorEspresso.copy(alpha = 0.78f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = lesson.stage.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = BrassGoldBright
                )
                Surface(
                    color = if (completed) EmeraldContainer else ParlorWalnutSurface,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, if (completed) EmeraldBaizeLight else BrassOutline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (completed) Icons.Rounded.CheckCircle else Icons.Rounded.School,
                            contentDescription = null,
                            tint = if (completed) EmeraldBaizeLight else BrassGoldBright,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (completed) "Completed" else lesson.estimatedMinutes,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (completed) EmeraldBaizeLight else WarmIvory
                        )
                    }
                }
            }
            Text(
                text = "Board Exercises: $solvedExercises/$totalExercises · Knowledge Check: ${if (quizSolved) "1/1" else "0/1"}",
                style = MaterialTheme.typography.labelSmall,
                color = WarmSand
            )
        }
    }
}

@Composable
fun ProfBarnabyCoachCard(
    message: String,
    tone: LessonFeedbackTone,
    modifier: Modifier = Modifier
) {
    val borderColor = when (tone) {
        LessonFeedbackTone.SUCCESS -> EmeraldBaizeLight
        LessonFeedbackTone.WARNING -> CrimsonVelvet
        LessonFeedbackTone.HINT -> BrassGoldBright
        LessonFeedbackTone.NEUTRAL -> BrassGold.copy(alpha = 0.55f)
    }
    val containerColor = when (tone) {
        LessonFeedbackTone.SUCCESS -> EmeraldBaizeDeep.copy(alpha = 0.95f)
        LessonFeedbackTone.WARNING -> CrimsonContainer.copy(alpha = 0.92f)
        LessonFeedbackTone.HINT -> BrassGoldContainer.copy(alpha = 0.95f)
        LessonFeedbackTone.NEUTRAL -> ParlorMahogany.copy(alpha = 0.94f)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("prof_barnaby_coach_card"),
        color = containerColor,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.5.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(ProfBarnaby.portraitRes),
                contentDescription = ProfBarnaby.DISPLAY_NAME,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .border(2.dp, borderColor, CircleShape)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = ProfBarnaby.DISPLAY_NAME,
                        style = MaterialTheme.typography.labelLarge,
                        color = BrassGoldBright
                    )
                    Text(
                        text = "· ${ProfBarnaby.TITLE}",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmSand
                    )
                }
                Text(
                    text = "“$message”",
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    color = WarmIvory
                )
            }
        }
    }
}

@Composable
private fun LessonConceptsCard(lesson: ChessLesson) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoStories,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "1. Key Concepts",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            lesson.sections.forEach { section ->
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = section.heading,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = section.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun LessonDemonstrationCard(
    session: ActiveLessonSession,
    showCoordinates: Boolean,
    onPrevStep: () -> Unit,
    onNextStep: () -> Unit
) {
    val demo = session.currentDemo
    val totalSteps = session.lesson.demoSteps.size

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lesson_demo_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Visibility,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "2. Demonstration",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "Example ${session.demoStepIndex + 1} / $totalSteps",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = demo.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = demo.explanation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            ChessBoardView(
                state = demo.state,
                showCoordinates = showCoordinates,
                onSquareTap = {},
                onSelectPromotion = {},
                onDismissPromotion = {},
                interactive = false,
                focusSquares = demo.focusSquares,
                targetSquares = demo.targetSquares,
                boardTestTag = "demo_chess_board",
                modifier = Modifier.widthIn(max = 400.dp)
            )

            if (totalSteps > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onPrevStep,
                        enabled = session.demoStepIndex > 0,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .testTag("demo_prev_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Previous")
                    }
                    Button(
                        onClick = onNextStep,
                        enabled = session.demoStepIndex < totalSteps - 1,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .testTag("demo_next_button")
                    ) {
                        Text("Next Example")
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonExerciseCard(
    session: ActiveLessonSession,
    showCoordinates: Boolean,
    onSelectExercise: (Int) -> Unit,
    onSquareTap: (com.example.engine.GridPos) -> Unit,
    onSelectPromotion: (com.example.engine.ChessPieceType) -> Unit,
    onDismissPromotion: () -> Unit,
    onRequestHint: () -> Unit,
    onResetExercise: () -> Unit
) {
    val exercise = session.currentExercise
    val solved = session.isCurrentExerciseSolved
    val totalEx = session.lesson.exercises.size
    val hintTargetSquares = if (session.exerciseHintVisible) {
        when (val g = exercise.goal) {
            is ExerciseGoal.TapSquare -> setOf(g.target)
            is ExerciseGoal.PlayMove -> emptySet()
        }
    } else emptySet()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lesson_exercise_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(
            width = if (solved) 1.8.dp else 1.dp,
            color = if (solved) EmeraldBaizeLight else MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (solved) Icons.Rounded.CheckCircle else Icons.Rounded.Extension,
                        contentDescription = null,
                        tint = if (solved) EmeraldBaizeLight else MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "3. Guided Exercise",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = if (solved) "Solved" else "Your Turn",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (solved) EmeraldBaizeLight else MaterialTheme.colorScheme.primary
                )
            }

            if (totalEx > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    session.lesson.exercises.forEachIndexed { idx, ex ->
                        val exDone = ex.id in session.exerciseSolvedIds
                        FilterChip(
                            selected = idx == session.exerciseIndex,
                            onClick = { onSelectExercise(idx) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("exercise_tab_$idx"),
                            leadingIcon = if (exDone) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Solved",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            label = {
                                Text(
                                    text = "Drill ${idx + 1}",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = exercise.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = exercise.prompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            ChessBoardView(
                state = session.exerciseBoard,
                showCoordinates = showCoordinates,
                onSquareTap = onSquareTap,
                onSelectPromotion = onSelectPromotion,
                onDismissPromotion = onDismissPromotion,
                interactive = true,
                focusSquares = exercise.highlightSquares,
                targetSquares = hintTargetSquares,
                boardTestTag = "exercise_chess_board",
                modifier = Modifier.widthIn(max = 460.dp)
            )

            // Live coach feedback inline below the board for immediate visibility on narrow screens
            ProfBarnabyCoachCard(
                message = session.coachMessage,
                tone = session.coachTone
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onRequestHint,
                    enabled = !solved,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .testTag("exercise_hint_button")
                ) {
                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Hint")
                }
                OutlinedButton(
                    onClick = onResetExercise,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .testTag("exercise_reset_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reset")
                }
            }

            if (solved && session.exerciseIndex < totalEx - 1) {
                Button(
                    onClick = { onSelectExercise(session.exerciseIndex + 1) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("exercise_next_drill_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrassGold,
                        contentColor = ParlorEspresso
                    )
                ) {
                    Text("Next Drill (${session.exerciseIndex + 2} of $totalEx)")
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun LessonKnowledgeCheckCard(
    session: ActiveLessonSession,
    onSelectOption: (Int) -> Unit
) {
    val question = session.lesson.knowledgeCheck
    val isUnlocked = session.allExercisesSolved
    val solvedCount = session.exerciseSolvedIds.size
    val totalCount = session.lesson.exercises.size

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lesson_quiz_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(
            width = if (session.quizSolved) 1.8.dp else 1.dp,
            color = if (session.quizSolved) EmeraldBaizeLight else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = when {
                            !isUnlocked -> Icons.Rounded.Lock
                            session.quizSolved -> Icons.Rounded.CheckCircle
                            else -> Icons.Rounded.Quiz
                        },
                        contentDescription = if (!isUnlocked) "Locked" else null,
                        tint = when {
                            !isUnlocked -> MaterialTheme.colorScheme.onSurfaceVariant
                            session.quizSolved -> EmeraldBaizeLight
                            else -> MaterialTheme.colorScheme.primary
                        }
                    )
                    Text(
                        text = "4. Knowledge Check",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                when {
                    !isUnlocked -> {
                        Text(
                            text = "Locked",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("quiz_locked_label")
                        )
                    }
                    session.quizSolved -> {
                        Text(
                            text = "Correct",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldBaizeLight
                        )
                    }
                }
            }

            if (!isUnlocked) {
                Surface(
                    color = BrassGoldContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quiz_locked_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = BrassGoldBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (totalCount == 1) {
                                "Complete the guided board exercise above to unlock this knowledge check."
                            } else {
                                "Complete all $totalCount guided board exercises above ($solvedCount/$totalCount solved) to unlock this knowledge check."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmIvory
                        )
                    }
                }
            }

            Text(
                text = question.prompt,
                style = MaterialTheme.typography.titleSmall,
                color = if (isUnlocked) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
            )

            question.options.forEachIndexed { idx, optionText ->
                val isSelected = isUnlocked && session.selectedQuizOption == idx
                val isCorrectChoice = idx == question.correctIndex
                val bgColor = when {
                    !isUnlocked -> MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.35f)
                    isSelected && isCorrectChoice -> EmeraldContainer.copy(alpha = 0.85f)
                    isSelected && !isCorrectChoice -> CrimsonContainer.copy(alpha = 0.78f)
                    else -> MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.65f)
                }
                val borderColor = when {
                    !isUnlocked -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    isSelected && isCorrectChoice -> EmeraldBaizeLight
                    isSelected && !isCorrectChoice -> CrimsonVelvet
                    else -> MaterialTheme.colorScheme.outlineVariant
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .selectable(
                            selected = isSelected,
                            enabled = isUnlocked,
                            role = Role.RadioButton,
                            onClick = { onSelectOption(idx) }
                        )
                        .testTag("quiz_option_$idx"),
                    shape = RoundedCornerShape(14.dp),
                    color = bgColor,
                    border = BorderStroke(if (isSelected) 1.8.dp else 1.dp, borderColor)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = when {
                                !isUnlocked -> Icons.Rounded.Lock
                                isSelected && isCorrectChoice -> Icons.Rounded.CheckCircle
                                isSelected -> Icons.Rounded.Cancel
                                else -> Icons.Rounded.RadioButtonUnchecked
                            },
                            contentDescription = null,
                            tint = when {
                                !isUnlocked -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                isSelected && isCorrectChoice -> EmeraldBaizeLight
                                isSelected -> CrimsonVelvet
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = optionText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = when {
                                !isUnlocked -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.48f)
                                isSelected -> WarmIvory
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }

            if (isUnlocked && session.selectedQuizOption != null) {
                Text(
                    text = if (session.quizSolved) "${ProfBarnaby.DISPLAY_NAME}: ${question.correctFeedback}"
                    else "${ProfBarnaby.DISPLAY_NAME}: ${question.incorrectFeedback}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = if (session.quizSolved) EmeraldBaizeLight else MaterialTheme.colorScheme.tertiary
                )
            }
        }
    }
}

@Composable
private fun LessonProgressionFooter(
    lesson: ChessLesson,
    completed: Boolean,
    prevLesson: ChessLesson?,
    nextLesson: ChessLesson?,
    onPrevLesson: () -> Unit,
    onNextLesson: () -> Unit,
    onBackToPath: () -> Unit,
    onStartPractice: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lesson_footer_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (completed) ParlorMahogany else MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(
            width = if (completed) 2.dp else 1.dp,
            color = if (completed) BrassGoldBright else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (completed) Icons.Rounded.EmojiEvents else Icons.Rounded.Flag,
                    contentDescription = null,
                    tint = if (completed) BrassGoldBright else MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (completed) "Lesson ${lesson.number} Complete!" else "Complete This Lesson",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (completed) WarmIvory else MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = if (completed) {
                    lesson.completionLine
                } else {
                    "Solve the guided board exercise${if (lesson.exercises.size > 1) "s" else ""} and answer the knowledge check above to mark this lesson complete."
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (completed) WarmSand else MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (prevLesson != null) {
                    OutlinedButton(
                        onClick = onPrevLesson,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("prev_lesson_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Lesson ${prevLesson.number}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                } else {
                    OutlinedButton(
                        onClick = onBackToPath,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("All Lessons")
                    }
                }

                if (nextLesson != null) {
                    Button(
                        onClick = onNextLesson,
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("next_lesson_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrassGold,
                            contentColor = ParlorEspresso
                        )
                    ) {
                        Text(
                            text = "Next: Lesson ${nextLesson.number}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                } else {
                    Button(
                        onClick = onStartPractice,
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("finish_curriculum_practice_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrassGold,
                            contentColor = ParlorEspresso
                        )
                    ) {
                        Text("Practice Chess")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
