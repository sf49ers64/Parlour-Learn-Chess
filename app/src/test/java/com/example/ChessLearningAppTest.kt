package com.example

import com.example.audio.ParlorAudioEngine
import com.example.audio.ParlorMusicScene
import com.example.audio.ParlorMusicTrack
import com.example.audio.ParlorSfx
import com.example.data.ParlorSettings
import com.example.data.ParlorSettingsStore
import com.example.engine.*
import com.example.model.*
import com.example.viewmodel.LessonFeedbackTone
import com.example.viewmodel.ParlorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

private class InMemorySettingsStore : ParlorSettingsStore {
    private val _flow = MutableStateFlow(ParlorSettings())
    override val settingsFlow: Flow<ParlorSettings> = _flow.asStateFlow()

    override suspend fun setDarkParlorMode(enabled: Boolean) = _flow.update { it.copy(darkParlorMode = enabled) }
    override suspend fun setTableFinish(finishId: String) = _flow.update { it.copy(tableFinishId = finishId) }
    override suspend fun setDifficulty(difficulty: Difficulty) = _flow.update { it.copy(difficulty = difficulty) }
    override suspend fun setPlayMode(mode: PlayMode) = _flow.update { it.copy(playMode = mode) }
    override suspend fun setHapticsEnabled(enabled: Boolean) = _flow.update { it.copy(hapticsEnabled = enabled) }
    override suspend fun setSfxEnabled(enabled: Boolean) = _flow.update { it.copy(sfxEnabled = enabled) }
    override suspend fun setMusicEnabled(enabled: Boolean) = _flow.update { it.copy(musicEnabled = enabled) }
    override suspend fun setMusicTrack(track: ParlorMusicTrack) = _flow.update { it.copy(musicTrack = track) }
    override suspend fun setMusicVolume(volume: Float) = _flow.update { it.copy(musicVolume = volume) }
    override suspend fun setShowCoordinates(enabled: Boolean) = _flow.update { it.copy(showCoordinates = enabled) }
    override suspend fun setShowCommentary(enabled: Boolean) = _flow.update { it.copy(showCommentary = enabled) }
    override suspend fun markLessonCompleted(lessonId: String) =
        _flow.update { it.copy(completedLessonIds = it.completedLessonIds + lessonId) }
    override suspend fun setLastLessonId(lessonId: String?) = _flow.update { it.copy(lastLessonId = lessonId) }
    override suspend fun resetLessonProgress() =
        _flow.update { it.copy(completedLessonIds = emptySet(), lastLessonId = null) }
}

private class NoOpAudioEngine : ParlorAudioEngine {
    val playedSfx = mutableListOf<ParlorSfx>()
    override fun updateSettings(sfxEnabled: Boolean, musicEnabled: Boolean, track: ParlorMusicTrack, volume: Float) = Unit
    override fun setMusicScene(scene: ParlorMusicScene, forceNewRandom: Boolean) = Unit
    override fun onForegroundChanged(inForeground: Boolean) = Unit
    override fun playSfx(sfx: ParlorSfx) { playedSfx.add(sfx) }
    override fun release() = Unit
}

@OptIn(ExperimentalCoroutinesApi::class)
class ChessLearningAppTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun gridPosAlgebraicRoundTrip() {
        for (r in 0..7) {
            for (c in 0..7) {
                val pos = GridPos(r, c)
                assertEquals(pos, GridPos.fromAlgebraic(pos.toAlgebraic()))
            }
        }
        assertEquals(GridPos(4, 4), GridPos.fromAlgebraic("e4"))
        assertEquals("h1", GridPos(7, 7).toAlgebraic())
        assertEquals("a8", GridPos(0, 0).toAlgebraic())
    }

    @Test
    fun chessScholarsMateAndAiMove() {
        var state = ChessEngine.initialState()
        assertEquals(20, ChessEngine.legalMoves(state).size)

        fun play(fromSq: String, toSq: String) {
            val move = ChessEngine.legalMovesFrom(state, GridPos.fromAlgebraic(fromSq))
                .first { it.to == GridPos.fromAlgebraic(toSq) }
            state = ChessEngine.applyMove(state, move).state
        }

        // 1. e4 e5 2. Qh5 Nc6 3. Bc4 Nf6 4. Qxf7#
        play("e2", "e4")
        play("e7", "e5")
        play("d1", "h5")
        play("b8", "c6")
        play("f1", "c4")
        play("g8", "f6")
        play("h5", "f7")

        assertEquals(MatchOutcome.PLAYER_ONE_WIN, state.outcome)
        assertEquals(ChessColor.BLACK, state.inCheckColor)

        val afterE4 = ChessEngine.applyMove(
            ChessEngine.initialState(),
            ChessEngine.legalMovesFrom(ChessEngine.initialState(), GridPos.fromAlgebraic("e2"))
                .first { it.to == GridPos.fromAlgebraic("e4") }
        ).state
        assertNotNull(ChessEngine.chooseBestMove(afterE4, Difficulty.CLUB))
    }

    @Test
    fun chessThreefoldRepetitionAndFiftyMoveDraw() {
        var state = ChessEngine.initialState()
        fun play(fromSq: String, toSq: String) {
            val move = ChessEngine.legalMovesFrom(state, GridPos.fromAlgebraic(fromSq))
                .first { it.to == GridPos.fromAlgebraic(toSq) }
            state = ChessEngine.applyMove(state, move).state
        }
        repeat(2) {
            play("g1", "f3"); play("g8", "f6")
            play("f3", "g1"); play("f6", "g8")
        }
        assertEquals(MatchOutcome.DRAW, state.outcome)
        assertTrue(state.statusNote.contains("repetition"))

        val fiftyState = ChessEngine.createPosition(
            pieces = mapOf(
                "b1" to ChessPiece(ChessColor.WHITE, ChessPieceType.KING),
                "h1" to ChessPiece(ChessColor.WHITE, ChessPieceType.ROOK),
                "g8" to ChessPiece(ChessColor.BLACK, ChessPieceType.KING),
                "a8" to ChessPiece(ChessColor.BLACK, ChessPieceType.ROOK)
            )
        ).copy(halfmoveClock = 99)
        val quiet = ChessEngine.legalMoves(fiftyState).first { it.capturedType == null }
        assertEquals(MatchOutcome.DRAW, ChessEngine.applyMove(fiftyState, quiet).state.outcome)
    }

    @Test
    fun chessStalemateAndDrawOfferRules() {
        val state = ChessEngine.createPosition(
            pieces = mapOf(
                "f7" to ChessPiece(ChessColor.WHITE, ChessPieceType.KING),
                "g5" to ChessPiece(ChessColor.WHITE, ChessPieceType.QUEEN),
                "h8" to ChessPiece(ChessColor.BLACK, ChessPieceType.KING)
            )
        )
        val staleMove = ChessEngine.legalMovesFrom(state, GridPos.fromAlgebraic("g5"))
            .first { it.to == GridPos.fromAlgebraic("g6") }
        val after = ChessEngine.applyMove(state, staleMove).state
        assertEquals(MatchOutcome.DRAW, after.outcome)
        assertTrue(after.statusNote.contains("Stalemate"))

        assertFalse(ChessEngine.canOfferDraw(ChessEngine.initialState()))
        assertTrue(ChessEngine.canOfferDraw(state))
        assertTrue(ChessEngine.rivalAcceptsDraw(state, ChessColor.BLACK, Difficulty.MASTER))
        assertEquals(MatchOutcome.DRAW, ChessEngine.agreeDraw(state).outcome)
    }

    @Test
    fun everyCurriculumLessonAndExerciseIsValidAndSolvable() {
        val lessons = ChessCurriculum.lessons
        assertEquals(10, lessons.size)
        assertEquals((1..10).toList(), lessons.map { it.number })
        assertEquals(lessons.size, lessons.map { it.id }.toSet().size)
        assertEquals("Prof Barnaby", ProfBarnaby.DISPLAY_NAME)

        for (lesson in lessons) {
            assertTrue("Lesson ${lesson.id} needs sections", lesson.sections.isNotEmpty())
            assertTrue("Lesson ${lesson.id} needs demo steps", lesson.demoSteps.isNotEmpty())
            assertTrue("Lesson ${lesson.id} needs exercises", lesson.exercises.isNotEmpty())
            assertTrue(
                "Lesson ${lesson.id} quiz index valid",
                lesson.knowledgeCheck.correctIndex in lesson.knowledgeCheck.options.indices
            )

            for (exercise in lesson.exercises) {
                when (val goal = exercise.goal) {
                    is ExerciseGoal.TapSquare -> {
                        assertTrue(goal.target.row in 0..7 && goal.target.col in 0..7)
                    }
                    is ExerciseGoal.PlayMove -> {
                        val allLegal = ChessEngine.legalMoves(exercise.initialState)
                        assertTrue(
                            "Exercise ${exercise.id} has no legal moves",
                            allLegal.isNotEmpty()
                        )
                        for ((from, to, promo) in goal.acceptedMoves) {
                            val found = allLegal.firstOrNull { move ->
                                move.from == from && move.to == to && (promo == null || move.promotion == promo)
                            }
                            assertNotNull(
                                "Accepted move ${from.toAlgebraic()}->${to.toAlgebraic()} is not legal in ${exercise.id}",
                                found
                            )
                            val result = ChessEngine.applyMove(exercise.initialState, found!!)
                            if (goal.requireCheckmate) {
                                assertEquals(
                                    "Exercise ${exercise.id} should deliver checkmate",
                                    MatchOutcome.PLAYER_ONE_WIN,
                                    result.state.outcome
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    fun specialRuleAndTacticalExercisesVerifyChessMechanics() {
        // Lesson 6: Castling moves both King and Rook
        val castleEx = ChessCurriculum.byId("castling_king_safety")!!.exercises.first()
        val castleMove = ChessEngine.legalMovesFrom(castleEx.initialState, GridPos.fromAlgebraic("e1"))
            .first { it.to == GridPos.fromAlgebraic("g1") }
        assertTrue(castleMove.isCastleKingSide)
        val afterCastle = ChessEngine.applyMove(castleEx.initialState, castleMove)
        assertTrue(afterCastle.castled)
        assertEquals(ChessPieceType.KING, afterCastle.state.board[7][6]?.type)
        assertEquals(ChessPieceType.ROOK, afterCastle.state.board[7][5]?.type)

        // Lesson 7: En Passant removes d5 pawn & Promotion creates Queen
        val epAndPromo = ChessCurriculum.byId("en_passant_promotion")!!
        val epEx = epAndPromo.exercises[0]
        val epMove = ChessEngine.legalMovesFrom(epEx.initialState, GridPos.fromAlgebraic("e5"))
            .first { it.to == GridPos.fromAlgebraic("d6") }
        assertTrue(epMove.isEnPassant)
        val afterEp = ChessEngine.applyMove(epEx.initialState, epMove)
        assertNull("Black pawn on d5 must be captured en passant", afterEp.state.board[3][3])
        assertEquals(ChessPieceType.PAWN, afterEp.state.board[2][3]?.type)

        val promoEx = epAndPromo.exercises[1]
        val promoMove = ChessEngine.legalMovesFrom(promoEx.initialState, GridPos.fromAlgebraic("a7"))
            .first { it.to == GridPos.fromAlgebraic("a8") && it.promotion == ChessPieceType.QUEEN }
        val afterPromo = ChessEngine.applyMove(promoEx.initialState, promoMove)
        assertTrue(afterPromo.promoted)
        assertEquals(ChessPieceType.QUEEN, afterPromo.state.board[0][0]?.type)

        // Lesson 9: Pin on b5 is defended by White's a4 pawn and restricts Qd7 to the b5-e8 diagonal
        val pinEx = ChessCurriculum.byId("common_tactics")!!.exercises[1]
        val pinMove = ChessEngine.legalMovesFrom(pinEx.initialState, GridPos.fromAlgebraic("f1"))
            .first { it.to == GridPos.fromAlgebraic("b5") }
        val afterPin = ChessEngine.applyMove(pinEx.initialState, pinMove).state
        assertTrue(
            "Pinning Bishop on b5 must be defended so Qxb5 loses the Queen",
            ChessEngine.isSquareAttacked(afterPin.board, GridPos.fromAlgebraic("b5"), ChessColor.WHITE)
        )
        val pinnedQueenTargets = ChessEngine.legalMovesFrom(afterPin, GridPos.fromAlgebraic("d7"))
            .map { it.to.toAlgebraic() }
            .toSet()
        assertEquals(setOf("c6", "b5"), pinnedQueenTargets)

        // Lesson 9: Discovered check puts Black King in check while attacking a8
        val discEx = ChessCurriculum.byId("common_tactics")!!.exercises[2]
        val discMove = ChessEngine.legalMovesFrom(discEx.initialState, GridPos.fromAlgebraic("e6"))
            .first { it.to == GridPos.fromAlgebraic("d5") }
        val afterDisc = ChessEngine.applyMove(discEx.initialState, discMove)
        assertTrue(afterDisc.gaveCheck)
        assertEquals(ChessColor.BLACK, afterDisc.state.inCheckColor)
        assertTrue(
            ChessEngine.isSquareAttacked(afterDisc.state.board, GridPos.fromAlgebraic("a8"), ChessColor.WHITE)
        )
    }

    @Test
    fun viewModelLessonFlowInvalidMovesCompletionAndReset() = runTest(testDispatcher) {
        val store = InMemorySettingsStore()
        val audio = NoOpAudioEngine()
        val vm = ParlorViewModel(store, audio)
        advanceUntilIdle()

        // Empty initial progress recommends Lesson 1
        assertEquals(0, vm.uiState.value.completedLessonsCount)
        assertEquals("board_and_objective", vm.uiState.value.nextRecommendedLesson.id)

        // Open Lesson 1
        vm.openRecommendedLesson()
        advanceUntilIdle()
        assertEquals("board_and_objective", vm.uiState.value.activeLesson?.lesson?.id)

        // Knowledge check cannot be answered before guided exercises are completed
        vm.answerLessonQuiz(0)
        assertNull(vm.uiState.value.activeLesson?.selectedQuizOption)
        assertFalse(vm.uiState.value.activeLesson!!.quizSolved)
        assertEquals(0, vm.uiState.value.completedLessonsCount)

        // Exercise 1 (TapSquare e4): wrong square gives coordinate warning
        vm.onLessonBoardSquareTap(GridPos.fromAlgebraic("d4"))
        assertEquals(LessonFeedbackTone.WARNING, vm.uiState.value.activeLesson?.coachTone)
        assertFalse(vm.uiState.value.activeLesson!!.isCurrentExerciseSolved)

        // Correct square e4 solves Exercise 1, but Exercise 2 is still unfinished so quiz stays locked
        vm.onLessonBoardSquareTap(GridPos.fromAlgebraic("e4"))
        assertTrue(vm.uiState.value.activeLesson!!.isCurrentExerciseSolved)
        assertEquals(LessonFeedbackTone.SUCCESS, vm.uiState.value.activeLesson?.coachTone)
        vm.answerLessonQuiz(0)
        assertNull(vm.uiState.value.activeLesson?.selectedQuizOption)
        assertFalse(vm.uiState.value.activeLesson!!.quizSolved)

        // Switch to Exercise 2 (PlayMove e2->e4)
        vm.selectExercise(1)
        // Select e2, tap illegal square e5 -> warning feedback
        vm.onLessonBoardSquareTap(GridPos.fromAlgebraic("e2"))
        vm.onLessonBoardSquareTap(GridPos.fromAlgebraic("e5"))
        assertEquals(LessonFeedbackTone.WARNING, vm.uiState.value.activeLesson?.coachTone)
        assertFalse(vm.uiState.value.activeLesson!!.isCurrentExerciseSolved)

        // Play legal-but-wrong move a2->a3 -> resets cleanly with warning
        vm.onLessonBoardSquareTap(GridPos.fromAlgebraic("a2"))
        vm.onLessonBoardSquareTap(GridPos.fromAlgebraic("a3"))
        assertEquals(LessonFeedbackTone.WARNING, vm.uiState.value.activeLesson?.coachTone)
        assertFalse(vm.uiState.value.activeLesson!!.isCurrentExerciseSolved)

        // Play target move e2->e4 -> solves Exercise 2
        vm.onLessonBoardSquareTap(GridPos.fromAlgebraic("e2"))
        vm.onLessonBoardSquareTap(GridPos.fromAlgebraic("e4"))
        assertTrue(vm.uiState.value.activeLesson!!.allExercisesSolved)

        // Wrong quiz option -> warning, lesson not yet marked complete
        vm.answerLessonQuiz(2)
        assertEquals(LessonFeedbackTone.WARNING, vm.uiState.value.activeLesson?.coachTone)
        assertEquals(0, vm.uiState.value.completedLessonsCount)

        // Correct quiz option -> completes Lesson 1 and persists progress
        vm.answerLessonQuiz(0)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.activeLesson!!.isLessonCompletedInSession)
        assertEquals(1, vm.uiState.value.completedLessonsCount)
        assertTrue("board_and_objective" in vm.uiState.value.settings.completedLessonIds)
        assertEquals("pawns_and_king", vm.uiState.value.nextRecommendedLesson.id)

        // Revisiting & restarting Lesson 1 keeps completion badge intact
        vm.restartActiveLesson()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.activeLesson!!.isLessonCompletedInSession)
        assertTrue("board_and_objective" in vm.uiState.value.settings.completedLessonIds)

        // Resetting all progress clears completed lessons
        vm.resetAllLessonProgress()
        advanceUntilIdle()
        assertEquals(0, vm.uiState.value.completedLessonsCount)
        assertEquals("board_and_objective", vm.uiState.value.nextRecommendedLesson.id)
    }

    @Test
    fun viewModelStalemateTrapFeedbackInEndgameLesson() = runTest(testDispatcher) {
        val vm = ParlorViewModel(InMemorySettingsStore(), NoOpAudioEngine())
        advanceUntilIdle()

        vm.openLesson("beginner_endgames")
        vm.selectExercise(1) // Mate without stalemate (Kf7, Qg5 vs Kh8)

        // Learner tries Qg5->g6 (stalemate!) -> specific stalemate warning, board resets for retry
        vm.onLessonBoardSquareTap(GridPos.fromAlgebraic("g5"))
        vm.onLessonBoardSquareTap(GridPos.fromAlgebraic("g6"))
        val sessionAfterStalemate = vm.uiState.value.activeLesson!!
        assertEquals(LessonFeedbackTone.WARNING, sessionAfterStalemate.coachTone)
        assertTrue(sessionAfterStalemate.coachMessage.contains("stalemate", ignoreCase = true))
        assertFalse(sessionAfterStalemate.isCurrentExerciseSolved)

        // Non-mating check Qg5->f6+ is rejected
        vm.onLessonBoardSquareTap(GridPos.fromAlgebraic("g5"))
        vm.onLessonBoardSquareTap(GridPos.fromAlgebraic("f6"))
        assertEquals(LessonFeedbackTone.WARNING, vm.uiState.value.activeLesson?.coachTone)
        assertFalse(vm.uiState.value.activeLesson!!.isCurrentExerciseSolved)

        // Learner plays Qg5->g8# -> accepted as checkmate!
        vm.onLessonBoardSquareTap(GridPos.fromAlgebraic("g5"))
        vm.onLessonBoardSquareTap(GridPos.fromAlgebraic("g8"))
        assertTrue(vm.uiState.value.activeLesson!!.isCurrentExerciseSolved)

        // Reset and verify Qg5->g7# is also accepted
        vm.resetCurrentExercise()
        vm.onLessonBoardSquareTap(GridPos.fromAlgebraic("g5"))
        vm.onLessonBoardSquareTap(GridPos.fromAlgebraic("g7"))
        assertTrue(vm.uiState.value.activeLesson!!.isCurrentExerciseSolved)
    }
}
