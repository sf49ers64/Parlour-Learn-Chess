package com.example.model

import com.example.engine.*

enum class LessonStage(val title: String, val subtitle: String) {
    FOUNDATIONS("Stage 1 · Foundations", "Board geometry, coordinates, and the goal of chess"),
    PIECES("Stage 2 · The Pieces", "How every chess piece moves and captures"),
    CORE_RULES("Stage 3 · Core & Special Rules", "Check, checkmate, stalemate, castling, en passant, and promotion"),
    STRATEGY_TACTICS("Stage 4 · Opening & Tactics", "Opening principles, forks, pins, and discovered attacks"),
    ENDGAME("Stage 5 · Endgame Fundamentals", "King-and-pawn technique and clean checkmates")
}

data class LessonSection(
    val heading: String,
    val body: String
)

data class BoardDemoStep(
    val title: String,
    val explanation: String,
    val state: ChessState,
    val focusSquares: Set<GridPos> = emptySet(),
    val targetSquares: Set<GridPos> = emptySet()
)

sealed interface ExerciseGoal {
    /** Learner taps a specific square on the board (for coordinate & board-setup drills). */
    data class TapSquare(val target: GridPos) : ExerciseGoal

    /**
     * Learner plays a legal chess move validated by [ChessEngine].
     * Each entry is `(from, to, requiredPromotion?)`. If `requiredPromotion` is null, any legal move
     * matching `(from, to)` succeeds (for non-promotions) or any promotion piece succeeds.
     */
    data class PlayMove(
        val acceptedMoves: List<Triple<GridPos, GridPos, ChessPieceType?>>,
        val hintFrom: GridPos = acceptedMoves.first().first,
        val hintTo: GridPos = acceptedMoves.first().second,
        val requireCheckmate: Boolean = false
    ) : ExerciseGoal
}

data class ChessExercise(
    val id: String,
    val title: String,
    val prompt: String,
    val initialState: ChessState,
    val goal: ExerciseGoal,
    val hintText: String,
    val successFeedback: String,
    val legalButWrongFeedback: String,
    val forceCoordinates: Boolean = false,
    val highlightSquares: Set<GridPos> = emptySet()
)

data class KnowledgeCheckQuestion(
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val correctFeedback: String,
    val incorrectFeedback: String
)

data class ChessLesson(
    val id: String,
    val number: Int,
    val stage: LessonStage,
    val title: String,
    val shortSummary: String,
    val estimatedMinutes: String,
    val introLine: String,
    val sections: List<LessonSection>,
    val demoSteps: List<BoardDemoStep>,
    val exercises: List<ChessExercise>,
    val knowledgeCheck: KnowledgeCheckQuestion,
    val completionLine: String
)

private fun wp(type: ChessPieceType) = ChessPiece(ChessColor.WHITE, type)
private fun bp(type: ChessPieceType) = ChessPiece(ChessColor.BLACK, type)
private fun sq(algebraic: String) = GridPos.fromAlgebraic(algebraic)
private fun sqSet(vararg squares: String): Set<GridPos> = squares.map { sq(it) }.toSet()

object ChessCurriculum {

    val lessons: List<ChessLesson> by lazy {
        listOf(
            lesson1BoardAndObjective(),
            lesson2PawnsAndKing(),
            lesson3RooksBishopsQueen(),
            lesson4TheKnight(),
            lesson5CheckMateStalemate(),
            lesson6Castling(),
            lesson7EnPassantAndPromotion(),
            lesson8OpeningPrinciples(),
            lesson9CommonTactics(),
            lesson10BeginnerEndgames()
        )
    }

    fun byId(id: String): ChessLesson? = lessons.find { it.id == id }

    fun nextRecommended(completedIds: Set<String>): ChessLesson =
        lessons.firstOrNull { it.id !in completedIds } ?: lessons.first()

    fun nextAfter(lessonId: String): ChessLesson? {
        val idx = lessons.indexOfFirst { it.id == lessonId }
        return if (idx in 0 until lessons.lastIndex) lessons[idx + 1] else null
    }

    fun previousBefore(lessonId: String): ChessLesson? {
        val idx = lessons.indexOfFirst { it.id == lessonId }
        return if (idx > 0) lessons[idx - 1] else null
    }

    private fun lesson1BoardAndObjective(): ChessLesson {
        val starting = ChessEngine.initialState()
        val backRankMate = ChessEngine.createPosition(
            pieces = mapOf(
                "g1" to wp(ChessPieceType.KING),
                "e8" to wp(ChessPieceType.ROOK),
                "f2" to wp(ChessPieceType.PAWN),
                "g2" to wp(ChessPieceType.PAWN),
                "h2" to wp(ChessPieceType.PAWN),
                "g8" to bp(ChessPieceType.KING),
                "f7" to bp(ChessPieceType.PAWN),
                "g7" to bp(ChessPieceType.PAWN),
                "h7" to bp(ChessPieceType.PAWN)
            ),
            turn = ChessColor.BLACK,
            lastMoveSquares = "e1" to "e8",
            statusNote = "Checkmate! Black's King has no escape."
        )

        return ChessLesson(
            id = "board_and_objective",
            number = 1,
            stage = LessonStage.FOUNDATIONS,
            title = "The Board, Coordinates & Objective",
            shortSummary = "Files a–h, ranks 1–8, starting setup, and the goal of checkmate.",
            estimatedMinutes = "3 min",
            introLine = "Welcome to the study table. Before moving a single piece, let us learn the geometry of the 64 squares and the royal objective.",
            sections = listOf(
                LessonSection(
                    "Ranks, Files & White on Right",
                    "A chessboard has 64 alternating light and dark squares. Always place a light square (h1) in White's bottom-right corner. Vertical columns are files (a through h), horizontal rows are ranks (1 through 8), and every square is named file-then-rank—such as e4."
                ),
                LessonSection(
                    "The Starting Position",
                    "White starts on ranks 1 and 2; Black starts on ranks 7 and 8. From the corners inward on the back rank sit Rooks, Knights, and Bishops. Place each Queen on her own color (White Queen on light d1, Black Queen on dark d8), with the Kings beside them on e1 and e8."
                ),
                LessonSection(
                    "The Objective of Chess",
                    "White always moves first, and players alternate turns. Your goal is checkmate: attacking the opponent's King so that it has no legal way to escape."
                )
            ),
            demoSteps = listOf(
                BoardDemoStep(
                    title = "Files, Ranks & the Center",
                    explanation = "The brass border marks file e (vertical) and rank 4 (horizontal), intersecting at the central square e4. Square h1 in the bottom-right corner is always light.",
                    state = starting,
                    focusSquares = sqSet("e1", "e2", "e3", "e4", "e5", "e6", "e7", "e8", "h1"),
                    targetSquares = sqSet("d4", "e4", "d5", "e5")
                ),
                BoardDemoStep(
                    title = "Queen on Her Own Color",
                    explanation = "Notice the center of the back ranks: White's Queen stands on light d1, Black's Queen stands on dark d8, and the two Kings face each other along the e-file.",
                    state = starting,
                    focusSquares = sqSet("d1", "d8"),
                    targetSquares = sqSet("e1", "e8")
                ),
                BoardDemoStep(
                    title = "The Royal Objective: Checkmate",
                    explanation = "Here White's Rook on e8 attacks Black's King on g8. Trapped behind its own pawns with no legal escape, Black is in checkmate and White wins.",
                    state = backRankMate,
                    focusSquares = sqSet("e8"),
                    targetSquares = sqSet("g8")
                )
            ),
            exercises = listOf(
                ChessExercise(
                    id = "ex_1_locate_e4",
                    title = "Locate Square e4",
                    prompt = "Find file e along the bottom and rank 4 along the left, then tap square e4.",
                    initialState = starting,
                    goal = ExerciseGoal.TapSquare(sq("e4")),
                    hintText = "Follow file 'e' up from White's King to the 4th rank from the bottom.",
                    successFeedback = "Splendid! You located e4—one of the four central squares of the board.",
                    legalButWrongFeedback = "Not quite e4. Read the file letter at the bottom and rank number on the left.",
                    forceCoordinates = true
                ),
                ChessExercise(
                    id = "ex_1_open_e4",
                    title = "Make White's Opening Move",
                    prompt = "Tap White's pawn on e2, then tap e4 to advance it two squares into the center.",
                    initialState = starting,
                    goal = ExerciseGoal.PlayMove(
                        acceptedMoves = listOf(Triple(sq("e2"), sq("e4"), null))
                    ),
                    hintText = "Tap the White pawn on e2, then tap the highlighted square e4.",
                    successFeedback = "Well done! 1. e4 claims central space and opens lines for both your Queen and Bishop.",
                    legalButWrongFeedback = "That is a legal opening move, though for this exercise please advance the e2 pawn to e4.",
                    forceCoordinates = true
                )
            ),
            knowledgeCheck = KnowledgeCheckQuestion(
                prompt = "When setting up the chessboard, which square sits in White's bottom-right corner?",
                options = listOf(
                    "h1 — a light square",
                    "a1 — a light square",
                    "h1 — a dark square",
                    "e1 — the King's square"
                ),
                correctIndex = 0,
                correctFeedback = "Precisely right! Remember 'white on right'—h1 is always a light square.",
                incorrectFeedback = "Check the corner on White's right: it is h1, and it must always be a light square."
            ),
            completionLine = "A fine beginning! Now that you know the board and its coordinates, let us study the Pawns and the King."
        )
    }

    private fun lesson2PawnsAndKing(): ChessLesson {
        val pawnAdvance = ChessEngine.createPosition(
            pieces = mapOf(
                "e1" to wp(ChessPieceType.KING),
                "e2" to wp(ChessPieceType.PAWN),
                "e8" to bp(ChessPieceType.KING)
            ),
            statusNote = "A pawn on its starting rank may step 1 or 2 squares forward."
        )
        val pawnCapture = ChessEngine.createPosition(
            pieces = mapOf(
                "e1" to wp(ChessPieceType.KING),
                "e4" to wp(ChessPieceType.PAWN),
                "e8" to bp(ChessPieceType.KING),
                "d5" to bp(ChessPieceType.PAWN)
            ),
            statusNote = "Pawns capture one square diagonally forward."
        )
        val kingDemo = ChessEngine.createPosition(
            pieces = mapOf(
                "d4" to wp(ChessPieceType.KING),
                "h8" to bp(ChessPieceType.KING),
                "e8" to bp(ChessPieceType.ROOK)
            ),
            statusNote = "The King steps 1 square in any direction, but never onto an attacked square."
        )
        val ex1State = ChessEngine.createPosition(
            pieces = mapOf(
                "e1" to wp(ChessPieceType.KING),
                "e4" to wp(ChessPieceType.PAWN),
                "a2" to wp(ChessPieceType.PAWN),
                "e8" to bp(ChessPieceType.KING),
                "d5" to bp(ChessPieceType.PAWN),
                "a7" to bp(ChessPieceType.PAWN)
            ),
            statusNote = "Capture the Black pawn on d5."
        )
        val ex2State = ChessEngine.createPosition(
            pieces = mapOf(
                "e1" to wp(ChessPieceType.KING),
                "f2" to wp(ChessPieceType.PAWN),
                "g2" to wp(ChessPieceType.PAWN),
                "h8" to bp(ChessPieceType.KING),
                "e5" to bp(ChessPieceType.ROOK),
                "g7" to bp(ChessPieceType.PAWN)
            ),
            statusNote = "White's King is in check—step to a safe square."
        )

        return ChessLesson(
            id = "pawns_and_king",
            number = 2,
            stage = LessonStage.PIECES,
            title = "Pawns & the King",
            shortSummary = "Forward steps, diagonal captures, and the King's safe step.",
            estimatedMinutes = "4 min",
            introLine = "Pawns form the structure of the position, while the King is the heart of the game. Let us examine how both move.",
            sections = listOf(
                LessonSection(
                    "Pawn Movement",
                    "Pawns move straight forward one empty square at a time and never move backward. On its very first move from its starting rank (rank 2 for White, rank 7 for Black), a pawn may advance either one or two empty squares."
                ),
                LessonSection(
                    "Pawn Captures",
                    "Unlike every other piece, pawns capture differently from how they move: a pawn captures one square diagonally forward. If a piece sits directly in front of a pawn, the pawn is blocked."
                ),
                LessonSection(
                    "The King",
                    "The King moves exactly one square in any direction—horizontally, vertically, or diagonally—and captures enemy pieces on adjacent squares. However, a King may never step onto a square attacked by an opposing piece."
                )
            ),
            demoSteps = listOf(
                BoardDemoStep(
                    title = "Pawn Opening Step",
                    explanation = "From its home square e2, White's pawn can advance to e3 or leap two squares to e4, provided the path is clear.",
                    state = pawnAdvance,
                    focusSquares = sqSet("e2"),
                    targetSquares = sqSet("e3", "e4")
                ),
                BoardDemoStep(
                    title = "Diagonal Capture",
                    explanation = "White's pawn on e4 attacks d5 and f5 diagonally. It may capture Black's pawn on d5.",
                    state = pawnCapture,
                    focusSquares = sqSet("e4"),
                    targetSquares = sqSet("d5")
                ),
                BoardDemoStep(
                    title = "The King Avoids Danger",
                    explanation = "White's King on d4 can step to c5, d5, c4, c3, or d3—but never to e5, e4, or e3, because Black's Rook on e8 guards the entire e-file.",
                    state = kingDemo,
                    focusSquares = sqSet("d4", "e8"),
                    targetSquares = sqSet("c5", "d5", "c4", "c3", "d3")
                )
            ),
            exercises = listOf(
                ChessExercise(
                    id = "ex_2_pawn_capture",
                    title = "Capture Diagonally with a Pawn",
                    prompt = "Capture Black's pawn on d5 using your White pawn on e4.",
                    initialState = ex1State,
                    goal = ExerciseGoal.PlayMove(
                        acceptedMoves = listOf(Triple(sq("e4"), sq("d5"), null))
                    ),
                    hintText = "Tap your pawn on e4, then tap Black's pawn on d5 to capture diagonally.",
                    successFeedback = "Textbook diagonal capture! Notice how the pawn changed files from e to d.",
                    legalButWrongFeedback = "That move is legal, yet Black's pawn on d5 is ready to be captured by e4×d5."
                ),
                ChessExercise(
                    id = "ex_2_king_safety",
                    title = "Step the King Out of Check",
                    prompt = "Black's Rook on e5 is checking your King on e1. Move your King off the e-file to a safe square.",
                    initialState = ex2State,
                    goal = ExerciseGoal.PlayMove(
                        acceptedMoves = listOf(
                            Triple(sq("e1"), sq("d2"), null),
                            Triple(sq("e1"), sq("d1"), null),
                            Triple(sq("e1"), sq("f1"), null)
                        ),
                        hintFrom = sq("e1"),
                        hintTo = sq("d2")
                    ),
                    hintText = "Tap the White King on e1 and step off the e-file (to d2, d1, or f1).",
                    successFeedback = "Well judged! Your King stepped clear of the e-file and out of check.",
                    legalButWrongFeedback = "Move the White King off the e-file to escape check."
                )
            ),
            knowledgeCheck = KnowledgeCheckQuestion(
                prompt = "How does a pawn capture an opponent's piece?",
                options = listOf(
                    "One square diagonally forward",
                    "One square straight forward",
                    "One square in any direction",
                    "Two squares straight forward"
                ),
                correctIndex = 0,
                correctFeedback = "Correct! Pawns advance straight ahead, but always capture one square diagonally forward.",
                incorrectFeedback = "Not quite—remember that pawns march straight forward, yet capture one square diagonally forward."
            ),
            completionLine = "Most instructive! Next, let us examine the long-range sliding pieces: Rooks, Bishops, and the Queen."
        )
    }

    private fun lesson3RooksBishopsQueen(): ChessLesson {
        val rookDemo = ChessEngine.createPosition(
            pieces = mapOf(
                "g1" to wp(ChessPieceType.KING),
                "d4" to wp(ChessPieceType.ROOK),
                "g8" to bp(ChessPieceType.KING)
            ),
            statusNote = "The Rook controls its entire open rank and file."
        )
        val bishopDemo = ChessEngine.createPosition(
            pieces = mapOf(
                "g1" to wp(ChessPieceType.KING),
                "c4" to wp(ChessPieceType.BISHOP),
                "g8" to bp(ChessPieceType.KING)
            ),
            statusNote = "A light-squared Bishop travels only along light diagonals."
        )
        val queenDemo = ChessEngine.createPosition(
            pieces = mapOf(
                "g1" to wp(ChessPieceType.KING),
                "d4" to wp(ChessPieceType.QUEEN),
                "g8" to bp(ChessPieceType.KING)
            ),
            statusNote = "The Queen radiates along ranks, files, and diagonals."
        )
        val ex1State = ChessEngine.createPosition(
            pieces = mapOf(
                "g1" to wp(ChessPieceType.KING),
                "g2" to wp(ChessPieceType.BISHOP),
                "f2" to wp(ChessPieceType.PAWN),
                "g3" to wp(ChessPieceType.PAWN),
                "g8" to bp(ChessPieceType.KING),
                "a8" to bp(ChessPieceType.ROOK),
                "f7" to bp(ChessPieceType.PAWN),
                "g7" to bp(ChessPieceType.PAWN)
            ),
            statusNote = "Capture Black's Rook along the long diagonal."
        )
        val ex2State = ChessEngine.createPosition(
            pieces = mapOf(
                "g1" to wp(ChessPieceType.KING),
                "d1" to wp(ChessPieceType.ROOK),
                "f2" to wp(ChessPieceType.PAWN),
                "g2" to wp(ChessPieceType.PAWN),
                "g8" to bp(ChessPieceType.KING),
                "d7" to bp(ChessPieceType.BISHOP),
                "f7" to bp(ChessPieceType.PAWN),
                "g7" to bp(ChessPieceType.PAWN)
            ),
            statusNote = "Capture Black's Bishop along the open d-file."
        )

        return ChessLesson(
            id = "rooks_bishops_queen",
            number = 3,
            stage = LessonStage.PIECES,
            title = "Rooks, Bishops & the Queen",
            shortSummary = "Long-range sliding lines along ranks, files, and diagonals.",
            estimatedMinutes = "4 min",
            introLine = "Rooks, Bishops, and the Queen are the long-range sliders. None can leap over pieces, so open lines multiply their strength.",
            sections = listOf(
                LessonSection(
                    "The Rook",
                    "Rooks slide any number of unobstructed squares horizontally along ranks or vertically along files. They stop before friendly pieces and may capture the first enemy piece on their line."
                ),
                LessonSection(
                    "The Bishop",
                    "Bishops slide any number of unobstructed squares diagonally. Because diagonals never change square color, each player begins with one light-squared Bishop and one dark-squared Bishop."
                ),
                LessonSection(
                    "The Queen",
                    "The Queen combines the powers of both Rook and Bishop, sliding in all eight straight and diagonal directions. She is your strongest attacking piece—guard her carefully!"
                )
            ),
            demoSteps = listOf(
                BoardDemoStep(
                    title = "The Rook's Lines",
                    explanation = "From d4, White's Rook sweeps the entire d-file and 4th rank, commanding 14 squares at once.",
                    state = rookDemo,
                    focusSquares = sqSet("d4"),
                    targetSquares = sqSet("d1", "d2", "d3", "d5", "d6", "d7", "d8", "a4", "b4", "c4", "e4", "f4", "g4", "h4")
                ),
                BoardDemoStep(
                    title = "The Bishop's Diagonals",
                    explanation = "White's Bishop on c4 glides across light squares only—never once setting foot on a dark square.",
                    state = bishopDemo,
                    focusSquares = sqSet("c4"),
                    targetSquares = sqSet("a2", "b3", "d5", "e6", "f7", "a6", "b5", "d3", "e2", "f1")
                ),
                BoardDemoStep(
                    title = "The Queen's Command",
                    explanation = "Placed near the center on d4, the Queen radiates along ranks, files, and both diagonals simultaneously.",
                    state = queenDemo,
                    focusSquares = sqSet("d4"),
                    targetSquares = sqSet("d8", "d1", "a4", "h4", "a7", "g1", "a1", "h8")
                )
            ),
            exercises = listOf(
                ChessExercise(
                    id = "ex_3_bishop_diagonal",
                    title = "Long-Diagonal Bishop Capture",
                    prompt = "Slide your Bishop from g2 all the way across the diagonal to capture Black's Rook on a8.",
                    initialState = ex1State,
                    goal = ExerciseGoal.PlayMove(
                        acceptedMoves = listOf(Triple(sq("g2"), sq("a8"), null))
                    ),
                    hintText = "Tap the White Bishop on g2, then tap Black's Rook on a8.",
                    successFeedback = "Clean strike across the entire board! A fianchettoed Bishop on g2 watches the whole a8–h1 diagonal.",
                    legalButWrongFeedback = "Look along the diagonal from g2—Black's Rook on a8 is undefended!"
                ),
                ChessExercise(
                    id = "ex_3_rook_file",
                    title = "Open-File Rook Capture",
                    prompt = "Send your Rook straight up the open d-file to capture Black's Bishop on d7.",
                    initialState = ex2State,
                    goal = ExerciseGoal.PlayMove(
                        acceptedMoves = listOf(Triple(sq("d1"), sq("d7"), null))
                    ),
                    hintText = "Tap the White Rook on d1, then tap Black's Bishop on d7.",
                    successFeedback = "Splendid! Open files are highways for your Rooks.",
                    legalButWrongFeedback = "That move is legal, though your Rook on d1 can win Black's Bishop on d7 straight up the file."
                )
            ),
            knowledgeCheck = KnowledgeCheckQuestion(
                prompt = "Which sliding piece stays on the same square color for the entire game?",
                options = listOf(
                    "The Bishop",
                    "The Rook",
                    "The Queen",
                    "The King"
                ),
                correctIndex = 0,
                correctFeedback = "Correct! A Bishop moves only on diagonals, so it remains on its starting color all game.",
                incorrectFeedback = "Think of diagonals: moving diagonally never changes square color, which is why each Bishop is bound to one color."
            ),
            completionLine = "Well studied! Now let us meet the one piece that defies every barrier on the board—the Knight."
        )
    }

    private fun lesson4TheKnight(): ChessLesson {
        val centerKnight = ChessEngine.createPosition(
            pieces = mapOf(
                "g1" to wp(ChessPieceType.KING),
                "d4" to wp(ChessPieceType.KNIGHT),
                "g8" to bp(ChessPieceType.KING)
            ),
            statusNote = "A centralized Knight reaches up to 8 squares in an L-shape."
        )
        val jumpingKnight = ChessEngine.createPosition(
            pieces = mapOf(
                "g1" to wp(ChessPieceType.KING),
                "b1" to wp(ChessPieceType.KNIGHT),
                "a2" to wp(ChessPieceType.PAWN),
                "b2" to wp(ChessPieceType.PAWN),
                "c2" to wp(ChessPieceType.PAWN),
                "g8" to bp(ChessPieceType.KING)
            ),
            statusNote = "Even behind a wall of pawns, the Knight leaps cleanly over them."
        )
        val exState = ChessEngine.createPosition(
            pieces = mapOf(
                "g1" to wp(ChessPieceType.KING),
                "f3" to wp(ChessPieceType.KNIGHT),
                "e2" to wp(ChessPieceType.PAWN),
                "f2" to wp(ChessPieceType.PAWN),
                "g2" to wp(ChessPieceType.PAWN),
                "e3" to wp(ChessPieceType.PAWN),
                "g3" to wp(ChessPieceType.PAWN),
                "g8" to bp(ChessPieceType.KING),
                "e5" to bp(ChessPieceType.QUEEN),
                "f7" to bp(ChessPieceType.PAWN),
                "g7" to bp(ChessPieceType.PAWN)
            ),
            statusNote = "Leap over your pawns to capture Black's Queen on e5."
        )

        return ChessLesson(
            id = "the_knight",
            number = 4,
            stage = LessonStage.PIECES,
            title = "The Knight",
            shortSummary = "The L-shaped jump and leaping over crowded squares.",
            estimatedMinutes = "3 min",
            introLine = "Where sliders are blocked by pawns, the Knight thrives. Let us study its unmistakable L-shaped geometry.",
            sections = listOf(
                LessonSection(
                    "The L-Shape Pattern",
                    "A Knight moves two squares in one orthogonal direction (rank or file) and then one square perpendicular—forming the letter 'L'. Notice a helpful check: every Knight jump lands on the opposite square color from where it started."
                ),
                LessonSection(
                    "The Only Leaper",
                    "The Knight is the sole chess piece allowed to jump over both friendly and enemy pieces. It only cares about its landing square: empty to land, enemy piece to capture, or friendly piece to stay clear."
                )
            ),
            demoSteps = listOf(
                BoardDemoStep(
                    title = "Eight Targets from the Center",
                    explanation = "From dark square d4, the Knight leaps to eight light squares in a ring. Near the board's edge a Knight controls far fewer squares—remember 'a Knight on the rim is dim'.",
                    state = centerKnight,
                    focusSquares = sqSet("d4"),
                    targetSquares = sqSet("c6", "e6", "f5", "f3", "e2", "c2", "b3", "b5")
                ),
                BoardDemoStep(
                    title = "Leaping Over Pawns",
                    explanation = "Even on move 1 with pawns standing on a2, b2, and c2, the Knight on b1 can hop straight over them to a3 or c3.",
                    state = jumpingKnight,
                    focusSquares = sqSet("b1"),
                    targetSquares = sqSet("a3", "c3")
                )
            ),
            exercises = listOf(
                ChessExercise(
                    id = "ex_4_knight_leap",
                    title = "Leap to Capture the Queen",
                    prompt = "Your Knight on f3 is surrounded by pawns, yet it can leap right over them. Capture Black's Queen on e5!",
                    initialState = exState,
                    goal = ExerciseGoal.PlayMove(
                        acceptedMoves = listOf(Triple(sq("f3"), sq("e5"), null))
                    ),
                    hintText = "Tap your Knight on f3, then tap Black's Queen on e5 (two ranks up, one file left).",
                    successFeedback = "Bravo! Two squares forward and one square left—right over the pawns to win the Queen!",
                    legalButWrongFeedback = "That move is legal, though your Knight on f3 can leap straight onto Black's Queen at e5."
                )
            ),
            knowledgeCheck = KnowledgeCheckQuestion(
                prompt = "What makes the Knight unique among all chess pieces?",
                options = listOf(
                    "It is the only piece that can jump over other pieces",
                    "It moves only along diagonals",
                    "It can move two squares in any direction",
                    "It stays on the same square color all game"
                ),
                correctIndex = 0,
                correctFeedback = "Exact! No other piece can leap over intervening pieces during normal movement.",
                incorrectFeedback = "Remember: while sliders are stopped by pieces in their path, only the Knight can jump right over them."
            ),
            completionLine = "You now command all six chess pieces! Next, let us master Check, Checkmate, and Stalemate."
        )
    }

    private fun lesson5CheckMateStalemate(): ChessLesson {
        val threeEscapes = ChessEngine.createPosition(
            pieces = mapOf(
                "g1" to wp(ChessPieceType.KING),
                "d2" to wp(ChessPieceType.BISHOP),
                "a5" to wp(ChessPieceType.ROOK),
                "g2" to wp(ChessPieceType.PAWN),
                "h2" to wp(ChessPieceType.PAWN),
                "g8" to bp(ChessPieceType.KING),
                "a7" to bp(ChessPieceType.QUEEN),
                "f7" to bp(ChessPieceType.PAWN),
                "g7" to bp(ChessPieceType.PAWN)
            ),
            statusNote = "White is in check from Qa7: Move (Kh1/Kf1), Block (Be3), or Capture (Rxa7)."
        )
        val checkmateDemo = ChessEngine.createPosition(
            pieces = mapOf(
                "g1" to wp(ChessPieceType.KING),
                "a8" to wp(ChessPieceType.ROOK),
                "f2" to wp(ChessPieceType.PAWN),
                "g2" to wp(ChessPieceType.PAWN),
                "h2" to wp(ChessPieceType.PAWN),
                "g8" to bp(ChessPieceType.KING),
                "f7" to bp(ChessPieceType.PAWN),
                "g7" to bp(ChessPieceType.PAWN),
                "h7" to bp(ChessPieceType.PAWN)
            ),
            turn = ChessColor.BLACK,
            lastMoveSquares = "a1" to "a8",
            statusNote = "Back-rank checkmate! Black's King is attacked with no escape."
        )
        val stalemateDemo = ChessEngine.createPosition(
            pieces = mapOf(
                "f7" to wp(ChessPieceType.KING),
                "g6" to wp(ChessPieceType.QUEEN),
                "h8" to bp(ChessPieceType.KING)
            ),
            turn = ChessColor.BLACK,
            lastMoveSquares = "g5" to "g6",
            statusNote = "Stalemate! Black is NOT in check, yet has zero legal moves."
        )
        val ex1Mate = ChessEngine.createPosition(
            pieces = mapOf(
                "g1" to wp(ChessPieceType.KING),
                "a1" to wp(ChessPieceType.ROOK),
                "f2" to wp(ChessPieceType.PAWN),
                "g2" to wp(ChessPieceType.PAWN),
                "h2" to wp(ChessPieceType.PAWN),
                "g8" to bp(ChessPieceType.KING),
                "f7" to bp(ChessPieceType.PAWN),
                "g7" to bp(ChessPieceType.PAWN),
                "h7" to bp(ChessPieceType.PAWN)
            ),
            statusNote = "Deliver checkmate in one move."
        )

        return ChessLesson(
            id = "check_mate_stalemate",
            number = 5,
            stage = LessonStage.CORE_RULES,
            title = "Check, Checkmate & Stalemate",
            shortSummary = "The three escapes from check, winning by checkmate, and avoiding stalemate draws.",
            estimatedMinutes = "4 min",
            introLine = "Understanding the difference between check, checkmate, and stalemate is essential to finishing every game cleanly.",
            sections = listOf(
                LessonSection(
                    "Check & the Three Escapes",
                    "When a King is under direct attack, it is in check. You must get out of check immediately using one of three methods: Move the King to a safe square, Block the attack with another piece, or Capture the attacking piece."
                ),
                LessonSection(
                    "Checkmate",
                    "If the King is in check and none of the three escapes are legally possible, it is checkmate—the game ends immediately and the checking side wins."
                ),
                LessonSection(
                    "Stalemate",
                    "If the player whose turn it is has NO legal moves anywhere on the board, yet their King is NOT in check, the game ends in stalemate—a draw! Be vigilant when ahead in material."
                )
            ),
            demoSteps = listOf(
                BoardDemoStep(
                    title = "Three Ways Out of Check",
                    explanation = "Black's Queen on a7 checks White's King on g1. White can Move (Kh1 or Kf1), Block (Be3), or Capture (Rxa7)—capturing the attacker is strongest here!",
                    state = threeEscapes,
                    focusSquares = sqSet("a7", "g1"),
                    targetSquares = sqSet("h1", "f1", "e3", "a5")
                ),
                BoardDemoStep(
                    title = "Back-Rank Checkmate",
                    explanation = "White's Rook on a8 checks the Black King on g8. Because f7, g7, and h7 pawns seal the escape squares and nothing can block or capture, it is checkmate.",
                    state = checkmateDemo,
                    focusSquares = sqSet("a8"),
                    targetSquares = sqSet("g8")
                ),
                BoardDemoStep(
                    title = "Stalemate Is a Draw",
                    explanation = "Black to move: the Black King on h8 is NOT in check, but g8, g7, and h7 are all controlled by White's Queen and King. With no legal moves, the game is drawn.",
                    state = stalemateDemo,
                    focusSquares = sqSet("h8"),
                    targetSquares = sqSet("g8", "g7", "h7")
                )
            ),
            exercises = listOf(
                ChessExercise(
                    id = "ex_5_back_rank_mate",
                    title = "Deliver Back-Rank Checkmate",
                    prompt = "Black's King on g8 is hemmed in by its own pawns. Deliver checkmate in one move with your Rook!",
                    initialState = ex1Mate,
                    goal = ExerciseGoal.PlayMove(
                        acceptedMoves = listOf(Triple(sq("a1"), sq("a8"), null)),
                        requireCheckmate = true
                    ),
                    hintText = "Slide your Rook from a1 all the way up the a-file to a8.",
                    successFeedback = "Checkmate! Ra8# attacks the Black King with no escape, block, or capture possible.",
                    legalButWrongFeedback = "That move leaves Black alive. Look at the open 8th rank—your Rook can deliver checkmate in one move!"
                ),
                ChessExercise(
                    id = "ex_5_capture_checker",
                    title = "Escape Check by Capturing",
                    prompt = "Your King on g1 is in check from Black's Queen on a7. Find the strongest way out of check: capture the checking Queen!",
                    initialState = threeEscapes,
                    goal = ExerciseGoal.PlayMove(
                        acceptedMoves = listOf(Triple(sq("a5"), sq("a7"), null))
                    ),
                    hintText = "Your Rook on a5 shares the a-file with Black's Queen—play Rxa7!",
                    successFeedback = "Sharp defense! Capturing the checking piece ends the threat and wins Black's Queen.",
                    legalButWrongFeedback = "That escapes check legally, though you can win the checking Queen outright with your Rook on a5!"
                )
            ),
            knowledgeCheck = KnowledgeCheckQuestion(
                prompt = "It is Black's turn. Black's King is NOT in check, yet Black has no legal moves anywhere. What happens?",
                options = listOf(
                    "Stalemate — the game ends in a draw",
                    "Checkmate — White wins immediately",
                    "Black passes the turn to White",
                    "Black must step into check"
                ),
                correctIndex = 0,
                correctFeedback = "Spot on! No legal moves while not in check is stalemate—an immediate draw.",
                incorrectFeedback = "Be careful not to confuse stalemate with checkmate: without check, having no legal moves is a drawn stalemate."
            ),
            completionLine = "Excellent mastery of check and mate. Next, let us explore Castling and King safety."
        )
    }

    private fun lesson6Castling(): ChessLesson {
        val castleReady = ChessEngine.createPosition(
            pieces = mapOf(
                "e1" to wp(ChessPieceType.KING),
                "h1" to wp(ChessPieceType.ROOK),
                "f2" to wp(ChessPieceType.PAWN),
                "g2" to wp(ChessPieceType.PAWN),
                "h2" to wp(ChessPieceType.PAWN),
                "e8" to bp(ChessPieceType.KING),
                "a8" to bp(ChessPieceType.ROOK),
                "h8" to bp(ChessPieceType.ROOK)
            ),
            castling = CastlingRights(whiteKingSide = true, whiteQueenSide = false, blackKingSide = true, blackQueenSide = true),
            statusNote = "King moves e1→g1 and Rook hops h1→f1 in one turn."
        )
        val castleBlocked = ChessEngine.createPosition(
            pieces = mapOf(
                "e1" to wp(ChessPieceType.KING),
                "h1" to wp(ChessPieceType.ROOK),
                "f2" to wp(ChessPieceType.PAWN),
                "g2" to wp(ChessPieceType.PAWN),
                "h2" to wp(ChessPieceType.PAWN),
                "e8" to bp(ChessPieceType.KING),
                "a6" to bp(ChessPieceType.BISHOP)
            ),
            castling = CastlingRights(whiteKingSide = true, whiteQueenSide = false, blackKingSide = false, blackQueenSide = false),
            statusNote = "Black's Bishop on a6 guards f1—White cannot castle through check."
        )
        val exState = ChessEngine.createPosition(
            pieces = mapOf(
                "e1" to wp(ChessPieceType.KING),
                "h1" to wp(ChessPieceType.ROOK),
                "c4" to wp(ChessPieceType.BISHOP),
                "f3" to wp(ChessPieceType.KNIGHT),
                "e4" to wp(ChessPieceType.PAWN),
                "f2" to wp(ChessPieceType.PAWN),
                "g2" to wp(ChessPieceType.PAWN),
                "h2" to wp(ChessPieceType.PAWN),
                "e8" to bp(ChessPieceType.KING),
                "a8" to bp(ChessPieceType.ROOK),
                "h8" to bp(ChessPieceType.ROOK),
                "c6" to bp(ChessPieceType.KNIGHT),
                "c5" to bp(ChessPieceType.BISHOP),
                "e5" to bp(ChessPieceType.PAWN),
                "f7" to bp(ChessPieceType.PAWN),
                "g7" to bp(ChessPieceType.PAWN),
                "h7" to bp(ChessPieceType.PAWN)
            ),
            castling = CastlingRights(whiteKingSide = true, whiteQueenSide = false, blackKingSide = true, blackQueenSide = true),
            statusNote = "Castle Kingside (e1→g1) to tuck your King safely away."
        )

        return ChessLesson(
            id = "castling_king_safety",
            number = 6,
            stage = LessonStage.CORE_RULES,
            title = "Castling & King Safety",
            shortSummary = "Safeguarding the King and activating a Rook in one special move.",
            estimatedMinutes = "3 min",
            introLine = "Castling is the only move in chess that shifts two pieces at once—sheltering your King while bringing a Rook toward the center.",
            sections = listOf(
                LessonSection(
                    "How Castling Works",
                    "Move your King two squares toward an unmoved Rook (e1→g1 Kingside, written O-O; or e1→c1 Queenside, written O-O-O), and that Rook automatically hops over to stand right beside the King (f1 or d1)."
                ),
                LessonSection(
                    "The Four Rules of Castling",
                    "Castling is legal only if: (1) Neither the King nor that Rook has moved earlier; (2) All squares between them are empty; (3) Your King is not currently in check; (4) Your King does not pass through or land on an attacked square."
                )
            ),
            demoSteps = listOf(
                BoardDemoStep(
                    title = "Kingside Castling (O-O)",
                    explanation = "With f1 and g1 clear and safe, White's King shifts two squares to g1 while the h1 Rook leaps to f1.",
                    state = castleReady,
                    focusSquares = sqSet("e1", "h1"),
                    targetSquares = sqSet("g1", "f1")
                ),
                BoardDemoStep(
                    title = "Cannot Castle Through Check",
                    explanation = "Here Black's Bishop on a6 attacks f1 along the a6–f1 diagonal. Because White's King would cross an attacked square, castling is temporarily illegal.",
                    state = castleBlocked,
                    focusSquares = sqSet("a6", "f1"),
                    targetSquares = sqSet("e1")
                )
            ),
            exercises = listOf(
                ChessExercise(
                    id = "ex_6_castle_kingside",
                    title = "Castle Kingside",
                    prompt = "Your Knight and Bishop are developed and the path is clear. Tap your King on e1, then tap g1 to castle Kingside!",
                    initialState = exState,
                    goal = ExerciseGoal.PlayMove(
                        acceptedMoves = listOf(Triple(sq("e1"), sq("g1"), null))
                    ),
                    hintText = "Tap White's King on e1, then tap the highlighted square g1 to execute O-O.",
                    successFeedback = "Castled safely! Your King sits behind three protective pawns and your Rook enters the center on f1.",
                    legalButWrongFeedback = "That move is legal, though we want to practice castling: select the King on e1 and move two squares to g1."
                )
            ),
            knowledgeCheck = KnowledgeCheckQuestion(
                prompt = "Which condition prevents you from castling?",
                options = listOf(
                    "Your King is in check or would cross an attacked square",
                    "Your opponent's Queen is still on the board",
                    "You have already moved a pawn in the center",
                    "Your opponent has already castled"
                ),
                correctIndex = 0,
                correctFeedback = "Correct! You may never castle out of check, through check, or into check.",
                incorrectFeedback = "Check the four castling rules: you cannot castle if your King is in check, or if the transit or landing square is attacked."
            ),
            completionLine = "Safe King, active Rook! Next, let us learn chess's two special pawn rules: En Passant and Promotion."
        )
    }

    private fun lesson7EnPassantAndPromotion(): ChessLesson {
        val epState = ChessEngine.createPosition(
            pieces = mapOf(
                "e1" to wp(ChessPieceType.KING),
                "e5" to wp(ChessPieceType.PAWN),
                "f2" to wp(ChessPieceType.PAWN),
                "g2" to wp(ChessPieceType.PAWN),
                "e8" to bp(ChessPieceType.KING),
                "d5" to bp(ChessPieceType.PAWN),
                "f7" to bp(ChessPieceType.PAWN),
                "g7" to bp(ChessPieceType.PAWN)
            ),
            enPassantSquare = "d6",
            lastMoveSquares = "d7" to "d5",
            statusNote = "Black just played d7–d5. White may capture en passant on d6!"
        )
        val promoState = ChessEngine.createPosition(
            pieces = mapOf(
                "e1" to wp(ChessPieceType.KING),
                "a7" to wp(ChessPieceType.PAWN),
                "f2" to wp(ChessPieceType.PAWN),
                "g2" to wp(ChessPieceType.PAWN),
                "h7" to bp(ChessPieceType.KING),
                "f7" to bp(ChessPieceType.PAWN),
                "g7" to bp(ChessPieceType.PAWN)
            ),
            statusNote = "Advance your pawn from a7 to a8 to promote!"
        )

        return ChessLesson(
            id = "en_passant_promotion",
            number = 7,
            stage = LessonStage.CORE_RULES,
            title = "En Passant & Pawn Promotion",
            shortSummary = "Capturing 'in passing' and transforming a pawn on the eighth rank.",
            estimatedMinutes = "4 min",
            introLine = "Pawns hold two remarkable special rules that often decide close games: en passant and promotion.",
            sections = listOf(
                LessonSection(
                    "En Passant ('In Passing')",
                    "If an enemy pawn advances two squares from its starting rank and lands directly beside your pawn on the 5th rank (4th for Black), you may capture it diagonally onto the square it skipped over—as if it had only moved one square. You must exercise this right immediately on the very next turn, or you lose it."
                ),
                LessonSection(
                    "Pawn Promotion",
                    "When a pawn reaches the far back rank (rank 8 for White, rank 1 for Black), it immediately promotes into your choice of a Queen, Rook, Bishop, or Knight of your color—even if you still have your original Queen!"
                )
            ),
            demoSteps = listOf(
                BoardDemoStep(
                    title = "En Passant Opportunity",
                    explanation = "Black just pushed the d-pawn two squares (d7→d5), passing beside White's pawn on e5. White can capture onto d6, removing the Black pawn from d5.",
                    state = epState,
                    focusSquares = sqSet("e5", "d5"),
                    targetSquares = sqSet("d6")
                ),
                BoardDemoStep(
                    title = "Reaching the Promotion Rank",
                    explanation = "White's pawn on a7 is one step from a8. Stepping onto a8 opens the promotion chooser so it can become a mighty Queen.",
                    state = promoState,
                    focusSquares = sqSet("a7"),
                    targetSquares = sqSet("a8")
                )
            ),
            exercises = listOf(
                ChessExercise(
                    id = "ex_7_en_passant",
                    title = "Capture En Passant",
                    prompt = "Black just played d7–d5. Capture that pawn en passant by moving your e5 pawn diagonally onto d6!",
                    initialState = epState,
                    goal = ExerciseGoal.PlayMove(
                        acceptedMoves = listOf(Triple(sq("e5"), sq("d6"), null))
                    ),
                    hintText = "Tap your pawn on e5, then tap the empty square d6 to capture Black's d5 pawn in passing.",
                    successFeedback = "Magnificent! Your pawn landed on d6 and lifted Black's pawn off d5—classic en passant.",
                    legalButWrongFeedback = "Remember: en passant is available only on this very turn. Tap e5, then tap d6!"
                ),
                ChessExercise(
                    id = "ex_7_promotion",
                    title = "Promote a Pawn to a Queen",
                    prompt = "Advance your pawn from a7 to a8 and choose the Queen in the promotion chooser!",
                    initialState = promoState,
                    goal = ExerciseGoal.PlayMove(
                        acceptedMoves = listOf(Triple(sq("a7"), sq("a8"), ChessPieceType.QUEEN))
                    ),
                    hintText = "Tap your pawn on a7, tap a8, and select Queen from the dialog.",
                    successFeedback = "Crowned in glory! A new Queen transforms a humble pawn into a decisive force.",
                    legalButWrongFeedback = "Push your a7 pawn to a8 and pick Queen to maximize your advantage."
                )
            ),
            knowledgeCheck = KnowledgeCheckQuestion(
                prompt = "When are you legally permitted to make an en passant capture?",
                options = listOf(
                    "Only on the very next turn after the enemy pawn moves two squares",
                    "On any future turn while the pawns stay adjacent",
                    "Only after both sides have castled",
                    "Whenever an enemy pawn moves one square forward"
                ),
                correctIndex = 0,
                correctFeedback = "Precisely! If you play another move first, the en passant opportunity expires.",
                incorrectFeedback = "En passant must be played immediately on the turn right after the opponent's two-square pawn advance."
            ),
            completionLine = "You now know every rule of chess! Let us turn from rules to strategy with Basic Opening Principles."
        )
    }

    private fun lesson8OpeningPrinciples(): ChessLesson {
        fun applySeq(moves: List<Pair<String, String>>): ChessState {
            var s = ChessEngine.initialState()
            for ((f, t) in moves) {
                val m = ChessEngine.legalMovesFrom(s, sq(f)).first { it.to == sq(t) }
                s = ChessEngine.applyMove(s, m).state
            }
            return s
        }

        val afterE4E5 = applySeq(listOf("e2" to "e4", "e7" to "e5"))
        val afterNf3Nc6 = applySeq(listOf("e2" to "e4", "e7" to "e5", "g1" to "f3", "b8" to "c6"))
        val afterBc4Bc5 = applySeq(
            listOf("e2" to "e4", "e7" to "e5", "g1" to "f3", "b8" to "c6", "f1" to "c4", "f8" to "c5")
        )
        val afterCastle = applySeq(
            listOf("e2" to "e4", "e7" to "e5", "g1" to "f3", "b8" to "c6", "f1" to "c4", "f8" to "c5", "e1" to "g1")
        )

        return ChessLesson(
            id = "opening_principles",
            number = 8,
            stage = LessonStage.STRATEGY_TACTICS,
            title = "Basic Opening Principles",
            shortSummary = "Control the center, develop minor pieces rapidly, and castle early.",
            estimatedMinutes = "4 min",
            introLine = "You do not need to memorize long openings to play well. Follow four timeless classical principles and your pieces will harmonize naturally.",
            sections = listOf(
                LessonSection(
                    "1. Control the Center",
                    "The four central squares (d4, e4, d5, e5) are the crossroads of the board. Claiming them with center pawns (like e4 or d4) gives your pieces room to maneuver."
                ),
                LessonSection(
                    "2. Develop Knights & Bishops",
                    "Bring your Knights and Bishops off the back rank toward the center. Aim to move each piece once before moving any piece twice."
                ),
                LessonSection(
                    "3. Castle Early & Keep the Queen Patient",
                    "Tuck your King safely away by castling, which also activates a Rook. Avoid sending your Queen out too early, where enemy minor pieces can chase her while gaining development."
                )
            ),
            demoSteps = listOf(
                BoardDemoStep(
                    title = "Step 1 · Claim the Center",
                    explanation = "1. e4 e5 stakes an immediate claim in the center and opens diagonals for both Bishops and Queens.",
                    state = afterE4E5,
                    focusSquares = sqSet("e4", "e5"),
                    targetSquares = sqSet("d4", "d5")
                ),
                BoardDemoStep(
                    title = "Step 2 · Rapid Minor-Piece Development",
                    explanation = "2. Nf3 Nc6 3. Bc4 Bc5 brings Knights and Bishops into active central posts while clearing the back rank.",
                    state = afterBc4Bc5,
                    focusSquares = sqSet("f3", "c4", "c6", "c5"),
                    targetSquares = sqSet("e1", "g1")
                ),
                BoardDemoStep(
                    title = "Step 3 · Castle to Safety",
                    explanation = "4. O-O shelters White's King behind pawns and swings the h1 Rook onto the central f-file.",
                    state = afterCastle,
                    focusSquares = sqSet("g1", "f1"),
                    targetSquares = sqSet("f2", "g2", "h2")
                )
            ),
            exercises = listOf(
                ChessExercise(
                    id = "ex_8_develop_bishop",
                    title = "Develop a Bishop & Clear for Castling",
                    prompt = "After 1. e4 e5 2. Nf3 Nc6, develop your light-squared Bishop from f1 to an active central diagonal (c4 or b5) so you are ready to castle next!",
                    initialState = afterNf3Nc6,
                    goal = ExerciseGoal.PlayMove(
                        acceptedMoves = listOf(
                            Triple(sq("f1"), sq("c4"), null),
                            Triple(sq("f1"), sq("b5"), null)
                        ),
                        hintFrom = sq("f1"),
                        hintTo = sq("c4")
                    ),
                    hintText = "Develop your Bishop from f1 to c4 (the Italian Game) or b5 (the Ruy Lopez).",
                    successFeedback = "Classical harmony! Your Bishop is active, and your King is now ready to castle Kingside.",
                    legalButWrongFeedback = "That move is legal, though developing the f1 Bishop to c4 or b5 prepares castling and increases central pressure."
                )
            ),
            knowledgeCheck = KnowledgeCheckQuestion(
                prompt = "Which opening habit best follows classical opening principles?",
                options = listOf(
                    "Control the center, develop Knights and Bishops, and castle early",
                    "Move the same Knight repeatedly before touching other pieces",
                    "Push the edge pawns on files a and h first",
                    "Bring out the Queen on move 2 to chase pawns"
                ),
                correctIndex = 0,
                correctFeedback = "Sound judgement! Center control, rapid development, and early castling build a resilient game.",
                incorrectFeedback = "In the opening, focus on central squares, developing every minor piece, and castling your King to safety."
            ),
            completionLine = "A disciplined opening sets the stage for tactics. Next, let us study Forks, Pins, and Discovered Attacks."
        )
    }

    private fun lesson9CommonTactics(): ChessLesson {
        val forkDemo = ChessEngine.createPosition(
            pieces = mapOf(
                "g1" to wp(ChessPieceType.KING),
                "c7" to wp(ChessPieceType.KNIGHT),
                "f2" to wp(ChessPieceType.PAWN),
                "g2" to wp(ChessPieceType.PAWN),
                "h2" to wp(ChessPieceType.PAWN),
                "e8" to bp(ChessPieceType.KING),
                "a8" to bp(ChessPieceType.ROOK),
                "f7" to bp(ChessPieceType.PAWN),
                "g7" to bp(ChessPieceType.PAWN),
                "h7" to bp(ChessPieceType.PAWN)
            ),
            turn = ChessColor.BLACK,
            lastMoveSquares = "d5" to "c7",
            statusNote = "Knight Fork! Nc7+ attacks Black's King and Rook at the same time."
        )
        val pinDemo = ChessEngine.createPosition(
            pieces = mapOf(
                "g1" to wp(ChessPieceType.KING),
                "b5" to wp(ChessPieceType.BISHOP),
                "a4" to wp(ChessPieceType.PAWN),
                "f2" to wp(ChessPieceType.PAWN),
                "g2" to wp(ChessPieceType.PAWN),
                "h2" to wp(ChessPieceType.PAWN),
                "e8" to bp(ChessPieceType.KING),
                "d7" to bp(ChessPieceType.QUEEN),
                "f7" to bp(ChessPieceType.PAWN),
                "g7" to bp(ChessPieceType.PAWN),
                "h7" to bp(ChessPieceType.PAWN)
            ),
            turn = ChessColor.BLACK,
            lastMoveSquares = "f1" to "b5",
            statusNote = "Absolute Pin! Protected by a4, Bb5 pins Black's Queen to the King."
        )
        val discoveredDemo = ChessEngine.createPosition(
            pieces = mapOf(
                "g1" to wp(ChessPieceType.KING),
                "e1" to wp(ChessPieceType.ROOK),
                "d5" to wp(ChessPieceType.BISHOP),
                "f2" to wp(ChessPieceType.PAWN),
                "g2" to wp(ChessPieceType.PAWN),
                "h2" to wp(ChessPieceType.PAWN),
                "e8" to bp(ChessPieceType.KING),
                "a8" to bp(ChessPieceType.ROOK),
                "g7" to bp(ChessPieceType.PAWN),
                "h7" to bp(ChessPieceType.PAWN)
            ),
            turn = ChessColor.BLACK,
            lastMoveSquares = "e6" to "d5",
            statusNote = "Discovered Check! Re1 checks Ke8 while Bd5 attacks Ra8."
        )

        val exFork = ChessEngine.createPosition(
            pieces = mapOf(
                "g1" to wp(ChessPieceType.KING),
                "d5" to wp(ChessPieceType.KNIGHT),
                "f2" to wp(ChessPieceType.PAWN),
                "g2" to wp(ChessPieceType.PAWN),
                "h2" to wp(ChessPieceType.PAWN),
                "e8" to bp(ChessPieceType.KING),
                "a8" to bp(ChessPieceType.ROOK),
                "f7" to bp(ChessPieceType.PAWN),
                "g7" to bp(ChessPieceType.PAWN),
                "h7" to bp(ChessPieceType.PAWN)
            ),
            statusNote = "Find the Knight fork attacking King and Rook."
        )
        val exPin = ChessEngine.createPosition(
            pieces = mapOf(
                "g1" to wp(ChessPieceType.KING),
                "f1" to wp(ChessPieceType.BISHOP),
                "a4" to wp(ChessPieceType.PAWN),
                "f2" to wp(ChessPieceType.PAWN),
                "g2" to wp(ChessPieceType.PAWN),
                "h2" to wp(ChessPieceType.PAWN),
                "e8" to bp(ChessPieceType.KING),
                "d7" to bp(ChessPieceType.QUEEN),
                "f7" to bp(ChessPieceType.PAWN),
                "g7" to bp(ChessPieceType.PAWN),
                "h7" to bp(ChessPieceType.PAWN)
            ),
            statusNote = "Pin Black's Queen against Black's King using your a4 pawn for support."
        )
        val exDiscovered = ChessEngine.createPosition(
            pieces = mapOf(
                "g1" to wp(ChessPieceType.KING),
                "e1" to wp(ChessPieceType.ROOK),
                "e6" to wp(ChessPieceType.BISHOP),
                "f2" to wp(ChessPieceType.PAWN),
                "g2" to wp(ChessPieceType.PAWN),
                "h2" to wp(ChessPieceType.PAWN),
                "e8" to bp(ChessPieceType.KING),
                "a8" to bp(ChessPieceType.ROOK),
                "g7" to bp(ChessPieceType.PAWN),
                "h7" to bp(ChessPieceType.PAWN)
            ),
            statusNote = "Unleash a discovered check while attacking Black's Rook on a8."
        )

        return ChessLesson(
            id = "common_tactics",
            number = 9,
            stage = LessonStage.STRATEGY_TACTICS,
            title = "Tactics: Forks, Pins & Discovered Attacks",
            shortSummary = "Winning material through double attacks, frozen defenders, and revealed lines.",
            estimatedMinutes = "5 min",
            introLine = "Tactics are short, concrete combinations that win material or force checkmate. Master these three essential motifs.",
            sections = listOf(
                LessonSection(
                    "The Fork",
                    "A fork occurs when a single piece attacks two or more enemy targets simultaneously. Because the opponent can only answer one threat per turn, you win material. Knights are famously lethal forkers."
                ),
                LessonSection(
                    "The Pin",
                    "A pin attacks an enemy piece that shields a more valuable piece behind it along a rank, file, or diagonal. When the shielded piece is the King, it is an absolute pin—the pinned piece is legally forbidden from moving off the line. Always make sure your pinning piece is protected if the pinned piece can capture along the line!"
                ),
                LessonSection(
                    "The Discovered Attack",
                    "When you move one piece out of the way to unveil a hidden attack from a Rook, Bishop, or Queen behind it, both pieces can strike at once. A discovered check is especially devastating."
                )
            ),
            demoSteps = listOf(
                BoardDemoStep(
                    title = "The Knight Fork",
                    explanation = "Nc7+ attacks both Black's King on e8 and Rook on a8. Black must move the King out of check, allowing Nxa8 on the next turn.",
                    state = forkDemo,
                    focusSquares = sqSet("c7"),
                    targetSquares = sqSet("e8", "a8")
                ),
                BoardDemoStep(
                    title = "The Absolute Pin",
                    explanation = "Bb5—protected by the pawn on a4—pins Black's Queen on d7 directly to the King on e8. The Queen cannot leave the diagonal, and even Qxb5 loses the Queen to axb5!",
                    state = pinDemo,
                    focusSquares = sqSet("a4", "b5"),
                    targetSquares = sqSet("d7", "e8")
                ),
                BoardDemoStep(
                    title = "The Discovered Check",
                    explanation = "Moving the Bishop from e6 to d5 opens the e-file so Re1 gives check, while the Bishop simultaneously aims at Black's undefended Rook on a8!",
                    state = discoveredDemo,
                    focusSquares = sqSet("e1", "d5"),
                    targetSquares = sqSet("e8", "a8")
                )
            ),
            exercises = listOf(
                ChessExercise(
                    id = "ex_9_fork",
                    title = "Execute a Knight Fork",
                    prompt = "Jump your Knight from d5 to fork Black's King on e8 and Rook on a8 simultaneously!",
                    initialState = exFork,
                    goal = ExerciseGoal.PlayMove(
                        acceptedMoves = listOf(Triple(sq("d5"), sq("c7"), null))
                    ),
                    hintText = "Move your Knight from d5 to c7 to attack both e8 and a8.",
                    successFeedback = "A textbook royal fork! Black must answer the check, leaving the Rook on a8 to fall.",
                    legalButWrongFeedback = "Look for a square where your Knight attacks both e8 and a8 on the same turn."
                ),
                ChessExercise(
                    id = "ex_9_pin",
                    title = "Pin the Queen to the King",
                    prompt = "Slide your Bishop from f1 to b5—where your a4 pawn defends it—to pin Black's Queen on d7 against the Black King on e8!",
                    initialState = exPin,
                    goal = ExerciseGoal.PlayMove(
                        acceptedMoves = listOf(Triple(sq("f1"), sq("b5"), null))
                    ),
                    hintText = "Move your Bishop from f1 to b5 along the diagonal, backed by your a4 pawn.",
                    successFeedback = "Razor-sharp pin! Protected by your a4 pawn, Bb5 traps Black's Queen—even Qxb5 loses the Queen to axb5!",
                    legalButWrongFeedback = "Align your Bishop on b5, protected by your a4 pawn, along the same diagonal as Black's Queen (d7) and King (e8)."
                ),
                ChessExercise(
                    id = "ex_9_discovered",
                    title = "Unleash a Discovered Check",
                    prompt = "Move your Bishop off e6 to reveal check from your Rook on e1 while attacking Black's Rook on a8!",
                    initialState = exDiscovered,
                    goal = ExerciseGoal.PlayMove(
                        acceptedMoves = listOf(Triple(sq("e6"), sq("d5"), null))
                    ),
                    hintText = "Step your Bishop from e6 to d5: Re1 gives check and Bd5 targets a8.",
                    successFeedback = "Brilliant discovered check! Black must rescue the King while the Rook on a8 is defenseless.",
                    legalButWrongFeedback = "Move the e6 Bishop to a square that both opens the e-file check AND attacks Black's Rook on a8."
                )
            ),
            knowledgeCheck = KnowledgeCheckQuestion(
                prompt = "What happens during a discovered attack?",
                options = listOf(
                    "Moving one piece uncovers an attack from a sliding piece behind it",
                    "A pawn captures diagonally onto an empty square",
                    "A King moves two squares toward a Rook",
                    "One piece stays behind to guard a pawn"
                ),
                correctIndex = 0,
                correctFeedback = "Precisely! Stepping out of the way lets the hidden Rook, Bishop, or Queen spring into action.",
                incorrectFeedback = "Think of the word 'discovered': one piece steps aside to reveal a hidden line of attack from a piece behind it."
            ),
            completionLine = "Your tactical sight is sharpening nicely! Let us complete the curriculum with Beginner Endgame Fundamentals."
        )
    }

    private fun lesson10BeginnerEndgames(): ChessLesson {
        val oppositionDemo = ChessEngine.createPosition(
            pieces = mapOf(
                "e5" to wp(ChessPieceType.KING),
                "e4" to wp(ChessPieceType.PAWN),
                "e7" to bp(ChessPieceType.KING)
            ),
            turn = ChessColor.BLACK,
            lastMoveSquares = "d5" to "e5",
            statusNote = "White's King stands ahead of the pawn in direct opposition—Black must yield!"
        )
        val escortDemo = ChessEngine.createPosition(
            pieces = mapOf(
                "f6" to wp(ChessPieceType.KING),
                "e6" to wp(ChessPieceType.PAWN),
                "f8" to bp(ChessPieceType.KING)
            ),
            statusNote = "The King controls the promotion square e8 so the passed pawn marches home."
        )
        val mateVsStalemate = ChessEngine.createPosition(
            pieces = mapOf(
                "f7" to wp(ChessPieceType.KING),
                "g5" to wp(ChessPieceType.QUEEN),
                "h8" to bp(ChessPieceType.KING)
            ),
            statusNote = "Qg7# is checkmate; Qg6 would accidentally stalemate Black!"
        )
        val exOpposition = ChessEngine.createPosition(
            pieces = mapOf(
                "d5" to wp(ChessPieceType.KING),
                "e4" to wp(ChessPieceType.PAWN),
                "e7" to bp(ChessPieceType.KING)
            ),
            statusNote = "Step your King in front of your pawn to seize the opposition."
        )

        return ChessLesson(
            id = "beginner_endgames",
            number = 10,
            stage = LessonStage.ENDGAME,
            title = "Beginner Endgame Fundamentals",
            shortSummary = "Active King, key squares, opposition, and mating cleanly without stalemate.",
            estimatedMinutes = "5 min",
            introLine = "When most pieces leave the board, the rules of strategy shift. Welcome to my favorite subject—the classical endgame.",
            sections = listOf(
                LessonSection(
                    "Activate Your King",
                    "In the opening the King hides for safety, but in the endgame the King becomes a powerful fighting piece. March it toward the center and directly in front of your passed pawns."
                ),
                LessonSection(
                    "Key Squares & Opposition",
                    "To promote a lone pawn against an enemy King, lead with your King—not your pawn. When the two Kings stand facing each other with one empty square between them, the side NOT to move holds the opposition and forces the rival King to give way."
                ),
                LessonSection(
                    "Finish Cleanly Without Stalemate",
                    "When mating a lone King with a Queen or Rook, use your King to support the mating square and always verify your opponent has a legal square unless you are delivering checkmate."
                )
            ),
            demoSteps = listOf(
                BoardDemoStep(
                    title = "Leading with the King & Opposition",
                    explanation = "White's King stands in front of the e4 pawn on e5, facing Black's King on e7 with one square (e6) between them. Because it is Black's turn, Black must step aside and surrender d6 or f6.",
                    state = oppositionDemo,
                    focusSquares = sqSet("e5", "e4"),
                    targetSquares = sqSet("d6", "e6", "f6")
                ),
                BoardDemoStep(
                    title = "Escorting the Passed Pawn",
                    explanation = "With White's King controlling e7 and supporting the advance, the passed pawn on e6 marches cleanly toward promotion on e8.",
                    state = escortDemo,
                    focusSquares = sqSet("f6", "e6"),
                    targetSquares = sqSet("e7", "e8")
                ),
                BoardDemoStep(
                    title = "Precision Over Stalemate",
                    explanation = "White's King on f7 guards g7 and g8. Moving Qg5→g7# delivers checkmate—whereas Qg5→g6 would leave Black with no legal moves without check, throwing away the win in a stalemate!",
                    state = mateVsStalemate,
                    focusSquares = sqSet("f7", "g5"),
                    targetSquares = sqSet("g7")
                )
            ),
            exercises = listOf(
                ChessExercise(
                    id = "ex_10_opposition",
                    title = "Take the Opposition in Front of Your Pawn",
                    prompt = "Step your King directly in front of your e4 pawn to e5, seizing direct opposition against Black's King on e7!",
                    initialState = exOpposition,
                    goal = ExerciseGoal.PlayMove(
                        acceptedMoves = listOf(Triple(sq("d5"), sq("e5"), null))
                    ),
                    hintText = "Move your King from d5 to e5 so it faces Black's King with e6 between them.",
                    successFeedback = "Masterful endgame technique! With your King on e5 holding the opposition, Black must yield the key squares.",
                    legalButWrongFeedback = "Avoid pushing the pawn prematurely or stepping back. Place your King on e5 directly facing Black's King."
                ),
                ChessExercise(
                    id = "ex_10_clean_mate",
                    title = "Deliver Checkmate Without Stalemate",
                    prompt = "Your King on f7 supports the attack. Deliver checkmate in one move with your Queen—and beware of stalemate on g6!",
                    initialState = mateVsStalemate,
                    goal = ExerciseGoal.PlayMove(
                        acceptedMoves = listOf(
                            Triple(sq("g5"), sq("g7"), null),
                            Triple(sq("g5"), sq("g8"), null),
                            Triple(sq("g5"), sq("h6"), null),
                            Triple(sq("g5"), sq("h5"), null),
                            Triple(sq("g5"), sq("h4"), null)
                        ),
                        hintFrom = sq("g5"),
                        hintTo = sq("g7"),
                        requireCheckmate = true
                    ),
                    hintText = "Deliver checkmate with your Queen—for example, g5 to g7 or g8 (backed by your King on f7), or along the h-file.",
                    successFeedback = "Checkmate! With your King on f7 sealing the escape squares, your Queen finishes the endgame cleanly.",
                    legalButWrongFeedback = "That does not deliver checkmate. Use your Queen and supporting King on f7 to check Black's King with zero escape squares!"
                )
            ),
            knowledgeCheck = KnowledgeCheckQuestion(
                prompt = "In a King-and-Pawn endgame, where should your King generally stand to escort a pawn safely to promotion?",
                options = listOf(
                    "In front of your pawn to clear key squares and hold the opposition",
                    "Tucked in the corner far behind the pawn",
                    "Directly behind the pawn for the entire endgame",
                    "Away from the center avoiding the enemy King"
                ),
                correctIndex = 0,
                correctFeedback = "Superb! Leading with your King clears the path and secures the promotion square.",
                incorrectFeedback = "In the endgame, your King leads from the front—controlling the key squares ahead of the pawn."
            ),
            completionLine = "Congratulations! You have completed the entire chess curriculum. Step over to the Practice Table anytime to test your skills!"
        )
    }
}
