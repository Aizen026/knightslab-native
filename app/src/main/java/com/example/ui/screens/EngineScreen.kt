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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BoardThemeId
import com.example.model.EngineDownloadProgress
import com.example.model.EngineModelTier
import com.example.model.EngineSettings
import com.example.model.InstalledStockfishBundle
import com.example.model.PowerMode
import com.example.model.StockfishReleaseInfo
import com.example.model.UpdateCadence
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningBg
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
import com.example.ui.theme.SlateSurfaceDeep
import com.example.ui.theme.SlateSurfaceHigh
import com.example.ui.theme.SlateSurfaceHigher
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.KnightLabUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EngineScreen(
    state: KnightLabUiState,
    onUpdateSettings: ((EngineSettings) -> EngineSettings) -> Unit,
    onSwitchTier: (EngineModelTier) -> Unit,
    onDownloadStockfish: (EngineModelTier) -> Unit,
    onCancelDownload: () -> Unit,
    onDeleteStockfishBundle: (EngineModelTier) -> Unit,
    onCheckGitHub: () -> Unit,
    onClearCache: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showFullWarningDialog by remember { mutableStateOf(false) }
    var expandedReleaseTag by remember { mutableStateOf<String?>(null) }

    val settings = state.settings
    val device = state.deviceProfile
    val isLowEnd = device?.isLowEnd == true || settings.powerMode == PowerMode.ECO

    val liteBundle = state.installedBundles[EngineModelTier.LITE]
    val fullBundle = state.installedBundles[EngineModelTier.FULL]
    val liteUpdateTag = state.availableUpdates[EngineModelTier.LITE]
    val fullUpdateTag = state.availableUpdates[EngineModelTier.FULL]
    val activeDownload = state.downloadProgress

    if (showFullWarningDialog) {
        FullStockfishWarningDialog(
            isAlreadyDownloaded = fullBundle != null,
            isLowEnd = isLowEnd,
            deviceSummary = device?.summaryText(),
            onConfirm = {
                showFullWarningDialog = false
                onSwitchTier(EngineModelTier.FULL)
            },
            onDismiss = { showFullWarningDialog = false }
        )
    }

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
                    text = "Chess Engines & Settings",
                    color = TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Swap freely between Stockfish 19 Lite, Full 95 MB Chess.com-configured Stockfish 19 NNUE, and the built-in KnightLab Native engine — with automatic open-source GitHub updates.",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            }

            // 1. Engine Selector & Model Tiers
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Memory, contentDescription = null, tint = EmeraldBright, modifier = Modifier.size(18.dp))
                        Text("Swap Chess Engine", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }
                    Text(
                        text = settings.engineTier.shortName,
                        fontFamily = JetBrainsMono,
                        color = EmeraldBright,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (device != null) {
                    Text(
                        text = "Device: ${device.summaryText()}",
                        color = TextSecondary,
                        fontFamily = JetBrainsMono,
                        fontSize = 11.sp
                    )
                }

                // Low-End Hardware Warning Banner (matches original KnightLab advisory)
                if (isLowEnd) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(AmberWarningBg)
                            .border(1.dp, AmberWarning.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Default.WarningAmber, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Low-End / Eco Hardware Advisory: Your device has <=4 GB RAM, <=4 CPU cores, or Eco mode active. Stockfish 19 Lite (~2 MB) or Built-In Native is strongly recommended — the 95 MB Full NNUE build may cause high memory pressure, battery drain, or browser-worker OOM reloads.",
                            color = Color(0xFFFDE68A),
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }

                // Live Download Progress Card if any Stockfish download is running
                if (activeDownload != null) {
                    DownloadProgressBanner(
                        progress = activeDownload,
                        onCancel = onCancelDownload
                    )
                }

                if (state.engineLoadingMessage != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(SlateSurfaceHigh)
                            .border(1.dp, EmeraldPrimary.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = EmeraldBright)
                        Text(state.engineLoadingMessage, color = TextPrimary, fontSize = 12.sp)
                    }
                }

                // Engine 1: Stockfish 19 Lite (NNUE WASM)
                EngineSelectionCard(
                    title = "Stockfish 19 Lite (NNUE)",
                    subtitle = "Official open-source Stockfish 19 WASM · Recommended for Android",
                    specs = "~2 MB Download · ~45 MB RAM · SFNNv16 Lite NNUE · Offline Cached",
                    description = "Fast, grandmaster-strength Stockfish 19 running locally offline inside Android's sandboxed WebAssembly worker. Auto-updates from GitHub when new Stockfish releases ship.",
                    isActive = settings.engineTier == EngineModelTier.LITE,
                    installedBundle = liteBundle,
                    availableUpdateTag = liteUpdateTag,
                    isDownloading = activeDownload?.tier == EngineModelTier.LITE,
                    warningBadges = emptyList(),
                    warningNote = null,
                    primaryButtonLabel = when {
                        activeDownload?.tier == EngineModelTier.LITE -> "Downloading Stockfish 19 Lite..."
                        settings.engineTier == EngineModelTier.LITE && liteBundle != null -> "Active · Stockfish 19 Lite (${liteBundle.tagName})"
                        liteBundle != null -> "Swap to Stockfish 19 Lite"
                        else -> "Download & Use Stockfish 19 Lite (~2 MB)"
                    },
                    onSelect = { onSwitchTier(EngineModelTier.LITE) },
                    onUpdate = { onDownloadStockfish(EngineModelTier.LITE) },
                    onDeleteBundle = if (liteBundle != null) ({ onDeleteStockfishBundle(EngineModelTier.LITE) }) else null,
                    testTag = "btn_tier_lite"
                )

                // Engine 2: Stockfish 19 Full (~95 MB · Chess.com Configured) with Warning Labels!
                EngineSelectionCard(
                    title = "Stockfish 19 Full (95 MB · Chess.com Configured)",
                    subtitle = "Maximum GM-strength Full NNUE · Depth 18 Review / Depth 20 Live",
                    specs = "~95–99 MB Full NNUE · MultiPV 3 · 64 MB Hash · ~180–240 MB RAM",
                    description = "Full open-source Stockfish 19 NNUE neural network configured with Chess.com Game Review presets (Depth 18 review, Depth 20 live search, 3 MultiPV lines, 64 MB hash). Cached locally for offline study once downloaded.",
                    isActive = settings.engineTier == EngineModelTier.FULL,
                    installedBundle = fullBundle,
                    availableUpdateTag = fullUpdateTag,
                    isDownloading = activeDownload?.tier == EngineModelTier.FULL,
                    warningBadges = listOf(
                        "~95 MB Download",
                        "High RAM (~200+ MB)",
                        "Heavy Battery / Heat",
                        "Not for <=4GB RAM"
                    ),
                    warningNote = "Warning: Full 95 MB NNUE loads a large WebAssembly neural network into memory. On budget or <=4 GB RAM phones, initial load takes 5–15 seconds and Android may kill the worker if memory runs low.",
                    primaryButtonLabel = when {
                        activeDownload?.tier == EngineModelTier.FULL -> "Downloading 95 MB Full Stockfish..."
                        settings.engineTier == EngineModelTier.FULL && fullBundle != null -> "Active · 95 MB Chess.com Full (${fullBundle.tagName})"
                        fullBundle != null -> "Swap to 95 MB Full Stockfish"
                        else -> "Download & Enable 95 MB Full Stockfish"
                    },
                    onSelect = {
                        // Always show the explicit 95 MB warning dialog before downloading or on low-end hardware
                        if (fullBundle == null || isLowEnd) {
                            showFullWarningDialog = true
                        } else {
                            onSwitchTier(EngineModelTier.FULL)
                        }
                    },
                    onUpdate = { onDownloadStockfish(EngineModelTier.FULL) },
                    onDeleteBundle = if (fullBundle != null) ({ onDeleteStockfishBundle(EngineModelTier.FULL) }) else null,
                    testTag = "btn_tier_full"
                )

                // Engine 3: KnightLab Native PeSTO (Built-in 0 MB Offline)
                EngineSelectionCard(
                    title = "KnightLab Built-In Native (PeSTO)",
                    subtitle = "Zero-download pure-Kotlin engine · Instant offline fallback",
                    specs = "0 MB Download · <15 MB RAM · MultiPV 1–3 · Optional Cloud NNUE Boost",
                    description = "Ultra-lightweight pure-Kotlin tapered alpha-beta engine built straight into the APK. Starts in 0 ms with minimal battery usage and pairs with Lichess Cloud Stockfish NNUE when online.",
                    isActive = settings.engineTier == EngineModelTier.NATIVE,
                    installedBundle = null,
                    availableUpdateTag = null,
                    isDownloading = false,
                    warningBadges = emptyList(),
                    warningNote = null,
                    primaryButtonLabel = if (settings.engineTier == EngineModelTier.NATIVE) {
                        "Active · Built-In Native"
                    } else {
                        "Swap to Built-In Native (0 MB)"
                    },
                    onSelect = { onSwitchTier(EngineModelTier.NATIVE) },
                    onUpdate = null,
                    onDeleteBundle = null,
                    testTag = "btn_tier_native"
                )
            }

            // 2. Open-Source GitHub Stockfish Auto-Updater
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
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = state.activeRunningEngineName,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Last GitHub check: ${formatDateLabel(state.updateState.lastCheckedAt)}",
                            color = TextSecondary,
                            fontFamily = JetBrainsMono,
                            fontSize = 11.sp
                        )
                    }
                    Button(
                        onClick = onCheckGitHub,
                        enabled = !state.checkingGitHub,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = EmeraldOnPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 44.dp).testTag("btn_check_github")
                    ) {
                        if (state.checkingGitHub) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = EmeraldOnPrimary)
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (state.checkingGitHub) "Checking..." else "Check GitHub",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                HorizontalDivider(color = SlateBorder)

                // Auto-update toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Auto-Update to Latest Stockfish (GitHub)",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Automatically download and activate newer Stockfish releases from official open-source GitHub repositories.",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = settings.autoUpdateStockfish,
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(autoUpdateStockfish = enabled) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = EmeraldOnPrimary,
                            checkedTrackColor = EmeraldPrimary,
                            uncheckedTrackColor = SlateSurfaceHigher
                        ),
                        modifier = Modifier.testTag("switch_auto_update_stockfish")
                    )
                }

                // Auto-check cadence
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("GitHub Release Check Frequency", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ObsidianBackground)
                            .border(1.dp, SlateBorder, RoundedCornerShape(10.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        UpdateCadence.entries.forEach { cadence ->
                            val selected = settings.updateCadence == cadence
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 38.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) SlateSurfaceHigher else Color.Transparent)
                                    .clickable { onUpdateSettings { it.copy(updateCadence = cadence) } },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = cadence.label,
                                    color = if (selected) TextPrimary else TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                state.engineStatusMessage?.let { msg ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(EmeraldContainer)
                            .border(1.dp, EmeraldPrimary.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldBright, modifier = Modifier.size(16.dp))
                        Text(msg, color = EmeraldOnContainer, fontSize = 12.sp)
                    }
                }
                state.engineError?.let { err ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(CrimsonErrorBg)
                            .border(1.dp, CrimsonError.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Text(err, color = Color(0xFFFECACA), fontSize = 12.sp)
                    }
                }

                if (state.updateState.upstreamReleases.isNotEmpty()) {
                    ReleaseSectionCard(
                        repoTitle = "official-stockfish/Stockfish",
                        repoUrl = "https://github.com/official-stockfish/Stockfish/releases",
                        releases = state.updateState.upstreamReleases.take(3),
                        expandedTag = expandedReleaseTag,
                        onToggleExpand = { tag -> expandedReleaseTag = if (expandedReleaseTag == tag) null else tag },
                        onOpenUrl = { url ->
                            try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (_: Exception) {}
                        }
                    )
                }
                if (state.updateState.wasmReleases.isNotEmpty()) {
                    ReleaseSectionCard(
                        repoTitle = "nmrugg/stockfish.js (Auto-Update Source)",
                        repoUrl = "https://github.com/nmrugg/stockfish.js/releases",
                        releases = state.updateState.wasmReleases.take(3),
                        expandedTag = expandedReleaseTag,
                        onToggleExpand = { tag -> expandedReleaseTag = if (expandedReleaseTag == tag) null else tag },
                        onOpenUrl = { url ->
                            try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (_: Exception) {}
                        }
                    )
                }
            }

            // 3. Performance & UCI Parameters
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SlateSurface)
                    .border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.BatteryChargingFull, contentDescription = null, tint = EmeraldBright, modifier = Modifier.size(18.dp))
                        Text("Performance & UCI Parameters", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${state.cachedPositionCount} cached",
                            fontFamily = JetBrainsMono,
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                        if (state.cachedPositionCount > 0) {
                            TextButton(
                                onClick = onClearCache,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Clear cache", modifier = Modifier.size(14.dp), tint = TextSecondary)
                                Spacer(Modifier.width(2.dp))
                                Text("Clear", fontSize = 11.sp, color = TextSecondary)
                            }
                        }
                    }
                }

                // Android Performance Profile Presets
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Android Performance Profile", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianBackground)
                            .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PowerMode.entries.forEach { mode ->
                            val selected = settings.powerMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) SlateSurfaceHigher else Color.Transparent)
                                    .clickable {
                                        onUpdateSettings {
                                            when (mode) {
                                                PowerMode.ECO -> it.copy(powerMode = mode, targetDepth = 12, multiPV = 1, hashMb = 16)
                                                PowerMode.BALANCED -> it.copy(powerMode = mode, targetDepth = 16, multiPV = 2, hashMb = 32)
                                                PowerMode.DEEP -> it.copy(powerMode = mode, targetDepth = 20, multiPV = 3, hashMb = 64)
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.label,
                                    color = if (selected) TextPrimary else TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Text(
                        text = "Evaluated moves are cached automatically in memory (up to 400 positions) so stepping forward or backward uses zero CPU. Engine auto-pauses when switching Android apps.",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }

                HorizontalDivider(color = SlateBorder)

                // Target Depth Slider
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Target Search Depth", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text(
                            text = "Depth ${settings.targetDepth}",
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.SemiBold,
                            color = EmeraldBright,
                            fontSize = 13.sp
                        )
                    }
                    Slider(
                        value = settings.targetDepth.toFloat(),
                        onValueChange = { v -> onUpdateSettings { it.copy(targetDepth = v.roundToInt()) } },
                        valueRange = 10f..22f,
                        steps = 11,
                        colors = SliderDefaults.colors(
                            thumbColor = EmeraldPrimary,
                            activeTrackColor = EmeraldPrimary,
                            inactiveTrackColor = SlateSurfaceHigher
                        )
                    )
                }

                // MultiPV selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Principal Variations (MultiPV)", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ObsidianBackground)
                            .border(1.dp, SlateBorder, RoundedCornerShape(10.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(1, 2, 3).forEach { pv ->
                            val selected = settings.multiPV == pv
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) SlateSurfaceHigher else Color.Transparent)
                                    .clickable { onUpdateSettings { it.copy(multiPV = pv) } },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$pv ${if (pv == 1) "Line" else "Lines"}",
                                    fontFamily = JetBrainsMono,
                                    color = if (selected) TextPrimary else TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                // Hash Size selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Transposition Hash Memory", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ObsidianBackground)
                            .border(1.dp, SlateBorder, RoundedCornerShape(10.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(16, 32, 64).forEach { mb ->
                            val selected = settings.hashMb == mb
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) SlateSurfaceHigher else Color.Transparent)
                                    .clickable { onUpdateSettings { it.copy(hashMb = mb) } },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$mb MB",
                                    fontFamily = JetBrainsMono,
                                    color = if (selected) TextPrimary else TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                // Board Surface Theme Picker
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Board Surface", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BoardThemeId.entries.forEach { themeId ->
                            val selected = settings.boardTheme == themeId
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) SlateSurfaceHigh else ObsidianBackground)
                                    .border(
                                        1.dp,
                                        if (selected) EmeraldPrimary.copy(alpha = 0.65f) else SlateBorder,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onUpdateSettings { it.copy(boardTheme = themeId) } }
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Brush.linearGradient(listOf(themeId.light, themeId.dark)))
                                        .border(0.5.dp, SlateBorderStrong, RoundedCornerShape(3.dp))
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = themeId.shortLabel,
                                    color = if (selected) TextPrimary else TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = SlateBorder)

                // Audio, Arrows, and Cloud NNUE toggles
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onUpdateSettings { it.copy(soundEnabled = !it.soundEnabled) } },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 44.dp).testTag("btn_toggle_sound")
                    ) {
                        Icon(
                            imageVector = if (settings.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = null,
                            tint = if (settings.soundEnabled) EmeraldBright else TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Board Audio: ${if (settings.soundEnabled) "On" else "Muted"}", fontSize = 12.sp, color = TextPrimary)
                    }

                    OutlinedButton(
                        onClick = { onUpdateSettings { it.copy(showArrows = !it.showArrows) } },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 44.dp).testTag("btn_toggle_arrows")
                    ) {
                        Text("Best-Move Arrows: ${if (settings.showArrows) "Visible" else "Hidden"}", fontSize = 12.sp, color = TextPrimary)
                    }

                    OutlinedButton(
                        onClick = { onUpdateSettings { it.copy(cloudStockfishBoost = !it.cloudStockfishBoost) } },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 44.dp).testTag("btn_toggle_cloud_nnue")
                    ) {
                        Icon(
                            Icons.Default.Cloud,
                            contentDescription = null,
                            tint = if (settings.cloudStockfishBoost) EmeraldBright else TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Cloud Boost (Native): ${if (settings.cloudStockfishBoost) "On" else "Off"}", fontSize = 12.sp, color = TextPrimary)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
fun FullStockfishWarningDialog(
    isAlreadyDownloaded: Boolean,
    isLowEnd: Boolean,
    deviceSummary: String?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = AmberWarning)
                Text(
                    text = if (isAlreadyDownloaded) "Enable 95 MB Full Stockfish?" else "Download 95 MB Full Stockfish?",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Stockfish 19 Full (Chess.com Configured) downloads the complete ~95–99 MB NNUE neural network from open-source GitHub and configures Depth 18 Review, Depth 20 Live, MultiPV 3, and 64 MB Hash.",
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(AmberWarningBg)
                        .border(1.dp, AmberWarning.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Hardware & Battery Warnings",
                        color = AmberWarning,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "• Uses ~180–240 MB RAM while active\n• Higher CPU heat & battery draw than Lite\n• Not recommended on <=4 GB RAM devices (Android may terminate the WASM worker if memory runs low)",
                        color = Color(0xFFFDE68A),
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                    if (isLowEnd && !deviceSummary.isNullOrBlank()) {
                        Text(
                            text = "Detected: $deviceSummary",
                            color = Color(0xFFFDE68A),
                            fontFamily = JetBrainsMono,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = AmberWarningBg, contentColor = Color(0xFFFDE68A)),
                modifier = Modifier.testTag("btn_confirm_full_95mb")
            ) {
                Text(if (isAlreadyDownloaded) "Enable 95 MB Anyway" else "Download 95 MB Anyway")
            }
        },
        dismissButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = EmeraldOnPrimary)
            ) {
                Text("Keep Lite (Recommended)")
            }
        }
    )
}

@Composable
private fun DownloadProgressBanner(
    progress: EngineDownloadProgress,
    onCancel: () -> Unit
) {
    val pct = (progress.fraction * 100f).roundToInt()
    val dlMb = progress.bytesDownloaded / (1024.0 * 1024.0)
    val totalMb = progress.totalBytes / (1024.0 * 1024.0)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SlateSurfaceHigh)
            .border(1.dp, EmeraldPrimary.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Downloading ${progress.tier.shortName} (${progress.tagName})",
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = String.format(
                        Locale.US,
                        "%s · %.1f MB / %.1f MB (%d%%)",
                        progress.fileName,
                        dlMb,
                        totalMb,
                        pct
                    ),
                    color = EmeraldBright,
                    fontFamily = JetBrainsMono,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onCancel,
                modifier = Modifier.size(36.dp).testTag("btn_cancel_download")
            ) {
                Icon(Icons.Default.Close, contentDescription = "Cancel download", tint = TextSecondary, modifier = Modifier.size(18.dp))
            }
        }
        LinearProgressIndicator(
            progress = { progress.fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(99.dp)),
            color = EmeraldPrimary,
            trackColor = ObsidianBackground
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EngineSelectionCard(
    title: String,
    subtitle: String,
    specs: String,
    description: String,
    isActive: Boolean,
    installedBundle: InstalledStockfishBundle?,
    availableUpdateTag: String?,
    isDownloading: Boolean,
    warningBadges: List<String>,
    warningNote: String?,
    primaryButtonLabel: String,
    onSelect: () -> Unit,
    onUpdate: (() -> Unit)?,
    onDeleteBundle: (() -> Unit)?,
    testTag: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isActive) Color(0xFF1D242E) else ObsidianBackground)
            .border(
                1.dp,
                when {
                    isActive -> EmeraldPrimary.copy(alpha = 0.6f)
                    warningBadges.isNotEmpty() -> AmberWarning.copy(alpha = 0.35f)
                    else -> SlateBorder
                },
                RoundedCornerShape(14.dp)
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(subtitle, color = TextSecondary, fontSize = 12.sp)
            }
            if (isActive) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Active", tint = EmeraldBright, modifier = Modifier.size(15.dp))
                    Text("Active", color = EmeraldBright, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            } else if (installedBundle != null) {
                Text(
                    text = "Cached · ${formatMb(installedBundle.totalBytes)}",
                    fontFamily = JetBrainsMono,
                    color = EmeraldOnContainer,
                    fontSize = 10.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(EmeraldContainer)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        // Warning badges for 95MB Full Chess.com Stockfish
        if (warningBadges.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                warningBadges.forEach { badge ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(AmberWarningBg)
                            .border(1.dp, AmberWarning.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.WarningAmber, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(11.dp))
                        Text(badge, color = Color(0xFFFDE68A), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Text(specs, fontFamily = JetBrainsMono, color = Color(0xFFCBD5E1), fontSize = 11.sp)
        Text(description, color = TextSecondary, fontSize = 12.sp, lineHeight = 17.sp)

        if (!warningNote.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x18F59E0B))
                    .border(1.dp, AmberWarning.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(14.dp))
                Text(warningNote, color = Color(0xFFFDE68A), fontSize = 11.sp, lineHeight = 15.sp)
            }
        }

        if (installedBundle != null) {
            Text(
                text = "Installed: ${installedBundle.tagName} (${formatMb(installedBundle.totalBytes)} offline cache)",
                fontFamily = JetBrainsMono,
                color = EmeraldBright,
                fontSize = 11.sp
            )
        }

        // Action row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onSelect,
                enabled = (!isActive || installedBundle == null) && !isDownloading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (warningBadges.isNotEmpty() && !isActive) Color(0xFFD97706) else EmeraldPrimary,
                    contentColor = if (warningBadges.isNotEmpty() && !isActive) Color(0xFF0B110E) else EmeraldOnPrimary,
                    disabledContainerColor = EmeraldContainer,
                    disabledContentColor = EmeraldOnContainer
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .testTag(testTag)
            ) {
                if (installedBundle == null && warningBadges.isNotEmpty()) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(primaryButtonLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            if (availableUpdateTag != null && onUpdate != null && !isDownloading) {
                OutlinedButton(
                    onClick = onUpdate,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = EmeraldBright, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Update $availableUpdateTag", fontSize = 11.sp, color = EmeraldBright)
                }
            }

            if (onDeleteBundle != null && !isDownloading) {
                OutlinedButton(
                    onClick = onDeleteBundle,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete cached engine", tint = Color(0xFFFCA5A5), modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun ReleaseSectionCard(
    repoTitle: String,
    repoUrl: String,
    releases: List<StockfishReleaseInfo>,
    expandedTag: String?,
    onToggleExpand: (String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianBackground)
            .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(repoTitle, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.clickable { onOpenUrl(repoUrl) }
            ) {
                Text("GitHub", color = EmeraldBright, fontSize = 12.sp)
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = EmeraldBright, modifier = Modifier.size(13.dp))
            }
        }

        releases.forEachIndexed { idx, rel ->
            if (idx > 0) HorizontalDivider(color = SlateBorder.copy(alpha = 0.5f))
            val expandKey = "${rel.repo}-${rel.tagName}"
            val expanded = expandedTag == expandKey
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = rel.name,
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenUrl(rel.htmlUrl) }
                    )
                    Text(
                        text = rel.publishedAt.take(10),
                        fontFamily = JetBrainsMono,
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
                if (rel.body.isNotBlank()) {
                    Text(
                        text = if (expanded) "Hide Notes" else "Release Notes",
                        color = EmeraldBright,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .clickable { onToggleExpand(expandKey) }
                            .padding(vertical = 2.dp)
                    )
                    if (expanded) {
                        Text(
                            text = rel.body.take(700),
                            color = TextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(SlateSurfaceDeep)
                                .padding(8.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun formatDateLabel(ms: Long?): String {
    if (ms == null) return "Not checked yet"
    return SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(ms))
}

private fun formatMb(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 10.0) String.format(Locale.US, "%.0f MB", mb)
    else String.format(Locale.US, "%.1f MB", mb)
}
