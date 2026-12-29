package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.*
import com.example.model.*
import com.example.platform.PlatformBackHandler
import com.example.resources.Res
import com.example.resources.cd_back_button
import com.example.resources.cd_rules_button
import com.example.ui.boards.ChessBoardView
import com.example.ui.theme.*
import com.example.viewmodel.ParlorUiState
import com.example.viewmodel.ParlorViewModel
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveGameTableScreen(
    uiState: ParlorUiState,
    chessState: ChessState,
    viewModel: ParlorViewModel,
    modifier: Modifier = Modifier
) {
    val tableFinish = LocalTableFinish.current
    val haptic = LocalHapticFeedback.current
    val settings = uiState.settings

    fun triggerTapHaptic() {
        if (settings.hapticsEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    var showExitConfirm by rememberSaveable { mutableStateOf(false) }
    fun requestExit() {
        if (chessState.outcome == MatchOutcome.ONGOING && uiState.undoStack.isNotEmpty()) {
            showExitConfirm = true
        } else {
            viewModel.exitPracticeMatch()
        }
    }

    PlatformBackHandler {
        requestExit()
    }

    val canUndo = uiState.undoStack.isNotEmpty() && !uiState.isInstructorThinking
    val canHint = chessState.outcome == MatchOutcome.ONGOING && !uiState.isInstructorThinking && !uiState.isComputingHint

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Chess Practice Table",
                        style = MaterialTheme.typography.titleLarge,
                        color = WarmIvory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = { requestExit() },
                        modifier = Modifier.testTag("game_back_button")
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
                            triggerTapHaptic()
                            viewModel.undoPracticeMove()
                        },
                        enabled = canUndo,
                        modifier = Modifier.testTag("action_undo_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = "Undo move",
                            tint = if (canUndo) WarmIvory else WarmSand.copy(alpha = 0.35f)
                        )
                    }
                    IconButton(
                        onClick = {
                            triggerTapHaptic()
                            viewModel.requestPracticeHint()
                        },
                        enabled = canHint,
                        modifier = Modifier.testTag("action_hint_button")
                    ) {
                        if (uiState.isComputingHint) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = BrassGoldBright
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = "Move hint",
                                tint = if (canHint) BrassGoldBright else WarmSand.copy(alpha = 0.35f)
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            triggerTapHaptic()
                            viewModel.restartPracticeMatch()
                        },
                        modifier = Modifier.testTag("action_restart_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "New match",
                            tint = WarmIvory
                        )
                    }
                    IconButton(
                        onClick = { viewModel.toggleReferenceSheet(true) },
                        modifier = Modifier.testTag("game_rules_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = stringResource(Res.string.cd_rules_button),
                            tint = BrassGoldBright
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ParlorEspresso.copy(alpha = 0.88f)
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
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (settings.showCommentary) {
                    InstructorCommentaryPlaque(
                        playMode = settings.playMode,
                        difficulty = settings.difficulty,
                        commentary = uiState.instructorCommentary,
                        isThinking = uiState.isInstructorThinking,
                        onOpenMatchSetup = { viewModel.toggleQuickSetupSheet(true) }
                    )
                } else {
                    TextButton(
                        onClick = { viewModel.toggleQuickSetupSheet(true) },
                        modifier = Modifier.testTag("game_setup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = BrassGoldBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Practice setup", color = WarmIvory)
                    }
                }

                ChessScoreAndTurnPlaque(
                    chessState = chessState,
                    playMode = settings.playMode
                )

                ChessBoardView(
                    state = chessState,
                    showCoordinates = settings.showCoordinates,
                    onSquareTap = { pos ->
                        triggerTapHaptic()
                        viewModel.onPracticeSquareTap(pos)
                    },
                    onSelectPromotion = { type ->
                        triggerTapHaptic()
                        viewModel.onPracticePromotionSelected(type)
                    },
                    onDismissPromotion = { viewModel.dismissPracticePromotion() }
                )

                // Status ribbon
                Surface(
                    color = ParlorEspresso.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, tableFinish.brassTrim.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = chessState.statusNote,
                        style = MaterialTheme.typography.labelLarge,
                        color = WarmIvory,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                    )
                }

                // Offer Draw when either side is down to a bare king
                if (ChessEngine.canOfferDraw(chessState)) {
                    val humanCanOffer = settings.playMode == PlayMode.PASS_AND_PLAY ||
                        (chessState.turn == ChessColor.WHITE && !uiState.isInstructorThinking)
                    OutlinedButton(
                        onClick = {
                            triggerTapHaptic()
                            viewModel.offerPracticeDraw()
                        },
                        enabled = humanCanOffer,
                        border = BorderStroke(1.dp, BrassGold),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BrassGoldBright),
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .testTag("offer_draw_button")
                    ) {
                        Icon(Icons.Rounded.Handshake, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Offer Draw")
                    }
                }

                AnimatedVisibility(
                    visible = chessState.outcome != MatchOutcome.ONGOING,
                    enter = fadeIn() + slideInVertically { it / 2 }
                ) {
                    MatchOutcomeCard(
                        outcome = chessState.outcome,
                        playMode = settings.playMode,
                        onRematch = { viewModel.restartPracticeMatch() },
                        onExit = { viewModel.exitPracticeMatch() }
                    )
                }

                Spacer(Modifier.height(8.dp))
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

    if (uiState.pendingDrawOffer) {
        val offererName = if (chessState.turn == ChessColor.WHITE) "White" else "Black"
        val answererName = if (chessState.turn == ChessColor.WHITE) "Black" else "White"
        AlertDialog(
            onDismissRequest = { viewModel.answerPracticeDraw(false) },
            title = { Text("$offererName offers a draw") },
            text = { Text("$answererName, pass the device back with your answer. Accept the draw?") },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.answerPracticeDraw(true) },
                    modifier = Modifier.testTag("accept_draw_button")
                ) { Text("Accept") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.answerPracticeDraw(false) }) { Text("Play on") }
            }
        )
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("Leave this practice match?") },
            text = { Text("The chess match in progress will be reset.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitConfirm = false
                        viewModel.exitPracticeMatch()
                    },
                    modifier = Modifier.testTag("confirm_exit_button")
                ) { Text("Leave") }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) { Text("Keep playing") }
            }
        )
    }

    if (uiState.showQuickSetupSheet) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.toggleQuickSetupSheet(false) },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            QuickMatchSetupSheet(
                uiState = uiState,
                onSelectMode = { viewModel.changePlayModeAndRestart(it) },
                onSelectDifficulty = { viewModel.setDifficulty(it) },
                onToggleMusic = { viewModel.setMusicEnabled(it) },
                onToggleSfx = { viewModel.setSfxEnabled(it) },
                onClose = { viewModel.toggleQuickSetupSheet(false) }
            )
        }
    }
}

@Composable
private fun InstructorCommentaryPlaque(
    playMode: PlayMode,
    difficulty: Difficulty,
    commentary: String,
    isThinking: Boolean,
    onOpenMatchSetup: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 540.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenMatchSetup)
            .testTag("game_setup_button"),
        color = ParlorMahogany.copy(alpha = 0.9f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (playMode == PlayMode.VS_INSTRUCTOR) {
                    Image(
                        painter = painterResource(ProfBarnaby.portraitRes),
                        contentDescription = ProfBarnaby.DISPLAY_NAME,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .border(2.dp, if (isThinking) LegalMoveGlow else BrassGold, CircleShape)
                    )
                } else {
                    Surface(
                        color = BrassGoldContainer,
                        shape = CircleShape,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Groups, contentDescription = null, tint = BrassGoldBright)
                        }
                    }
                }
                if (isThinking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(52.dp),
                        strokeWidth = 2.dp,
                        color = BrassGoldBright
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (playMode == PlayMode.VS_INSTRUCTOR) {
                        "${ProfBarnaby.DISPLAY_NAME} (${difficulty.label})"
                    } else {
                        "Tabletop Pass & Play"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = BrassGoldBright
                )
                Text(
                    text = if (commentary.isNotBlank()) "“$commentary”" else "Your move across the baize.",
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = WarmIvory,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = "Practice settings",
                tint = WarmSand.copy(alpha = 0.72f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ChessScoreAndTurnPlaque(
    chessState: ChessState,
    playMode: PlayMode
) {
    val p1Name = if (playMode == PlayMode.VS_INSTRUCTOR) "You" else "White"
    val p2Name = if (playMode == PlayMode.VS_INSTRUCTOR) ProfBarnaby.DISPLAY_NAME else "Black"
    val wMat = chessState.capturedByWhite.sumOf { it.materialValue / 100 }
    val bMat = chessState.capturedByBlack.sumOf { it.materialValue / 100 }
    val wSuffix = if (wMat > bMat) " +${wMat - bMat}" else ""
    val bSuffix = if (bMat > wMat) " +${bMat - wMat}" else ""

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TurnChip(
            label = "$p1Name (White)$wSuffix",
            dotColor = PieceIvory,
            isActive = chessState.turn == ChessColor.WHITE && chessState.outcome == MatchOutcome.ONGOING,
            modifier = Modifier.weight(1f)
        )
        TurnChip(
            label = "$p2Name (Black)$bSuffix",
            dotColor = PieceObsidianHighlight,
            isActive = chessState.turn == ChessColor.BLACK && chessState.outcome == MatchOutcome.ONGOING,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun TurnChip(
    label: String,
    dotColor: Color,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = if (isActive) BrassGoldContainer.copy(alpha = 0.92f) else ParlorEspresso.copy(alpha = 0.65f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = if (isActive) 1.8.dp else 1.dp,
            color = if (isActive) BrassGoldBright else WarmIvory.copy(alpha = 0.18f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(dotColor)
                    .border(1.dp, WarmIvory.copy(alpha = 0.7f), CircleShape)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (isActive) BrassGoldBright else WarmSand,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MatchOutcomeCard(
    outcome: MatchOutcome,
    playMode: PlayMode,
    onRematch: () -> Unit,
    onExit: () -> Unit
) {
    val (headline, sub) = when (outcome) {
        MatchOutcome.PLAYER_ONE_WIN -> {
            if (playMode == PlayMode.VS_INSTRUCTOR) "Checkmate Victory!" to "You defeated ${ProfBarnaby.DISPLAY_NAME}!"
            else "White Wins!" to "Checkmate on the practice board."
        }
        MatchOutcome.PLAYER_TWO_WIN -> {
            if (playMode == PlayMode.VS_INSTRUCTOR) "${ProfBarnaby.DISPLAY_NAME} Wins" to "Ready for another study match?"
            else "Black Wins!" to "Checkmate on the practice board."
        }
        MatchOutcome.DRAW -> "Drawn Match" to "Perfect equilibrium on both sides."
        MatchOutcome.ONGOING -> "" to ""
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .testTag("match_outcome_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ParlorMahogany),
        border = BorderStroke(2.dp, BrassGoldBright)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = BrassGoldBright)
                Text(headline, style = MaterialTheme.typography.headlineSmall, color = WarmIvory)
            }
            Text(sub, style = MaterialTheme.typography.bodyMedium, color = WarmSand)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onExit,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("outcome_parlor_button")
                ) {
                    Text("Back to Study", color = WarmIvory)
                }
                Button(
                    onClick = onRematch,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("outcome_rematch_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = ParlorEspresso)
                ) {
                    Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Play Again")
                }
            }
        }
    }
}

@Composable
private fun QuickMatchSetupSheet(
    uiState: ParlorUiState,
    onSelectMode: (PlayMode) -> Unit,
    onSelectDifficulty: (Difficulty) -> Unit,
    onToggleMusic: (Boolean) -> Unit,
    onToggleSfx: (Boolean) -> Unit,
    onClose: () -> Unit
) {
    val settings = uiState.settings
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Practice Setup", style = MaterialTheme.typography.headlineSmall)

        Text("Parlour Audio", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = settings.musicEnabled,
                onClick = { onToggleMusic(!settings.musicEnabled) },
                modifier = Modifier.weight(1f),
                label = { Text("Music") },
                leadingIcon = {
                    Icon(
                        imageVector = if (settings.musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )
            FilterChip(
                selected = settings.sfxEnabled,
                onClick = { onToggleSfx(!settings.sfxEnabled) },
                modifier = Modifier.weight(1f),
                label = { Text("Sound FX") },
                leadingIcon = {
                    Icon(
                        imageVector = if (settings.sfxEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )
        }

        Text("Practice Mode (starts fresh match)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PlayMode.entries.forEach { mode ->
                PlayModeTile(
                    mode = mode,
                    selected = settings.playMode == mode,
                    onClick = { onSelectMode(mode) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (settings.playMode == PlayMode.VS_INSTRUCTOR) {
            Text("${ProfBarnaby.DISPLAY_NAME}'s Playing Strength", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Difficulty.entries.forEach { level ->
                    DifficultyChip(
                        difficulty = level,
                        selected = settings.difficulty == level,
                        onClick = { onSelectDifficulty(level) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Button(
            onClick = onClose,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Text("Back to Board")
        }
        Spacer(Modifier.height(6.dp))
    }
}
