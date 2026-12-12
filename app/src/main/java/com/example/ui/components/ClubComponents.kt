package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chess.ChessPiece
import com.example.chess.PieceColor
import com.example.chess.PieceStyleOption
import com.example.chess.PieceType
import com.example.data.AvatarPreset
import com.example.data.ChessRank
import com.example.ui.theme.BrassGold
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.RankCmBg
import com.example.ui.theme.RankCmFg
import com.example.ui.theme.RankGmBg
import com.example.ui.theme.RankGmFg
import com.example.ui.theme.RankImBg
import com.example.ui.theme.RankImFg
import com.example.ui.theme.RankNoneBg
import com.example.ui.theme.RankNoneFg
import com.example.ui.theme.RankRmBg
import com.example.ui.theme.RankRmFg
import java.io.ByteArrayOutputStream
import kotlin.math.min

fun decodeBase64Bitmap(base64: String?): Bitmap? {
    if (base64.isNullOrBlank()) return null
    return try {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (_: Exception) {
        null
    }
}

fun encodePickedPhotoToBase64(context: Context, uri: Uri): String? {
    return try {
        val input = context.contentResolver.openInputStream(uri) ?: return null
        val original = input.use { BitmapFactory.decodeStream(it) } ?: return null
        val side = min(original.width, original.height)
        val x = (original.width - side) / 2
        val y = (original.height - side) / 2
        val cropped = Bitmap.createBitmap(original, x, y, side, side)
        val scaled = Bitmap.createScaledBitmap(cropped, 144, 144, true)
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
        val bytes = out.toByteArray()
        Base64.encodeToString(bytes, Base64.NO_WRAP)
    } catch (_: Exception) {
        null
    }
}

@Composable
fun PlayerAvatar(
    avatarKey: String,
    avatarBase64: String? = null,
    size: Dp = 44.dp,
    borderColor: Color = BrassGold.copy(alpha = 0.65f),
    modifier: Modifier = Modifier
) {
    val bitmap = remember(avatarBase64) { decodeBase64Bitmap(avatarBase64) }
    val preset = remember(avatarKey) { AvatarPreset.fromKey(avatarKey) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(ObsidianSurfaceHigh)
            .border(1.5.dp, borderColor, CircleShape)
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Zdjęcie profilowe gracza",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val pieceType = when (preset) {
                AvatarPreset.KNIGHT -> PieceType.KNIGHT
                AvatarPreset.KING -> PieceType.KING
                AvatarPreset.QUEEN -> PieceType.QUEEN
                AvatarPreset.ROOK -> PieceType.ROOK
                AvatarPreset.BISHOP -> PieceType.BISHOP
                AvatarPreset.PAWN -> PieceType.PAWN
                AvatarPreset.CROWN, AvatarPreset.SHIELD -> null
            }
            if (pieceType != null) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(size * 0.14f)
                ) {
                    drawChessPiece(
                        piece = ChessPiece(PieceColor.WHITE, pieceType),
                        style = PieceStyleOption.ROYAL_GOLD,
                        topLeft = androidx.compose.ui.geometry.Offset.Zero,
                        squareSize = minOf(this.size.width, this.size.height)
                    )
                }
            } else {
                Icon(
                    imageVector = if (preset == AvatarPreset.CROWN) Icons.Filled.EmojiEvents else Icons.Filled.Shield,
                    contentDescription = preset.labelPl,
                    tint = BrassGold,
                    modifier = Modifier.size(size * 0.56f)
                )
            }
        }
    }
}

@Composable
fun RankBadge(
    rank: ChessRank,
    isManual: Boolean = false,
    showWhenNone: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (rank == ChessRank.NONE && !showWhenNone) return
    val (bg, fg) = when (rank) {
        ChessRank.NONE -> RankNoneBg to RankNoneFg
        ChessRank.CM -> RankCmBg to RankCmFg
        ChessRank.RM -> RankRmBg to RankRmFg
        ChessRank.IM -> RankImBg to RankImFg
        ChessRank.GM -> RankGmBg to RankGmFg
    }
    val label = if (rank == ChessRank.NONE) "GRACZ" else rank.code
    Surface(
        color = bg,
        shape = RoundedCornerShape(6.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = if (isManual && rank != ChessRank.NONE) "$label*" else label,
                color = fg,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            )
        }
    }
}

fun formatClockMs(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) + 999L) / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%02d:%02d".format(minutes, seconds)
}
