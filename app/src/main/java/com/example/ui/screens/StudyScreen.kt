package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chess.PgnCodec
import com.example.chess.STANDARD_START_FEN
import com.example.data.study.MasteryCurriculum
import com.example.data.study.OpeningCurriculum
import com.example.model.EndgameDrill
import com.example.model.EndgameGoal
import com.example.model.LichessExplorerResult
import com.example.model.OpeningLine
import com.example.model.OpeningSide
import com.example.model.SparringStrength
import com.example.model.StrategyLesson
import com.example.model.StudyCategory
import com.example.model.StudyProgress
import com.example.model.TacticPuzzle
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningBg
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.EmeraldOnPrimary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SkySecondary
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceDeep
import com.example.ui.theme.SlateSurfaceHigh
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.KnightLabUiState

private sealed interface StudyRoute {
    data object Catalog : StudyRoute
    data class Opening(val line: OpeningLine) : StudyRoute
    data class Strategy(val lesson: StrategyLesson) : StudyRoute
    data class Tactic(val puzzle: TacticPuzzle) : StudyRoute
    data class Sparring(val config: SparringConfig) : StudyRoute
}

@Composable
fun StudyScreen(
    state: KnightLabUiState,
    onMarkOpeningStudied: (String) -> Unit,
    onMarkOpeningDrilled: (String) -> Unit,
    onMarkStrategyCompleted: (String) -> Unit,
    onRecordTacticSolved: (String, Boolean) -> Unit,
    onRecordTacticMistake: () -> Unit,
    onMarkEndgameCompleted: (String) -> Unit,
    onFetchExplorer: suspend (String, Boolean) -> Result<LichessExplorerResult>,
    onComputeSparringMove: suspend (String, SparringStrength) -> String?,
    onComputeHintMove: suspend (String) -> String?,
    onOpenInAnalyzer: (title: String, initialFen: String, uciMoves: List<String>, orientationWhite: Boolean) -> Unit
) {
    var activeCategory by rememberSaveable { mutableStateOf(StudyCategory.OPENINGS) }
    var activeRoute by remember { mutableStateOf<StudyRoute>(StudyRoute.Catalog) }

    // Filter state
    var openingSearch by rememberSaveable { mutableStateOf("") }
    var openingSideFilter by rememberSaveable { mutableStateOf("ALL") } // ALL, WHITE, BLACK
    var strategyTopicFilter by rememberSaveable { mutableStateOf("All") }
    var tacticMotifFilter by rememberSaveable { mutableStateOf("All") }

    BackHandler(enabled = activeRoute != StudyRoute.Catalog) {
        activeRoute = StudyRoute.Catalog
    }

    when (val route = activeRoute) {
        is StudyRoute.Opening -> {
            OpeningStudioView(
                opening = route.line,
                boardTheme = state.settings.boardTheme,
                soundEnabled = state.settings.soundEnabled,
                isOnline = state.isOnline,
                isDrilled = route.line.id in state.studyProgress.drilledOpenings,
                onBack = { activeRoute = StudyRoute.Catalog },
                onMarkStudied = onMarkOpeningStudied,
                onMarkDrilled = onMarkOpeningDrilled,
                onFetchExplorer = onFetchExplorer,
                onOpenInAnalyzer = onOpenInAnalyzer,
                onSparFromPosition = { title, subtitle, fen, isWhite, plans ->
                    activeRoute = StudyRoute.Sparring(
                        SparringConfig(
                            title = title,
                            subtitle = subtitle,
                            initialFen = fen,
                            playerIsWhite = isWhite,
                            keyIdea = "Play out this opening position against Stockfish 19 and apply your thematic plans.",
                            checklist = plans
                        )
                    )
                }
            )
            return
        }

        is StudyRoute.Strategy -> {
            StrategyStudioView(
                lesson = route.lesson,
                boardTheme = state.settings.boardTheme,
                soundEnabled = state.settings.soundEnabled,
                isCompleted = route.lesson.id in state.studyProgress.completedStrategies,
                onBack = { activeRoute = StudyRoute.Catalog },
                onMarkCompleted = onMarkStrategyCompleted,
                onOpenInAnalyzer = onOpenInAnalyzer,
                onSparFromPosition = { title, subtitle, fen, isWhite, checklist ->
                    activeRoute = StudyRoute.Sparring(
                        SparringConfig(
                            title = title,
                            subtitle = subtitle,
                            initialFen = fen,
                            playerIsWhite = isWhite,
                            keyIdea = route.lesson.subtitle,
                            checklist = checklist
                        )
                    )
                }
            )
            return
        }

        is StudyRoute.Tactic -> {
            val allPuzzles = MasteryCurriculum.tacticPuzzles
            val currentIdx = allPuzzles.indexOfFirst { it.id == route.puzzle.id }
            val nextPuzzle = allPuzzles.drop(currentIdx + 1).firstOrNull { it.id !in state.studyProgress.solvedPuzzles }
                ?: allPuzzles.getOrNull(currentIdx + 1)
                ?: allPuzzles.firstOrNull { it.id != route.puzzle.id }

            TacticsTrainerView(
                puzzle = route.puzzle,
                boardTheme = state.settings.boardTheme,
                soundEnabled = state.settings.soundEnabled,
                currentStreak = state.studyProgress.currentTacticStreak,
                hasNextPuzzle = nextPuzzle != null,
                onBack = { activeRoute = StudyRoute.Catalog },
                onSolved = onRecordTacticSolved,
                onMistake = onRecordTacticMistake,
                onNextPuzzle = { if (nextPuzzle != null) activeRoute = StudyRoute.Tactic(nextPuzzle) },
                onOpenInAnalyzer = onOpenInAnalyzer
            )
            return
        }

        is StudyRoute.Sparring -> {
            SparringStudioView(
                config = route.config,
                boardTheme = state.settings.boardTheme,
                soundEnabled = state.settings.soundEnabled,
                activeEngineName = state.activeRunningEngineName,
                isCompleted = route.config.id != null && route.config.id in state.studyProgress.completedEndgames,
                onBack = { activeRoute = StudyRoute.Catalog },
                onComputeEngineMove = onComputeSparringMove,
                onComputeHintMove = onComputeHintMove,
                onMarkCompleted = onMarkEndgameCompleted,
                onOpenInAnalyzer = onOpenInAnalyzer
            )
            return
        }

        StudyRoute.Catalog -> Unit
    }

    // ---- Study Hub Catalog ----
    val openings = remember(openingSearch, openingSideFilter) {
        OpeningCurriculum.allOpenings.filter { op ->
            val sideOk = when (openingSideFilter) {
                "WHITE" -> op.side == OpeningSide.WHITE
                "BLACK" -> op.side == OpeningSide.BLACK
                else -> true
            }
            val q = openingSearch.trim().lowercase()
            val queryOk = q.isEmpty() ||
                op.name.lowercase().contains(q) ||
                op.variation.lowercase().contains(q) ||
                op.eco.lowercase().contains(q) ||
                op.summary.lowercase().contains(q)
            sideOk && queryOk
        }
    }

    val strategyTopics = remember { listOf("All") + MasteryCurriculum.strategyLessons.map { it.topic }.distinct() }
    val strategies = remember(strategyTopicFilter) {
        MasteryCurriculum.strategyLessons.filter { strategyTopicFilter == "All" || it.topic == strategyTopicFilter }
    }

    val tacticMotifs = remember { listOf("All") + MasteryCurriculum.tacticPuzzles.map { it.motif }.distinct() }
    val puzzles = remember(tacticMotifFilter) {
        MasteryCurriculum.tacticPuzzles.filter { tacticMotifFilter == "All" || it.motif == tacticMotifFilter }
    }

    Box(
        modifier = Modifier.fillMaxSize().background(ObsidianBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header + Mastery Progress Card
            item {
                StudyMasteryBanner(progress = state.studyProgress)
            }

            // 4-Category Segmented Switcher
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SlateSurface)
                        .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CategoryTabButton(
                        category = StudyCategory.OPENINGS,
                        icon = Icons.Default.MenuBook,
                        selected = activeCategory == StudyCategory.OPENINGS,
                        modifier = Modifier.weight(1f),
                        onClick = { activeCategory = StudyCategory.OPENINGS }
                    )
                    CategoryTabButton(
                        category = StudyCategory.STRATEGY,
                        icon = Icons.Default.Psychology,
                        selected = activeCategory == StudyCategory.STRATEGY,
                        modifier = Modifier.weight(1f),
                        onClick = { activeCategory = StudyCategory.STRATEGY }
                    )
                    CategoryTabButton(
                        category = StudyCategory.TACTICS,
                        icon = Icons.Default.Bolt,
                        selected = activeCategory == StudyCategory.TACTICS,
                        modifier = Modifier.weight(1f),
                        onClick = { activeCategory = StudyCategory.TACTICS }
                    )
                    CategoryTabButton(
                        category = StudyCategory.ENDGAMES,
                        icon = Icons.Default.EmojiEvents,
                        selected = activeCategory == StudyCategory.ENDGAMES,
                        modifier = Modifier.weight(1f),
                        onClick = { activeCategory = StudyCategory.ENDGAMES }
                    )
                }
            }

            when (activeCategory) {
                StudyCategory.OPENINGS -> {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = openingSearch,
                                onValueChange = { openingSearch = it },
                                placeholder = { Text("Search openings, defenses, ECO (e.g. Sicilian, B90, Caro)...", color = TextMuted, fontSize = 12.sp) },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary) },
                                trailingIcon = {
                                    if (openingSearch.isNotEmpty()) {
                                        IconButton(onClick = { openingSearch = "" }) {
                                            Icon(Icons.Default.Close, contentDescription = "Clear search", tint = TextSecondary)
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = EmeraldPrimary,
                                    unfocusedBorderColor = SlateBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    focusedContainerColor = SlateSurface,
                                    unfocusedContainerColor = SlateSurface
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("study_opening_search")
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterPill("All (${OpeningCurriculum.allOpenings.size})", openingSideFilter == "ALL") {
                                    openingSideFilter = "ALL"
                                }
                                FilterPill(
                                    "White Openings (${OpeningCurriculum.allOpenings.count { it.side == OpeningSide.WHITE }})",
                                    openingSideFilter == "WHITE"
                                ) { openingSideFilter = "WHITE" }
                                FilterPill(
                                    "Black Defenses (${OpeningCurriculum.allOpenings.count { it.side == OpeningSide.BLACK }})",
                                    openingSideFilter == "BLACK"
                                ) { openingSideFilter = "BLACK" }
                            }
                        }
                    }

                    items(openings, key = { it.id }) { opening ->
                        OpeningCatalogCard(
                            opening = opening,
                            studied = opening.id in state.studyProgress.studiedOpenings,
                            drilled = opening.id in state.studyProgress.drilledOpenings,
                            onClick = { activeRoute = StudyRoute.Opening(opening) }
                        )
                    }
                }

                StudyCategory.STRATEGY -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            strategyTopics.forEach { topic ->
                                FilterPill(topic, strategyTopicFilter == topic) { strategyTopicFilter = topic }
                            }
                        }
                    }

                    items(strategies, key = { it.id }) { lesson ->
                        StrategyCatalogCard(
                            lesson = lesson,
                            completed = lesson.id in state.studyProgress.completedStrategies,
                            onClick = { activeRoute = StudyRoute.Strategy(lesson) }
                        )
                    }
                }

                StudyCategory.TACTICS -> {
                    item {
                        val nextUnsolved = MasteryCurriculum.tacticPuzzles.firstOrNull { it.id !in state.studyProgress.solvedPuzzles }
                            ?: MasteryCurriculum.tacticPuzzles.first()
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { activeRoute = StudyRoute.Tactic(nextUnsolved) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = EmeraldOnPrimary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("study_next_unsolved_tactic")
                            ) {
                                Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Train Next Puzzle · ${nextUnsolved.motif} (${nextUnsolved.rating})",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                tacticMotifs.forEach { motif ->
                                    FilterPill(motif, tacticMotifFilter == motif) { tacticMotifFilter = motif }
                                }
                            }
                        }
                    }

                    items(puzzles, key = { it.id }) { puzzle ->
                        TacticCatalogCard(
                            puzzle = puzzle,
                            solved = puzzle.id in state.studyProgress.solvedPuzzles,
                            onClick = { activeRoute = StudyRoute.Tactic(puzzle) }
                        )
                    }
                }

                StudyCategory.ENDGAMES -> {
                    item {
                        // Quick Free-Spar card against Stockfish 19 from Starting Position
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = EmeraldContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, EmeraldPrimary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .clickable {
                                    activeRoute = StudyRoute.Sparring(
                                        SparringConfig(
                                            title = "Spar vs Stockfish",
                                            subtitle = "Full Game from Starting Position · Adjustable Elo",
                                            initialFen = STANDARD_START_FEN,
                                            playerIsWhite = true,
                                            keyIdea = "Pick any Elo from 800 Beginner up to Max Stockfish 19. Use Hint or open your game in the Stockfish Analyzer anytime!"
                                        )
                                    )
                                }
                                .testTag("study_free_spar_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)).background(EmeraldPrimary.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.SportsEsports, contentDescription = null, tint = EmeraldBright)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Play a Training Game vs Stockfish", color = EmeraldOnContainer, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Adjustable Elo (800 – Max) · Hints, Undo & Full Analyzer Handoff",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }

                    items(MasteryCurriculum.endgameDrills, key = { it.id }) { drill ->
                        EndgameCatalogCard(
                            drill = drill,
                            completed = drill.id in state.studyProgress.completedEndgames,
                            onClick = {
                                activeRoute = StudyRoute.Sparring(
                                    SparringConfig(
                                        id = drill.id,
                                        title = drill.title,
                                        subtitle = "${drill.category} · ${drill.difficulty}",
                                        initialFen = drill.fen,
                                        playerIsWhite = drill.playerIsWhite,
                                        goal = drill.goal,
                                        keyIdea = drill.keyIdea,
                                        checklist = drill.checklist
                                    )
                                )
                            }
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun StudyMasteryBanner(progress: StudyProgress) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SlateSurface,
        modifier = Modifier.fillMaxWidth().border(1.dp, SlateBorder, RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.School, contentDescription = null, tint = EmeraldBright, modifier = Modifier.size(20.dp))
                    Column {
                        Text("Chess Study Hub", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("Offline-first openings, strategy, tactics & endgames", color = TextSecondary, fontSize = 11.sp)
                    }
                }
                if (progress.bestTacticStreak > 0) {
                    Surface(shape = RoundedCornerShape(8.dp), color = AmberWarningBg) {
                        Text(
                            text = "Best Streak ${progress.bestTacticStreak}",
                            color = AmberWarning,
                            fontFamily = JetBrainsMono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MasteryMetricChip(
                    label = "Drilled",
                    value = "${progress.drilledOpenings.size}/${OpeningCurriculum.allOpenings.size}",
                    accent = EmeraldBright,
                    modifier = Modifier.weight(1f)
                )
                MasteryMetricChip(
                    label = "Strategy",
                    value = "${progress.completedStrategies.size}/${MasteryCurriculum.strategyLessons.size}",
                    accent = SkySecondary,
                    modifier = Modifier.weight(1f)
                )
                MasteryMetricChip(
                    label = "Puzzles",
                    value = "${progress.solvedPuzzles.size}/${MasteryCurriculum.tacticPuzzles.size}",
                    accent = AmberWarning,
                    modifier = Modifier.weight(1f)
                )
                MasteryMetricChip(
                    label = "Endgames",
                    value = "${progress.completedEndgames.size}/${MasteryCurriculum.endgameDrills.size}",
                    accent = EmeraldBright,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MasteryMetricChip(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(SlateSurfaceDeep)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = accent, fontFamily = JetBrainsMono, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(label, color = TextMuted, fontSize = 10.sp)
    }
}

@Composable
private fun CategoryTabButton(
    category: StudyCategory,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) EmeraldContainer else Color.Transparent)
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) EmeraldPrimary.copy(alpha = 0.5f) else Color.Transparent,
                shape = RoundedCornerShape(9.dp)
            )
            .clickable { onClick() }
            .padding(vertical = 6.dp, horizontal = 4.dp)
            .testTag("study_tab_${category.name.lowercase()}")
    ) {
        Icon(icon, contentDescription = category.label, tint = if (selected) EmeraldBright else TextSecondary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(2.dp))
        Text(
            text = category.label,
            color = if (selected) EmeraldOnContainer else TextSecondary,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) EmeraldContainer else SlateSurface)
            .border(1.dp, if (selected) EmeraldPrimary.copy(alpha = 0.5f) else SlateBorder, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            color = if (selected) EmeraldOnContainer else TextSecondary,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun OpeningCatalogCard(
    opening: OpeningLine,
    studied: Boolean,
    drilled: Boolean,
    onClick: () -> Unit
) {
    val sanPreview = remember(opening.id) {
        val sans = PgnCodec.uciPvToSan(STANDARD_START_FEN, opening.uciMoves, 8)
        sans.chunked(2).mapIndexed { i, pair ->
            if (pair.size == 2) "${i + 1}.${pair[0]} ${pair[1]}" else "${i + 1}.${pair[0]}"
        }.joinToString(" ")
    }
    Surface(
        shape = RoundedCornerShape(13.dp),
        color = SlateSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, if (drilled) EmeraldPrimary.copy(alpha = 0.4f) else SlateBorder, RoundedCornerShape(13.dp))
            .clickable { onClick() }
            .testTag("opening_card_${opening.id}")
    ) {
        Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (opening.side == OpeningSide.WHITE) Color(0xFFF1F5F9) else Color(0xFF334155))
                            .border(1.dp, SlateBorder, CircleShape)
                    )
                    Text(
                        text = opening.eco,
                        color = EmeraldBright,
                        fontFamily = JetBrainsMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${opening.side.label} · ${opening.difficulty}",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
                when {
                    drilled -> Text("DRILLED ✓", color = EmeraldBright, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    studied -> Text("STUDIED", color = SkySecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    else -> Text("${opening.uciMoves.size} plies", color = TextMuted, fontFamily = JetBrainsMono, fontSize = 10.sp)
                }
            }
            Text(
                text = "${opening.name} — ${opening.variation}",
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = sanPreview,
                color = EmeraldOnContainer.copy(alpha = 0.85f),
                fontFamily = JetBrainsMono,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = opening.summary,
                color = TextSecondary,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
private fun StrategyCatalogCard(
    lesson: StrategyLesson,
    completed: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(13.dp),
        color = SlateSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, if (completed) EmeraldPrimary.copy(alpha = 0.4f) else SlateBorder, RoundedCornerShape(13.dp))
            .clickable { onClick() }
            .testTag("strategy_card_${lesson.id}")
    ) {
        Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(lesson.topic.uppercase(), color = SkySecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                if (completed) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Completed", tint = EmeraldBright, modifier = Modifier.size(16.dp))
                } else {
                    Text("${lesson.demonstrationUci.size} moves", color = TextMuted, fontFamily = JetBrainsMono, fontSize = 10.sp)
                }
            }
            Text(lesson.title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(lesson.subtitle, color = TextSecondary, fontSize = 12.sp, lineHeight = 17.sp)
        }
    }
}

@Composable
private fun TacticCatalogCard(
    puzzle: TacticPuzzle,
    solved: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(13.dp),
        color = SlateSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, if (solved) EmeraldPrimary.copy(alpha = 0.4f) else SlateBorder, RoundedCornerShape(13.dp))
            .clickable { onClick() }
            .testTag("tactic_card_${puzzle.id}")
    ) {
        Row(
            modifier = Modifier.padding(13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (solved) EmeraldContainer else SlateSurfaceHigh),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = puzzle.rating.toString(),
                    color = if (solved) EmeraldBright else AmberWarning,
                    fontFamily = JetBrainsMono,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(puzzle.motif.uppercase(), color = AmberWarning, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                Text(puzzle.title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "${(puzzle.solutionUci.size + 1) / 2} move${if (puzzle.solutionUci.size <= 1) "" else "s"} to find",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
            if (solved) {
                Icon(Icons.Default.CheckCircle, contentDescription = "Solved", tint = EmeraldBright, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun EndgameCatalogCard(
    drill: EndgameDrill,
    completed: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(13.dp),
        color = SlateSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, if (completed) EmeraldPrimary.copy(alpha = 0.4f) else SlateBorder, RoundedCornerShape(13.dp))
            .clickable { onClick() }
            .testTag("endgame_card_${drill.id}")
    ) {
        Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = drill.goal.label.uppercase(),
                        color = if (drill.goal == EndgameGoal.WIN) EmeraldBright else SkySecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (drill.goal == EndgameGoal.WIN) EmeraldContainer else SlateSurfaceHigh)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                    Text("${drill.category} · ${drill.difficulty}", color = TextSecondary, fontSize = 11.sp)
                }
                if (completed) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Completed", tint = EmeraldBright, modifier = Modifier.size(16.dp))
                }
            }
            Text(drill.title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(drill.keyIdea, color = TextSecondary, fontSize = 12.sp, lineHeight = 17.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}
