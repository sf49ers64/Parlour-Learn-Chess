package com.example.ui.boards

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.*
import com.example.ui.theme.*

@Composable
fun ChessBoardView(
    state: ChessState,
    showCoordinates: Boolean,
    onSquareTap: (GridPos) -> Unit,
    onSelectPromotion: (ChessPieceType) -> Unit,
    onDismissPromotion: () -> Unit,
    modifier: Modifier = Modifier,
    interactive: Boolean = true,
    focusSquares: Set<GridPos> = emptySet(),
    targetSquares: Set<GridPos> = emptySet(),
    boardTestTag: String = "chess_board"
) {
    val tableFinish = LocalTableFinish.current
    val chessFont = ParlorSymbolsFont
    val monoFont = JetBrainsMonoFont
    val legalTargets = remember(state.selected, state, interactive) {
        if (!interactive) emptySet()
        else state.selected?.let { sel ->
            ChessEngine.legalMovesFrom(state, sel).map { it.to }.toSet()
        } ?: emptySet()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(listOf(tableFinish.frameInner, tableFinish.frameOuter)))
            .border(2.5.dp, tableFinish.brassTrim.copy(alpha = 0.78f), RoundedCornerShape(18.dp))
            .padding(10.dp)
            .testTag(boardTestTag)
    ) {
        val innerSize = (maxWidth - 20.dp).coerceAtLeast(160.dp)
        val cellDp: Dp = innerSize / 8f
        val pieceFontSp = (cellDp.value * 0.66f).coerceIn(16f, 38f)
        val coordFontSp = (cellDp.value * 0.21f).coerceIn(8f, 11f)
        val files = "abcdefgh"

        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(10.dp))
        ) {
            for (r in 0 until 8) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    for (c in 0 until 8) {
                        val pos = GridPos(r, c)
                        val isLight = (r + c) % 2 == 0
                        val piece = state.board[r][c]
                        val isSelected = state.selected == pos
                        val isLastMove = state.lastMove?.from == pos || state.lastMove?.to == pos
                        val isHint = state.hintMove?.from == pos || state.hintMove?.to == pos
                        val isLegalTarget = pos in legalTargets
                        val isKingInCheck = piece != null && piece.type == ChessPieceType.KING && piece.color == state.inCheckColor
                        val isFocusHighlight = pos in focusSquares
                        val isTargetHighlight = pos in targetSquares

                        var isKeyboardFocused by remember { mutableStateOf(false) }

                        val baseColor = when {
                            isLastMove -> if (isLight) Color(0xFFE7CA7A) else Color(0xFFA87B3A)
                            else -> if (isLight) MapleSquare else WalnutSquare
                        }

                        val algebraic = pos.toAlgebraic()
                        val squareDesc = buildString {
                            append("Square $algebraic")
                            if (piece != null) {
                                val colorName = if (piece.color == ChessColor.WHITE) "White" else "Black"
                                append(", $colorName ${piece.type.displayName}")
                            } else {
                                append(", empty")
                            }
                            if (isSelected) append(", selected")
                            if (isKingInCheck) append(", in check")
                            if (isLegalTarget) {
                                append(if (piece != null) ", legal capture" else ", legal move")
                            }
                            if (isHint) append(", suggested square")
                        }

                        val squareModifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(baseColor)
                            .semantics { contentDescription = squareDesc }
                            .let { base ->
                                if (interactive) {
                                    base
                                        .onFocusChanged { isKeyboardFocused = it.isFocused }
                                        .clickable(
                                            role = Role.Button,
                                            onClickLabel = "Select $algebraic",
                                            onClick = { onSquareTap(pos) }
                                        )
                                        .testTag("chess_square_$algebraic")
                                } else {
                                    base
                                }
                            }

                        Box(
                            modifier = squareModifier,
                            contentAlignment = Alignment.Center
                        ) {
                            // Selection tint
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(BrassGoldBright.copy(alpha = 0.48f))
                                )
                            }

                            // Lesson demonstration overlays
                            if (isFocusHighlight) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(LessonFocusGlow.copy(alpha = 0.28f))
                                        .border(2.dp, LessonFocusGlow.copy(alpha = 0.85f))
                                )
                            }
                            if (isTargetHighlight) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(LegalMoveGlow.copy(alpha = 0.26f))
                                        .border(2.dp, LegalMoveGlow.copy(alpha = 0.9f))
                                )
                            }

                            // Check glow, legal move indicator, and hint border
                            if (isKingInCheck || isLegalTarget || isHint) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val center = Offset(size.width / 2f, size.height / 2f)
                                    val cell = size.minDimension
                                    if (isKingInCheck) {
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(CheckAlertRed.copy(alpha = 0.9f), CheckAlertRed.copy(alpha = 0f)),
                                                center = center,
                                                radius = cell * 0.55f
                                            ),
                                            radius = cell * 0.55f,
                                            center = center
                                        )
                                    }
                                    if (isHint) {
                                        drawRect(
                                            color = HintGlow,
                                            topLeft = Offset(2.5f, 2.5f),
                                            size = androidx.compose.ui.geometry.Size(size.width - 5f, size.height - 5f),
                                            style = Stroke(width = 4.5f)
                                        )
                                    }
                                    if (isLegalTarget) {
                                        if (piece == null) {
                                            drawCircle(
                                                color = Color(0xFF1F6A47).copy(alpha = 0.78f),
                                                radius = cell * 0.16f,
                                                center = center
                                            )
                                        } else {
                                            drawCircle(
                                                color = Color(0xFF1F6A47).copy(alpha = 0.88f),
                                                radius = cell * 0.44f,
                                                center = center,
                                                style = Stroke(width = 5f)
                                            )
                                        }
                                    }
                                }
                            }

                            // Embossed Staunton chess piece glyph
                            if (piece != null) {
                                val glyph = piece.type.displayGlyph
                                // Drop shadow
                                Text(
                                    text = glyph,
                                    style = TextStyle(
                                        color = Color.Black.copy(alpha = 0.42f),
                                        fontSize = pieceFontSp.sp,
                                        fontFamily = chessFont
                                    ),
                                    modifier = Modifier.offset(x = 1.dp, y = 1.5.dp)
                                )
                                // Crisp dark rim contrast for white pieces
                                if (piece.color == ChessColor.WHITE) {
                                    Text(
                                        text = glyph,
                                        style = TextStyle(
                                            color = Color(0xFF3A2414),
                                            fontSize = (pieceFontSp + 1.4f).sp,
                                            fontFamily = chessFont
                                        )
                                    )
                                }
                                Text(
                                    text = glyph,
                                    style = TextStyle(
                                        color = if (piece.color == ChessColor.WHITE) PieceIvory else Color(0xFF1A1614),
                                        fontSize = pieceFontSp.sp,
                                        fontFamily = chessFont
                                    )
                                )
                            }

                            // Rank & file coordinate labels
                            if (showCoordinates) {
                                val coordColor = if (isLight) WalnutSquare.copy(alpha = 0.9f) else MapleSquare.copy(alpha = 0.9f)
                                if (c == 0) {
                                    Text(
                                        text = (8 - r).toString(),
                                        style = TextStyle(
                                            color = coordColor,
                                            fontSize = coordFontSp.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = monoFont
                                        ),
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(start = 2.dp, top = 1.dp)
                                    )
                                }
                                if (r == 7) {
                                    Text(
                                        text = files[c].toString(),
                                        style = TextStyle(
                                            color = coordColor,
                                            fontSize = coordFontSp.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = monoFont
                                        ),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(end = 2.dp, bottom = 1.dp)
                                    )
                                }
                            }

                            // High-contrast keyboard focus ring
                            if (isKeyboardFocused) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .border(3.dp, BrassGoldBright)
                                        .padding(2.dp)
                                        .border(1.dp, ParlorEspresso)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.pendingPromotion != null) {
        AlertDialog(
            onDismissRequest = onDismissPromotion,
            title = { Text("Promote Pawn", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Choose the piece for your promoted pawn:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        listOf(
                            ChessPieceType.QUEEN to "Queen",
                            ChessPieceType.ROOK to "Rook",
                            ChessPieceType.BISHOP to "Bishop",
                            ChessPieceType.KNIGHT to "Knight"
                        ).forEach { (type, label) ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(
                                        role = Role.Button,
                                        onClickLabel = "Promote to $label",
                                        onClick = { onSelectPromotion(type) }
                                    )
                                    .testTag("promote_${type.name.lowercase()}"),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, BrassGold)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = type.displayGlyph,
                                        fontSize = 28.sp,
                                        fontFamily = chessFont,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(label, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissPromotion) { Text("Cancel") }
            }
        )
    }
}
