package com.example.model

import com.example.engine.ChessPieceType
import com.example.resources.Res
import com.example.resources.img_game_chess
import com.example.resources.img_rival_professor_1797222827787
import org.jetbrains.compose.resources.DrawableResource

enum class Difficulty(val label: String, val depthLabel: String) {
    NOVICE("Novice", "Relaxed & forgiving"),
    CLUB("Club", "Sharp parlour regular"),
    MASTER("Master", "Deep tactical lookahead")
}

enum class PlayMode(val label: String) {
    VS_INSTRUCTOR("vs. Prof Barnaby"),
    PASS_AND_PLAY("Pass & Play")
}

/**
 * Prof Barnaby is the sole chess instructor and practice opponent across the app.
 * Uses only the character details established in the source codebase.
 */
object ProfBarnaby {
    const val DISPLAY_NAME = "Prof Barnaby"
    const val TITLE = "Grandmaster Scholar"
    const val BIO = "Author of seven volumes on classical endgames. Speaks gently, calculates mercilessly."
    val portraitRes: DrawableResource = Res.drawable.img_rival_professor_1797222827787
    val boardArtRes: DrawableResource = Res.drawable.img_game_chess

    val greetings = listOf(
        "Splendid! Nothing sharpens the mind like a study at the chessboard.",
        "Adjusting my spectacles—do show me an intriguing opening!",
        "Every chess game is a conversation in pure logic. Your move."
    )
    val playerGoodMoveQuips = listOf(
        "Fascinating! Straight out of the 1894 Vienna treatise!",
        "Aha! A textbook tactical flourish—well spotted!",
        "My word, that complicates my calculations delightfully!"
    )
    val instructorGoodMoveQuips = listOf(
        "Observe how geometry governs the center.",
        "A quiet move, yet it carries considerable weight.",
        "Just as theory suggests—your reply should be instructive."
    )
    val thinkingQuips = listOf(
        "Calculating variations...",
        "Stroking my mustache in thought...",
        "Examining the endgame implications..."
    )
    val hintQuips = listOf(
        "A scholar's tip: examine the glowing move carefully.",
        "Consider this candidate move—it strengthens your position."
    )
    val instructorWinQuips = listOf(
        "A most illuminating study! Shall we analyze another game?",
        "Chess rewards patience. Care for another practice match?"
    )
    val playerWinQuips = listOf(
        "Extraordinary! I must write that combination in my notebook!",
        "Masterfully played! The student has surpassed the professor!"
    )
    val drawQuips = listOf(
        "Perfect equilibrium—an academic draw!",
        "Neither side could tip the balance. Bravo!"
    )
}

enum class MatchOutcome {
    ONGOING,
    PLAYER_ONE_WIN,
    PLAYER_TWO_WIN,
    DRAW
}

data class SessionTally(
    val wins: Int = 0,
    val draws: Int = 0,
    val losses: Int = 0
) {
    val played: Int get() = wins + draws + losses
}

data class RuleSection(
    val heading: String,
    val body: String
)

data class PieceGuideEntry(
    val type: ChessPieceType,
    val relativeValue: String,
    val movementSummary: String
)

object ChessReferenceGuide {
    const val OBJECTIVE = "Trap the opposing King in checkmate—attacked with no legal escape."

    val pieceEntries: List<PieceGuideEntry> = listOf(
        PieceGuideEntry(
            type = ChessPieceType.PAWN,
            relativeValue = "1 pt",
            movementSummary = "Moves forward 1 square (or 2 from its starting rank). Captures 1 square diagonally forward and promotes on the 8th rank."
        ),
        PieceGuideEntry(
            type = ChessPieceType.KNIGHT,
            relativeValue = "3 pts",
            movementSummary = "Leaps in an L-shape (two squares in one direction, then one square perpendicular). The only piece that jumps over others."
        ),
        PieceGuideEntry(
            type = ChessPieceType.BISHOP,
            relativeValue = "3 pts",
            movementSummary = "Slides any number of open squares diagonally, remaining on its starting square color all game."
        ),
        PieceGuideEntry(
            type = ChessPieceType.ROOK,
            relativeValue = "5 pts",
            movementSummary = "Slides any number of open squares along ranks (rows) and files (columns). Partners with the King to castle."
        ),
        PieceGuideEntry(
            type = ChessPieceType.QUEEN,
            relativeValue = "9 pts",
            movementSummary = "Combines the Rook and Bishop—sliding any number of open squares horizontally, vertically, or diagonally."
        ),
        PieceGuideEntry(
            type = ChessPieceType.KING,
            relativeValue = "Royal",
            movementSummary = "Steps 1 square in any direction and may never move into check. Must be protected at all times."
        )
    )

    val sections: List<RuleSection> = listOf(
        RuleSection(
            "Board & Starting Setup",
            "Place the 8×8 board with a light square (h1) in White's bottom-right corner. Files run a–h left to right; ranks run 1–8 bottom to top. Each Queen starts on her own color (d1 for White, d8 for Black)."
        ),
        RuleSection(
            "Check, Checkmate & Stalemate",
            "When your King is attacked (in check), you must immediately Move the King, Block the attack, or Capture the attacker. If no legal move escapes check, it is checkmate and the game ends. If a player has no legal moves while NOT in check, it is stalemate—a draw."
        ),
        RuleSection(
            "Special Moves",
            "Castling moves the King two squares toward an unmoved Rook and hops the Rook across (path clear, King not in, through, or into check). En Passant lets a 5th-rank pawn capture an adjacent enemy pawn that just advanced two squares, on the immediately following turn only. A pawn reaching the far rank promotes to Queen, Rook, Bishop, or Knight."
        ),
        RuleSection(
            "Draws",
            "A match ends in a draw by stalemate, insufficient mating material, threefold repetition of the same position, the fifty-move rule without a capture or pawn move, or mutual agreement."
        )
    )

    const val SCHOLAR_TIP =
        "Develop your Knights and Bishops toward the center, castle early to shelter your King, and activate your King in the endgame."
}
