package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ParlorAudioEngine
import com.example.audio.ParlorMusicScene
import com.example.audio.ParlorMusicTrack
import com.example.audio.ParlorSfx
import com.example.data.ParlorSettings
import com.example.data.ParlorSettingsStore
import com.example.engine.*
import com.example.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ParlorTab { LESSONS, PRACTICE, REFERENCE, TABLE }

enum class LessonFeedbackTone { NEUTRAL, SUCCESS, WARNING, HINT }

data class ActiveLessonSession(
    val lesson: ChessLesson,
    val demoStepIndex: Int = 0,
    val exerciseIndex: Int = 0,
    val exerciseBoard: ChessState = lesson.exercises.first().initialState,
    val exerciseSolvedIds: Set<String> = emptySet(),
    val exerciseHintVisible: Boolean = false,
    val selectedQuizOption: Int? = null,
    val quizSolved: Boolean = false,
    val coachMessage: String = lesson.introLine,
    val coachTone: LessonFeedbackTone = LessonFeedbackTone.NEUTRAL
) {
    val currentDemo: BoardDemoStep
        get() = lesson.demoSteps[demoStepIndex.coerceIn(0, lesson.demoSteps.lastIndex)]

    val currentExercise: ChessExercise
        get() = lesson.exercises[exerciseIndex.coerceIn(0, lesson.exercises.lastIndex)]

    val isCurrentExerciseSolved: Boolean
        get() = currentExercise.id in exerciseSolvedIds

    val allExercisesSolved: Boolean
        get() = lesson.exercises.all { it.id in exerciseSolvedIds }

    val isLessonCompletedInSession: Boolean
        get() = allExercisesSolved && quizSolved
}

data class ParlorUiState(
    val settings: ParlorSettings = ParlorSettings(),
    val selectedTab: ParlorTab = ParlorTab.LESSONS,
    val activeLesson: ActiveLessonSession? = null,
    val activePracticeBoard: ChessState? = null,
    val undoStack: List<ChessState> = emptyList(),
    val isInstructorThinking: Boolean = false,
    val isComputingHint: Boolean = false,
    val instructorCommentary: String = "",
    val showReferenceSheet: Boolean = false,
    val showQuickSetupSheet: Boolean = false,
    val practiceTally: SessionTally = SessionTally(),
    val matchRecorded: Boolean = false,
    /** Pass & Play chess: the side to move has offered a draw and the other player must answer. */
    val pendingDrawOffer: Boolean = false
) {
    val completedLessonsCount: Int
        get() = ChessCurriculum.lessons.count { it.id in settings.completedLessonIds }

    val totalLessonsCount: Int
        get() = ChessCurriculum.lessons.size

    val nextRecommendedLesson: ChessLesson
        get() = ChessCurriculum.nextRecommended(settings.completedLessonIds)
}

class ParlorViewModel(
    private val preferencesRepository: ParlorSettingsStore,
    private val soundEngine: ParlorAudioEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow(ParlorUiState())
    val uiState: StateFlow<ParlorUiState> = _uiState.asStateFlow()

    private var aiJob: Job? = null
    private var hintJob: Job? = null

    init {
        viewModelScope.launch {
            preferencesRepository.settingsFlow.collect { settings ->
                _uiState.update { state -> state.copy(settings = settings) }
                soundEngine.updateSettings(
                    sfxEnabled = settings.sfxEnabled,
                    musicEnabled = settings.musicEnabled,
                    track = settings.musicTrack,
                    volume = settings.musicVolume
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.release()
    }

    fun onAppForegroundChanged(inForeground: Boolean) {
        soundEngine.onForegroundChanged(inForeground)
    }

    fun selectTab(tab: ParlorTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    // --- SETTINGS ---

    fun setDarkParlorMode(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDarkParlorMode(enabled) }
    }

    fun setTableFinish(finishId: String) {
        viewModelScope.launch { preferencesRepository.setTableFinish(finishId) }
    }

    fun setDifficulty(difficulty: Difficulty) {
        _uiState.update { it.copy(settings = it.settings.copy(difficulty = difficulty)) }
        viewModelScope.launch { preferencesRepository.setDifficulty(difficulty) }
    }

    fun setPlayMode(mode: PlayMode) {
        _uiState.update { it.copy(settings = it.settings.copy(playMode = mode)) }
        viewModelScope.launch { preferencesRepository.setPlayMode(mode) }
    }

    /** Switches practice mode and restarts immediately instead of waiting for async storage. */
    fun changePlayModeAndRestart(mode: PlayMode) {
        _uiState.update { it.copy(settings = it.settings.copy(playMode = mode)) }
        viewModelScope.launch { preferencesRepository.setPlayMode(mode) }
        restartPracticeMatch()
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setHapticsEnabled(enabled) }
    }

    fun setSfxEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setSfxEnabled(enabled)
            if (enabled) soundEngine.playSfx(ParlorSfx.WOOD_PLACE)
        }
    }

    fun setMusicEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setMusicEnabled(enabled) }
    }

    fun setMusicTrack(track: ParlorMusicTrack) {
        viewModelScope.launch { preferencesRepository.setMusicTrack(track) }
    }

    fun setMusicVolume(volume: Float) {
        viewModelScope.launch { preferencesRepository.setMusicVolume(volume) }
    }

    /** Live volume while dragging: updates the player and UI only, no disk write per frame. */
    fun previewMusicVolume(volume: Float) {
        _uiState.update { it.copy(settings = it.settings.copy(musicVolume = volume)) }
        val s = _uiState.value.settings
        soundEngine.updateSettings(
            sfxEnabled = s.sfxEnabled,
            musicEnabled = s.musicEnabled,
            track = s.musicTrack,
            volume = volume
        )
    }

    /** Saves the volume once the slider is released. */
    fun commitMusicVolume() {
        setMusicVolume(_uiState.value.settings.musicVolume)
    }

    fun setShowCoordinates(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setShowCoordinates(enabled) }
    }

    fun setShowCommentary(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setShowCommentary(enabled) }
    }

    fun resetAllLessonProgress() {
        _uiState.update {
            it.copy(
                settings = it.settings.copy(
                    completedLessonIds = emptySet(),
                    lastLessonId = null
                )
            )
        }
        viewModelScope.launch { preferencesRepository.resetLessonProgress() }
    }

    // --- INTERACTIVE LESSON FLOW ---

    fun openLesson(lessonId: String) {
        val lesson = ChessCurriculum.byId(lessonId) ?: return
        aiJob?.cancel()
        hintJob?.cancel()
        soundEngine.playSfx(ParlorSfx.WOOD_PLACE)
        soundEngine.setMusicScene(ParlorMusicScene.GAMEPLAY, forceNewRandom = false)
        val alreadyCompleted = lesson.id in _uiState.value.settings.completedLessonIds
        val openingCoachLine = if (alreadyCompleted) {
            "Welcome back! Reviewing Lesson ${lesson.number} is a splendid way to sharpen your eye."
        } else {
            lesson.introLine
        }
        _uiState.update {
            it.copy(
                activePracticeBoard = null,
                activeLesson = ActiveLessonSession(
                    lesson = lesson,
                    demoStepIndex = 0,
                    exerciseIndex = 0,
                    exerciseBoard = lesson.exercises.first().initialState,
                    coachMessage = openingCoachLine,
                    coachTone = LessonFeedbackTone.NEUTRAL
                ),
                showReferenceSheet = false,
                showQuickSetupSheet = false
            )
        }
        viewModelScope.launch { preferencesRepository.setLastLessonId(lesson.id) }
    }

    fun openRecommendedLesson() {
        openLesson(_uiState.value.nextRecommendedLesson.id)
    }

    fun openNextLesson() {
        val current = _uiState.value.activeLesson?.lesson ?: return
        val next = ChessCurriculum.nextAfter(current.id)
        if (next != null) {
            openLesson(next.id)
        } else {
            closeLesson()
        }
    }

    fun openPreviousLesson() {
        val current = _uiState.value.activeLesson?.lesson ?: return
        val prev = ChessCurriculum.previousBefore(current.id) ?: return
        openLesson(prev.id)
    }

    fun closeLesson() {
        soundEngine.setMusicScene(ParlorMusicScene.MENU)
        _uiState.update {
            it.copy(
                activeLesson = null,
                showReferenceSheet = false
            )
        }
    }

    fun restartActiveLesson() {
        val session = _uiState.value.activeLesson ?: return
        soundEngine.playSfx(ParlorSfx.UNDO_TAP)
        _uiState.update {
            it.copy(
                activeLesson = ActiveLessonSession(
                    lesson = session.lesson,
                    demoStepIndex = 0,
                    exerciseIndex = 0,
                    exerciseBoard = session.lesson.exercises.first().initialState,
                    coachMessage = "Fresh board! Let us walk through Lesson ${session.lesson.number} from the beginning.",
                    coachTone = LessonFeedbackTone.NEUTRAL
                )
            )
        }
    }

    fun setDemoStep(index: Int) {
        val session = _uiState.value.activeLesson ?: return
        val clamped = index.coerceIn(0, session.lesson.demoSteps.lastIndex)
        _uiState.update {
            it.copy(activeLesson = session.copy(demoStepIndex = clamped))
        }
    }

    fun nextDemoStep() {
        val session = _uiState.value.activeLesson ?: return
        if (session.demoStepIndex < session.lesson.demoSteps.lastIndex) {
            setDemoStep(session.demoStepIndex + 1)
        }
    }

    fun previousDemoStep() {
        val session = _uiState.value.activeLesson ?: return
        if (session.demoStepIndex > 0) {
            setDemoStep(session.demoStepIndex - 1)
        }
    }

    fun selectExercise(index: Int) {
        val session = _uiState.value.activeLesson ?: return
        val clamped = index.coerceIn(0, session.lesson.exercises.lastIndex)
        val ex = session.lesson.exercises[clamped]
        val solved = ex.id in session.exerciseSolvedIds
        _uiState.update {
            it.copy(
                activeLesson = session.copy(
                    exerciseIndex = clamped,
                    exerciseBoard = ex.initialState,
                    exerciseHintVisible = false,
                    coachMessage = if (solved) ex.successFeedback else ex.prompt,
                    coachTone = if (solved) LessonFeedbackTone.SUCCESS else LessonFeedbackTone.NEUTRAL
                )
            )
        }
    }

    fun resetCurrentExercise() {
        val session = _uiState.value.activeLesson ?: return
        val ex = session.currentExercise
        soundEngine.playSfx(ParlorSfx.UNDO_TAP)
        _uiState.update {
            it.copy(
                activeLesson = session.copy(
                    exerciseBoard = ex.initialState,
                    exerciseSolvedIds = session.exerciseSolvedIds - ex.id,
                    exerciseHintVisible = false,
                    selectedQuizOption = null,
                    quizSolved = false,
                    coachMessage = ex.prompt,
                    coachTone = LessonFeedbackTone.NEUTRAL
                )
            )
        }
    }

    fun requestLessonHint() {
        val session = _uiState.value.activeLesson ?: return
        val ex = session.currentExercise
        soundEngine.playSfx(ParlorSfx.HINT_CHIME)
        val boardWithHint = when (val goal = ex.goal) {
            is ExerciseGoal.TapSquare -> session.exerciseBoard.copy(selected = null, hintMove = null)
            is ExerciseGoal.PlayMove -> session.exerciseBoard.copy(
                selected = goal.hintFrom,
                hintMove = ChessMove(goal.hintFrom, goal.hintTo)
            )
        }
        _uiState.update {
            it.copy(
                activeLesson = session.copy(
                    exerciseBoard = boardWithHint,
                    exerciseHintVisible = true,
                    coachMessage = ex.hintText,
                    coachTone = LessonFeedbackTone.HINT
                )
            )
        }
    }

    fun onLessonBoardSquareTap(pos: GridPos) {
        val session = _uiState.value.activeLesson ?: return
        val ex = session.currentExercise

        when (val goal = ex.goal) {
            is ExerciseGoal.TapSquare -> {
                if (pos == goal.target) {
                    val updatedSolved = session.exerciseSolvedIds + ex.id
                    val updatedSession = session.copy(
                        exerciseBoard = session.exerciseBoard.copy(selected = pos, hintMove = null),
                        exerciseSolvedIds = updatedSolved,
                        exerciseHintVisible = false,
                        coachMessage = ex.successFeedback,
                        coachTone = LessonFeedbackTone.SUCCESS
                    )
                    applyUpdatedLessonSession(updatedSession, newlySolvedExercise = true)
                } else {
                    soundEngine.playSfx(ParlorSfx.UNDO_TAP)
                    val tappedAlg = pos.toAlgebraic()
                    val msg = "You tapped $tappedAlg (file ${tappedAlg[0]}, rank ${tappedAlg[1]}). ${ex.legalButWrongFeedback}"
                    _uiState.update {
                        it.copy(
                            activeLesson = session.copy(
                                exerciseBoard = session.exerciseBoard.copy(selected = pos),
                                coachMessage = msg,
                                coachTone = LessonFeedbackTone.WARNING
                            )
                        )
                    }
                }
            }

            is ExerciseGoal.PlayMove -> {
                if (session.isCurrentExerciseSolved) {
                    _uiState.update {
                        it.copy(
                            activeLesson = session.copy(
                                coachMessage = "Exercise already solved! Continue below or tap Reset Exercise to try it again.",
                                coachTone = LessonFeedbackTone.SUCCESS
                            )
                        )
                    }
                    return
                }
                val board = session.exerciseBoard
                if (board.pendingPromotion != null) return

                val selected = board.selected
                if (selected != null) {
                    val legalFromSel = ChessEngine.legalMovesFrom(board, selected)
                    val matching = legalFromSel.filter { it.to == pos }
                    if (matching.isNotEmpty()) {
                        if (matching.any { it.promotion != null }) {
                            _uiState.update {
                                it.copy(
                                    activeLesson = session.copy(
                                        exerciseBoard = board.copy(pendingPromotion = selected to pos),
                                        coachMessage = "Choose the piece your pawn will promote into.",
                                        coachTone = LessonFeedbackTone.NEUTRAL
                                    )
                                )
                            }
                            return
                        }
                        evaluateLessonMove(session, matching.first())
                        return
                    }
                }

                val tappedPiece = board.board[pos.row][pos.col]
                if (tappedPiece != null && tappedPiece.color == board.turn) {
                    val nextSel = if (selected == pos) null else pos
                    val legalForTapped = if (nextSel != null) ChessEngine.legalMovesFrom(board, nextSel) else emptyList()
                    val (msg, tone) = when {
                        nextSel == null -> ex.prompt to LessonFeedbackTone.NEUTRAL
                        legalForTapped.isEmpty() -> {
                            "Your ${tappedPiece.type.displayName} on ${pos.toAlgebraic()} has no legal moves right now. Try selecting another piece." to LessonFeedbackTone.WARNING
                        }
                        else -> {
                            "Selected ${tappedPiece.type.displayName} on ${pos.toAlgebraic()}. Tap one of the highlighted legal target squares." to LessonFeedbackTone.NEUTRAL
                        }
                    }
                    _uiState.update {
                        it.copy(
                            activeLesson = session.copy(
                                exerciseBoard = board.copy(selected = nextSel, hintMove = null),
                                coachMessage = msg,
                                coachTone = tone
                            )
                        )
                    }
                } else if (selected != null) {
                    // Learner tapped a destination square that is NOT legal for the selected piece.
                    soundEngine.playSfx(ParlorSfx.UNDO_TAP)
                    val selPiece = board.board[selected.row][selected.col]
                    val illegalMsg = when {
                        board.inCheckColor == board.turn ->
                            "Your King is in check—moving ${selPiece?.type?.displayName ?: "that piece"} to ${pos.toAlgebraic()} is not legal. Move the King, block, or capture the attacker."
                        selPiece != null ->
                            "A ${selPiece.type.displayName} on ${selected.toAlgebraic()} cannot legally move to ${pos.toAlgebraic()}. Follow the highlighted legal targets."
                        else ->
                            "That move is not legal. Select one of your pieces and choose a highlighted square."
                    }
                    _uiState.update {
                        it.copy(
                            activeLesson = session.copy(
                                exerciseBoard = board.copy(selected = null),
                                coachMessage = illegalMsg,
                                coachTone = LessonFeedbackTone.WARNING
                            )
                        )
                    }
                } else if (tappedPiece != null) {
                    soundEngine.playSfx(ParlorSfx.UNDO_TAP)
                    val side = if (board.turn == ChessColor.WHITE) "White" else "Black"
                    _uiState.update {
                        it.copy(
                            activeLesson = session.copy(
                                coachMessage = "It is $side's turn—tap one of your own pieces to move.",
                                coachTone = LessonFeedbackTone.WARNING
                            )
                        )
                    }
                }
            }
        }
    }

    fun onLessonPromotionSelected(pieceType: ChessPieceType) {
        val session = _uiState.value.activeLesson ?: return
        val board = session.exerciseBoard
        val pending = board.pendingPromotion ?: return
        val move = ChessEngine.legalMovesFrom(board, pending.first)
            .firstOrNull { it.to == pending.second && it.promotion == pieceType } ?: return
        evaluateLessonMove(session, move)
    }

    fun dismissLessonPromotion() {
        val session = _uiState.value.activeLesson ?: return
        _uiState.update {
            it.copy(
                activeLesson = session.copy(
                    exerciseBoard = session.exerciseBoard.copy(pendingPromotion = null)
                )
            )
        }
    }

    private fun evaluateLessonMove(session: ActiveLessonSession, move: ChessMove) {
        val ex = session.currentExercise
        val goal = ex.goal as? ExerciseGoal.PlayMove ?: return
        val step = ChessEngine.applyMove(session.exerciseBoard, move)

        val matchesTarget = if (goal.requireCheckmate) {
            step.state.outcome == MatchOutcome.PLAYER_ONE_WIN
        } else {
            goal.acceptedMoves.any { (from, to, reqPromo) ->
                move.from == from && move.to == to && (reqPromo == null || move.promotion == reqPromo)
            }
        }

        if (matchesTarget) {
            val updatedSolved = session.exerciseSolvedIds + ex.id
            val updatedSession = session.copy(
                exerciseBoard = step.state,
                exerciseSolvedIds = updatedSolved,
                exerciseHintVisible = false,
                coachMessage = ex.successFeedback,
                coachTone = LessonFeedbackTone.SUCCESS
            )
            applyUpdatedLessonSession(updatedSession, newlySolvedExercise = true)
        } else {
            soundEngine.playSfx(ParlorSfx.UNDO_TAP)
            val feedback = when {
                step.state.outcome == MatchOutcome.DRAW && step.state.statusNote.contains("Stalemate") ->
                    "Careful! ${move.from.toAlgebraic()}→${move.to.toAlgebraic()} puts Black in stalemate (a draw) because the Black King has no legal moves without check. Try again!"
                move.promotion != null ->
                    "Promoting to a ${move.promotion.displayName} is legal, though for this drill please choose Queen in the promotion chooser."
                else ->
                    "${move.from.toAlgebraic()}→${move.to.toAlgebraic()} is legal, yet it does not complete this exercise. ${ex.legalButWrongFeedback}"
            }
            _uiState.update {
                it.copy(
                    activeLesson = session.copy(
                        exerciseBoard = ex.initialState,
                        coachMessage = feedback,
                        coachTone = LessonFeedbackTone.WARNING
                    )
                )
            }
        }
    }

    fun answerLessonQuiz(optionIndex: Int) {
        val session = _uiState.value.activeLesson ?: return
        if (!session.allExercisesSolved) return
        val q = session.lesson.knowledgeCheck
        if (optionIndex !in q.options.indices) return

        val correct = optionIndex == q.correctIndex
        if (correct) {
            val updated = session.copy(
                selectedQuizOption = optionIndex,
                quizSolved = true,
                coachMessage = q.correctFeedback,
                coachTone = LessonFeedbackTone.SUCCESS
            )
            applyUpdatedLessonSession(updated, newlySolvedExercise = true)
        } else {
            soundEngine.playSfx(ParlorSfx.UNDO_TAP)
            _uiState.update {
                it.copy(
                    activeLesson = session.copy(
                        selectedQuizOption = optionIndex,
                        quizSolved = false,
                        coachMessage = q.incorrectFeedback,
                        coachTone = LessonFeedbackTone.WARNING
                    )
                )
            }
        }
    }

    private fun applyUpdatedLessonSession(updatedSession: ActiveLessonSession, newlySolvedExercise: Boolean) {
        val completedNow = updatedSession.isLessonCompletedInSession
        val finalSession = if (completedNow) {
            updatedSession.copy(
                coachMessage = updatedSession.lesson.completionLine,
                coachTone = LessonFeedbackTone.SUCCESS
            )
        } else {
            updatedSession
        }

        if (completedNow) {
            soundEngine.playSfx(ParlorSfx.VICTORY_FANFARE)
            val lessonId = finalSession.lesson.id
            _uiState.update { state ->
                state.copy(
                    activeLesson = finalSession,
                    settings = state.settings.copy(
                        completedLessonIds = state.settings.completedLessonIds + lessonId
                    )
                )
            }
            viewModelScope.launch { preferencesRepository.markLessonCompleted(lessonId) }
        } else {
            if (newlySolvedExercise) soundEngine.playSfx(ParlorSfx.CROWN_OR_BONUS)
            _uiState.update { it.copy(activeLesson = finalSession) }
        }
    }

    // --- PRACTICE CHESS TABLE ---

    fun toggleReferenceSheet(show: Boolean) {
        _uiState.update { it.copy(showReferenceSheet = show) }
    }

    fun toggleQuickSetupSheet(show: Boolean) {
        _uiState.update { it.copy(showQuickSetupSheet = show) }
    }

    fun startPracticeMatch() {
        aiJob?.cancel()
        hintJob?.cancel()
        val initial = ChessEngine.initialState()
        val commentary = if (_uiState.value.settings.playMode == PlayMode.VS_INSTRUCTOR) {
            ProfBarnaby.greetings.random()
        } else {
            "Pass the device between White and Black to practice together!"
        }
        soundEngine.playSfx(ParlorSfx.WOOD_PLACE)
        soundEngine.setMusicScene(ParlorMusicScene.GAMEPLAY, forceNewRandom = true)
        _uiState.update {
            it.copy(
                activeLesson = null,
                activePracticeBoard = initial,
                undoStack = emptyList(),
                isInstructorThinking = false,
                isComputingHint = false,
                instructorCommentary = commentary,
                showReferenceSheet = false,
                showQuickSetupSheet = false,
                matchRecorded = false,
                pendingDrawOffer = false
            )
        }
    }

    fun restartPracticeMatch() {
        startPracticeMatch()
    }

    fun exitPracticeMatch() {
        aiJob?.cancel()
        hintJob?.cancel()
        soundEngine.setMusicScene(ParlorMusicScene.MENU)
        _uiState.update {
            it.copy(
                activePracticeBoard = null,
                undoStack = emptyList(),
                isInstructorThinking = false,
                isComputingHint = false,
                showReferenceSheet = false,
                showQuickSetupSheet = false,
                pendingDrawOffer = false
            )
        }
    }

    fun undoPracticeMove() {
        val state = _uiState.value
        if (state.undoStack.isEmpty()) return
        aiJob?.cancel()
        hintJob?.cancel()

        val previous = state.undoStack.last()
        val remaining = state.undoStack.dropLast(1)
        soundEngine.playSfx(ParlorSfx.UNDO_TAP)
        _uiState.update {
            it.copy(
                activePracticeBoard = previous.copy(hintMove = null, selected = null, pendingPromotion = null),
                undoStack = remaining,
                isInstructorThinking = false,
                isComputingHint = false,
                instructorCommentary = if (it.settings.playMode == PlayMode.VS_INSTRUCTOR) {
                    "Taking that one back? Very well—let us explore another line."
                } else {
                    "Move undone."
                }
            )
        }
    }

    fun requestPracticeHint() {
        val state = _uiState.value
        val board = state.activePracticeBoard ?: return
        if (board.outcome != MatchOutcome.ONGOING || state.isInstructorThinking || state.isComputingHint) return

        hintJob?.cancel()
        _uiState.update { it.copy(isComputingHint = true) }

        hintJob = viewModelScope.launch {
            val hintedBoard = withContext(Dispatchers.Default) {
                val move = ChessEngine.chooseBestMove(board, Difficulty.CLUB)
                board.copy(hintMove = move, selected = move?.from ?: board.selected)
            }
            if (_uiState.value.activePracticeBoard !== board) {
                _uiState.update { it.copy(isComputingHint = false) }
                return@launch
            }
            soundEngine.playSfx(ParlorSfx.HINT_CHIME)
            _uiState.update {
                if (it.activePracticeBoard !== board) return@update it.copy(isComputingHint = false)
                it.copy(
                    activePracticeBoard = hintedBoard,
                    isComputingHint = false,
                    instructorCommentary = if (it.settings.playMode == PlayMode.VS_INSTRUCTOR) {
                        ProfBarnaby.hintQuips.random()
                    } else {
                        "Suggested move highlighted in brass gold."
                    }
                )
            }
        }
    }

    fun onPracticeSquareTap(pos: GridPos) {
        val ui = _uiState.value
        val data = ui.activePracticeBoard ?: return
        if (ui.isInstructorThinking || data.outcome != MatchOutcome.ONGOING) return
        if (data.pendingPromotion != null) return
        if (ui.settings.playMode == PlayMode.VS_INSTRUCTOR && data.turn == ChessColor.BLACK) return

        val selected = data.selected
        if (selected != null) {
            val movesFromSelected = ChessEngine.legalMovesFrom(data, selected)
            val matching = movesFromSelected.filter { it.to == pos }
            if (matching.isNotEmpty()) {
                if (matching.any { it.promotion != null }) {
                    _uiState.update {
                        it.copy(activePracticeBoard = data.copy(pendingPromotion = selected to pos))
                    }
                    return
                }
                val res = ChessEngine.applyMove(data, matching.first())
                val sfx = when {
                    res.gaveCheck || res.castled -> ParlorSfx.CROWN_OR_BONUS
                    res.captured -> ParlorSfx.CAPTURE
                    else -> ParlorSfx.WOOD_PLACE
                }
                playMoveOrOutcomeSfx(sfx, res.state.outcome)
                val commentary = buildPlayerCommentary(res.captured || res.gaveCheck || res.castled, res.state.outcome)
                commitPracticeState(res.state, data, commentary)
                maybeScheduleInstructorTurn()
                return
            }
        }

        val tappedPiece = data.board[pos.row][pos.col]
        if (tappedPiece != null && tappedPiece.color == data.turn) {
            val nextSel = if (selected == pos) null else pos
            _uiState.update {
                it.copy(activePracticeBoard = data.copy(selected = nextSel, hintMove = null))
            }
        } else if (selected != null) {
            _uiState.update {
                it.copy(activePracticeBoard = data.copy(selected = null))
            }
        }
    }

    fun onPracticePromotionSelected(pieceType: ChessPieceType) {
        val ui = _uiState.value
        val data = ui.activePracticeBoard ?: return
        val pending = data.pendingPromotion ?: return
        val move = ChessEngine.legalMovesFrom(data, pending.first)
            .firstOrNull { it.to == pending.second && it.promotion == pieceType } ?: return
        val res = ChessEngine.applyMove(data, move)
        playMoveOrOutcomeSfx(ParlorSfx.CROWN_OR_BONUS, res.state.outcome)
        val commentary = buildPlayerCommentary(true, res.state.outcome)
        commitPracticeState(res.state, data, commentary)
        maybeScheduleInstructorTurn()
    }

    fun dismissPracticePromotion() {
        val data = _uiState.value.activePracticeBoard ?: return
        _uiState.update {
            it.copy(activePracticeBoard = data.copy(pendingPromotion = null))
        }
    }

    /** "Offer Draw" in practice chess, available once either side is down to a bare king. */
    fun offerPracticeDraw() {
        val state = _uiState.value
        val data = state.activePracticeBoard ?: return
        if (!ChessEngine.canOfferDraw(data) || state.isInstructorThinking) return

        if (state.settings.playMode == PlayMode.PASS_AND_PLAY) {
            _uiState.update { it.copy(pendingDrawOffer = true) }
            return
        }

        if (ChessEngine.rivalAcceptsDraw(data, ChessColor.BLACK, state.settings.difficulty)) {
            soundEngine.playSfx(ParlorSfx.CROWN_OR_BONUS)
            commitPracticeState(
                ChessEngine.agreeDraw(data),
                undoSnapshot = null,
                commentary = "A fair truce. Well played—let us call it a draw."
            )
        } else {
            _uiState.update {
                it.copy(
                    activePracticeBoard = data.copy(statusNote = "${ProfBarnaby.DISPLAY_NAME} declines the draw—play on!"),
                    instructorCommentary = "A draw? Let us practice converting this endgame first."
                )
            }
        }
    }

    fun answerPracticeDraw(accept: Boolean) {
        val data = _uiState.value.activePracticeBoard
        _uiState.update { it.copy(pendingDrawOffer = false) }
        if (data == null) return
        if (accept) {
            soundEngine.playSfx(ParlorSfx.CROWN_OR_BONUS)
            commitPracticeState(ChessEngine.agreeDraw(data), undoSnapshot = null, commentary = null)
        } else {
            _uiState.update {
                it.copy(activePracticeBoard = data.copy(statusNote = "Draw declined—play on!"))
            }
        }
    }

    private fun commitPracticeState(
        nextBoard: ChessState,
        undoSnapshot: ChessState?,
        commentary: String?
    ) {
        hintJob?.cancel()
        _uiState.update { state ->
            val updatedUndo = if (undoSnapshot != null) {
                (state.undoStack + undoSnapshot.copy(hintMove = null, selected = null, pendingPromotion = null)).takeLast(30)
            } else {
                state.undoStack
            }
            val (tally, recorded) = maybeRecordPracticeOutcome(state, nextBoard)
            state.copy(
                activePracticeBoard = nextBoard,
                undoStack = updatedUndo,
                isComputingHint = false,
                instructorCommentary = commentary ?: state.instructorCommentary,
                practiceTally = tally,
                matchRecorded = recorded
            )
        }
    }

    private fun maybeScheduleInstructorTurn() {
        val state = _uiState.value
        if (state.settings.playMode != PlayMode.VS_INSTRUCTOR) return
        val board = state.activePracticeBoard ?: return
        if (board.outcome != MatchOutcome.ONGOING || board.turn != ChessColor.BLACK) return

        aiJob?.cancel()
        val difficulty = state.settings.difficulty

        _uiState.update {
            it.copy(
                isInstructorThinking = true,
                instructorCommentary = ProfBarnaby.thinkingQuips.random()
            )
        }

        aiJob = viewModelScope.launch {
            delay(460L)
            val current = _uiState.value.activePracticeBoard ?: return@launch
            if (current.outcome != MatchOutcome.ONGOING || current.turn != ChessColor.BLACK) {
                _uiState.update { it.copy(isInstructorThinking = false) }
                return@launch
            }

            val (nextBoard, moveSfx) = withContext(Dispatchers.Default) {
                val move = ChessEngine.chooseBestMove(current, difficulty)
                if (move == null) current to ParlorSfx.WOOD_PLACE
                else {
                    val res = ChessEngine.applyMove(current, move)
                    val sfx = when {
                        res.gaveCheck || res.castled || res.promoted -> ParlorSfx.CROWN_OR_BONUS
                        res.captured -> ParlorSfx.CAPTURE
                        else -> ParlorSfx.WOOD_PLACE
                    }
                    res.state to sfx
                }
            }

            playMoveOrOutcomeSfx(moveSfx, nextBoard.outcome)

            val commentary = when (nextBoard.outcome) {
                MatchOutcome.PLAYER_TWO_WIN -> ProfBarnaby.instructorWinQuips.random()
                MatchOutcome.PLAYER_ONE_WIN -> ProfBarnaby.playerWinQuips.random()
                MatchOutcome.DRAW -> ProfBarnaby.drawQuips.random()
                MatchOutcome.ONGOING -> ProfBarnaby.instructorGoodMoveQuips.random()
            }

            _uiState.update { s ->
                val (tally, recorded) = maybeRecordPracticeOutcome(s, nextBoard)
                s.copy(
                    activePracticeBoard = nextBoard,
                    isInstructorThinking = false,
                    instructorCommentary = commentary,
                    practiceTally = tally,
                    matchRecorded = recorded
                )
            }
        }
    }

    private fun playMoveOrOutcomeSfx(moveSfx: ParlorSfx, outcome: MatchOutcome) {
        when (outcome) {
            MatchOutcome.ONGOING -> soundEngine.playSfx(moveSfx)
            MatchOutcome.PLAYER_ONE_WIN -> soundEngine.playSfx(ParlorSfx.VICTORY_FANFARE)
            MatchOutcome.PLAYER_TWO_WIN -> {
                if (_uiState.value.settings.playMode == PlayMode.PASS_AND_PLAY) {
                    soundEngine.playSfx(ParlorSfx.VICTORY_FANFARE)
                } else {
                    soundEngine.playSfx(ParlorSfx.DEFEAT_CADENCE)
                }
            }
            MatchOutcome.DRAW -> soundEngine.playSfx(ParlorSfx.DRAW_CADENCE)
        }
    }

    private fun buildPlayerCommentary(notable: Boolean, outcome: MatchOutcome): String? {
        val state = _uiState.value
        if (state.settings.playMode != PlayMode.VS_INSTRUCTOR) {
            return when (outcome) {
                MatchOutcome.PLAYER_ONE_WIN -> "White wins by checkmate!"
                MatchOutcome.PLAYER_TWO_WIN -> "Black wins by checkmate!"
                MatchOutcome.DRAW -> "Honors even—the match ends in a draw!"
                MatchOutcome.ONGOING -> null
            }
        }
        return when (outcome) {
            MatchOutcome.PLAYER_ONE_WIN -> ProfBarnaby.playerWinQuips.random()
            MatchOutcome.PLAYER_TWO_WIN -> ProfBarnaby.instructorWinQuips.random()
            MatchOutcome.DRAW -> ProfBarnaby.drawQuips.random()
            MatchOutcome.ONGOING -> if (notable) ProfBarnaby.playerGoodMoveQuips.random() else null
        }
    }

    private fun maybeRecordPracticeOutcome(
        state: ParlorUiState,
        nextBoard: ChessState
    ): Pair<SessionTally, Boolean> {
        if (state.matchRecorded || nextBoard.outcome == MatchOutcome.ONGOING) {
            return state.practiceTally to state.matchRecorded
        }
        if (state.settings.playMode == PlayMode.PASS_AND_PLAY) {
            return state.practiceTally to true
        }
        val prev = state.practiceTally
        val updated = when (nextBoard.outcome) {
            MatchOutcome.PLAYER_ONE_WIN -> prev.copy(wins = prev.wins + 1)
            MatchOutcome.PLAYER_TWO_WIN -> prev.copy(losses = prev.losses + 1)
            MatchOutcome.DRAW -> prev.copy(draws = prev.draws + 1)
            MatchOutcome.ONGOING -> prev
        }
        return updated to true
    }
}
