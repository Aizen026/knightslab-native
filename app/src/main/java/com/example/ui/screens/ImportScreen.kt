package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chess.PgnCodec
import com.example.model.GameSource
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonErrorBg
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.EmeraldOnPrimary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateBorderStrong
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceHigh
import com.example.ui.theme.SlateSurfaceHigher
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.KnightLabUiState

private val LICHESS_SUGGESTIONS = listOf("DrNykterstein", "Alireza2003", "Penguingim1")
private val CHESSCOM_SUGGESTIONS = listOf("MagnusCarlsen", "Hikaru", "GothamChess")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImportScreen(
    state: KnightLabUiState,
    pastedPgnText: String,
    onPastedPgnChange: (String) -> Unit,
    onFetchLichess: (String) -> Unit,
    onFetchChessCom: (String) -> Unit,
    onClearImportFeedback: () -> Unit,
    onAnalyzePgn: (String, GameSource) -> Result<Unit>,
    onSaveRemotePgn: (String, GameSource, String) -> Unit,
    onBatchSavePgn: (String, GameSource, (Int) -> Unit) -> Unit,
    onRequestOpenPgnFile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var subTab by rememberSaveable { mutableStateOf("lichess") }
    var lichessUser by rememberSaveable { mutableStateOf("") }
    var chessComUser by rememberSaveable { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    var localFeedback by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Import Games",
                    color = TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Pull recent games directly from Lichess or Chess.com by username, or paste any PGN for instant analysis and offline storage.",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            }

            // Segmented source selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SlateSurface)
                    .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("lichess" to "Lichess", "chesscom" to "Chess.com", "pgn" to "Paste PGN").forEach { (id, label) ->
                    val active = subTab == id
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) SlateSurfaceHigher else Color.Transparent)
                            .clickable {
                                subTab = id
                                localError = null
                                localFeedback = null
                                onClearImportFeedback()
                            }
                            .testTag("import_tab_$id"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (active) TextPrimary else TextSecondary,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // Lichess & Chess.com Form
            if (subTab == "lichess" || subTab == "chesscom") {
                val queryValue = if (subTab == "lichess") lichessUser else chessComUser
                val onSubmit = {
                    localError = null
                    if (subTab == "lichess") onFetchLichess(lichessUser) else onFetchChessCom(chessComUser)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SlateSurface)
                        .border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = queryValue,
                        onValueChange = {
                            if (subTab == "lichess") lichessUser = it else chessComUser = it
                        },
                        placeholder = {
                            Text(
                                text = if (subTab == "lichess") "Lichess username (e.g. DrNykterstein)" else "Chess.com username (e.g. MagnusCarlsen)",
                                color = TextMuted,
                                fontSize = 13.sp
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = SlateBorderStrong,
                            focusedContainerColor = ObsidianBackground,
                            unfocusedContainerColor = ObsidianBackground,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("import_username_input")
                    )

                    Button(
                        onClick = onSubmit,
                        enabled = !state.importLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = EmeraldOnPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("btn_fetch_games")
                    ) {
                        if (state.importLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = EmeraldOnPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Fetching Games...", fontWeight = FontWeight.SemiBold)
                        } else {
                            Text("Fetch Games", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Try a public account:", color = TextSecondary, fontSize = 12.sp)
                        val handles = if (subTab == "lichess") LICHESS_SUGGESTIONS else CHESSCOM_SUGGESTIONS
                        handles.forEach { handle ->
                            Text(
                                text = handle,
                                color = EmeraldBright,
                                fontFamily = JetBrainsMono,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .clickable {
                                        if (subTab == "lichess") {
                                            lichessUser = handle
                                            onFetchLichess(handle)
                                        } else {
                                            chessComUser = handle
                                            onFetchChessCom(handle)
                                        }
                                    }
                                    .padding(horizontal = 2.dp)
                            )
                        }
                    }
                }
            } else {
                // Paste PGN / Open .pgn File Tab
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SlateSurface)
                        .border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("PGN or FEN Notation", color = TextPrimary, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        OutlinedButton(
                            onClick = onRequestOpenPgnFile,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 40.dp).testTag("btn_open_pgn_file")
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp), tint = TextPrimary)
                            Spacer(Modifier.width(6.dp))
                            Text("Open .pgn File", fontSize = 12.sp, color = TextPrimary)
                        }
                    }

                    OutlinedTextField(
                        value = pastedPgnText,
                        onValueChange = onPastedPgnChange,
                        minLines = 7,
                        maxLines = 12,
                        textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 12.sp, color = TextPrimary),
                        placeholder = {
                            Text(
                                text = "Paste full PGN headers & moves or a FEN position...\n\nExample:\n1. e4 e5 2. Nf3 Nc6 3. Bb5 a6 4. Ba4 Nf6 5. O-O Be7",
                                color = TextMuted,
                                fontFamily = JetBrainsMono,
                                fontSize = 12.sp
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = SlateBorderStrong,
                            focusedContainerColor = ObsidianBackground,
                            unfocusedContainerColor = ObsidianBackground
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pgn_paste_input")
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                localError = null
                                localFeedback = null
                                if (pastedPgnText.isBlank()) {
                                    localError = "Paste a PGN or FEN string first."
                                    return@Button
                                }
                                val parts = PgnCodec.splitMultiGamePgn(pastedPgnText)
                                val res = onAnalyzePgn(parts.firstOrNull() ?: pastedPgnText, GameSource.PASTE)
                                res.onFailure { localError = it.message ?: "Invalid PGN or FEN notation." }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = EmeraldOnPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("btn_load_in_analyzer")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Load in Analyzer", fontWeight = FontWeight.SemiBold)
                        }

                        OutlinedButton(
                            onClick = {
                                localError = null
                                localFeedback = null
                                if (pastedPgnText.isBlank()) {
                                    localError = "Paste a PGN or FEN string before saving."
                                    return@OutlinedButton
                                }
                                onBatchSavePgn(pastedPgnText, GameSource.PASTE) { count ->
                                    if (count > 0) {
                                        localFeedback = if (count == 1) "Saved 1 game to your Offline Library." else "Saved $count games to your Offline Library."
                                    } else {
                                        localError = "Could not parse PGN input."
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("btn_save_pasted_offline")
                        ) {
                            Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp), tint = TextPrimary)
                            Spacer(Modifier.width(6.dp))
                            Text("Save for Offline Review", color = TextPrimary)
                        }
                    }
                }
            }

            // Error / Status Feedback Banners
            val displayError = localError ?: state.importError
            if (displayError != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(CrimsonErrorBg)
                        .border(1.dp, CrimsonError.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Text(displayError, color = Color(0xFFFECACA), fontSize = 13.sp)
                }
            }
            val displayFeedback = localFeedback ?: state.pgnFeedback
            if (displayFeedback != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(EmeraldContainer)
                        .border(1.dp, EmeraldPrimary.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Text(displayFeedback, color = EmeraldOnContainer, fontSize = 13.sp)
                }
            }

            // Remote Games Results List
            if (state.remoteGames.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SlateSurface)
                        .border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recent Games", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text("${state.remoteGames.size} loaded", color = TextSecondary, fontFamily = JetBrainsMono, fontSize = 12.sp)
                    }
                    HorizontalDivider(color = SlateBorder)

                    state.remoteGames.forEachIndexed { idx, game ->
                        if (idx > 0) HorizontalDivider(color = SlateBorder.copy(alpha = 0.6f))
                        val isSaved = game.id in state.savedRemoteIds
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val wLabel = game.white + (game.whiteElo?.let { " ($it)" } ?: "")
                            val bLabel = game.black + (game.blackElo?.let { " ($it)" } ?: "")
                            Text(
                                text = "$wLabel vs $bLabel",
                                color = TextPrimary,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${game.result} · ${game.timeControl} · ${game.opening} · ${game.date}",
                                color = TextSecondary,
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { onAnalyzePgn(game.pgn, game.source) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldPrimary,
                                        contentColor = EmeraldOnPrimary
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.heightIn(min = 40.dp)
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Analyze", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }

                                OutlinedButton(
                                    onClick = { onSaveRemotePgn(game.pgn, game.source, game.id) },
                                    enabled = !isSaved,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.heightIn(min = 40.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isSaved) Icons.Default.Check else Icons.Default.BookmarkAdd,
                                        contentDescription = null,
                                        tint = if (isSaved) EmeraldBright else TextPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (isSaved) "Saved" else "Save Offline",
                                        fontSize = 12.sp,
                                        color = if (isSaved) EmeraldBright else TextPrimary
                                    )
                                }

                                if (game.url.startsWith("http")) {
                                    IconButton(
                                        onClick = {
                                            try {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(game.url)))
                                            } catch (_: Exception) {}
                                        },
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = "Open game online",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
