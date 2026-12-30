package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.network.WifiMonitor
import com.example.rankings.RankTier
import com.example.rankings.RankingEntry
import com.example.rankings.RankingRepository
import com.example.rankings.RankingsUiState
import com.example.rankings.RankingsViewModel
import com.example.rankings.attemptSilentGoogleSignIn
import com.example.rankings.formatRankTime
import com.example.rankings.launchInteractiveGoogleSignIn
import com.example.rankings.signOutGoogle
import com.example.rankings.sortedByRank
import com.example.ui.theme.LocalGamePalette
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

@Composable
fun RankingsScreen(
    wifiMonitor: WifiMonitor,
    rankingRepository: RankingRepository,
    highestLevel: Int,
    levelsCompleted: Int,
    totalStars: Int,
    bestTimeSeconds: Int,
    totalTimeSeconds: Int,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalGamePalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val isWifiConnected by wifiMonitor.isWifiConnected.collectAsStateWithLifecycle()
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isSigningIn by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    // Attempt silent Google sign-in only when Wi-Fi is connected
    LaunchedEffect(isWifiConnected) {
        if (isWifiConnected && currentUser == null) {
            attemptSilentGoogleSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {}
            )
        }
    }

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("rankings_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = palette.primaryText
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.rankings),
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.primaryText
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                        contentDescription = null,
                        tint = if (isWifiConnected) palette.success else palette.error,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (isWifiConnected) "Wi-Fi Connected · Live" else stringResource(R.string.no_wifi),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isWifiConnected) palette.success else palette.error
                    )
                }
            }
            if (isWifiConnected && currentUser != null) {
                IconButton(
                    onClick = {
                        signOutGoogle(credentialManager, scope) {
                            currentUser = null
                            onShowMessage("Signed out of rankings.")
                        }
                    },
                    modifier = Modifier.testTag("rankings_signout_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = "Sign out",
                        tint = palette.secondaryText
                    )
                }
            }
        }

        // 1. STRICT WI-FI GATE: Never display rankings without Wi-Fi
        if (!isWifiConnected) {
            NoWifiState(
                onRetry = {
                    val ok = wifiMonitor.refresh()
                    if (!ok) {
                        onShowMessage("No Wi-Fi detected. Please connect to Wi-Fi.")
                    }
                },
                onOpenWifiSettings = {
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
                    }
                }
            )
            return@Column
        }

        // 2. Google Sign-In Gate when Wi-Fi is connected
        val signedInUser = currentUser
        if (signedInUser == null) {
            SignInForRankingsCard(
                isSigningIn = isSigningIn,
                onSignIn = {
                    isSigningIn = true
                    launchInteractiveGoogleSignIn(
                        context = context,
                        credentialManager = credentialManager,
                        scope = scope,
                        onSuccess = {
                            isSigningIn = false
                            currentUser = Firebase.auth.currentUser
                        },
                        onError = { msg ->
                            isSigningIn = false
                            onShowMessage(msg)
                        },
                        onCancelled = {
                            isSigningIn = false
                        }
                    )
                }
            )
            return@Column
        }

        // 3. Authenticated Live Rankings keyed by user UID
        val uid = signedInUser.uid
        androidx.compose.runtime.key(uid) {
            val rankVm: RankingsViewModel = viewModel(
                key = "rankings_$uid",
                factory = RankingsViewModel.Factory(
                    rankingRepository = rankingRepository,
                    wifiMonitor = wifiMonitor,
                    currentUserId = uid
                )
            )
            val uiState by rankVm.uiState.collectAsStateWithLifecycle()
            val selectedTier by rankVm.selectedTier.collectAsStateWithLifecycle()
            val isSyncing by rankVm.isSyncing.collectAsStateWithLifecycle()
            val syncMessage by rankVm.syncMessage.collectAsStateWithLifecycle()

            LaunchedEffect(syncMessage) {
                val msg = syncMessage ?: return@LaunchedEffect
                onShowMessage(msg)
                rankVm.clearSyncMessage()
            }

            // Sync local progress automatically on entering rankings
            LaunchedEffect(uid, highestLevel, levelsCompleted, totalStars, bestTimeSeconds, totalTimeSeconds) {
                rankVm.syncMyStats(
                    highestLevel = highestLevel,
                    levelsCompleted = levelsCompleted,
                    totalStars = totalStars,
                    bestTimeSeconds = bestTimeSeconds,
                    totalTimeSeconds = totalTimeSeconds
                )
            }

            RankingsAuthenticatedBody(
                currentUid = uid,
                currentDisplayName = signedInUser.displayName?.takeIf { it.isNotBlank() } ?: "You",
                highestLevel = highestLevel,
                levelsCompleted = levelsCompleted,
                totalStars = totalStars,
                bestTimeSeconds = bestTimeSeconds,
                totalTimeSeconds = totalTimeSeconds,
                uiState = uiState,
                selectedTier = selectedTier,
                isSyncing = isSyncing,
                onSelectTier = rankVm::selectTier,
                onSyncNow = {
                    rankVm.syncMyStats(
                        highestLevel = highestLevel,
                        levelsCompleted = levelsCompleted,
                        totalStars = totalStars,
                        bestTimeSeconds = bestTimeSeconds,
                        totalTimeSeconds = totalTimeSeconds
                    )
                }
            )
        }
    }
}

@Composable
private fun NoWifiState(
    onRetry: () -> Unit,
    onOpenWifiSettings: () -> Unit
) {
    val palette = LocalGamePalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .testTag("no_wifi_state"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.surface,
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .border(1.dp, palette.boardGridDot, RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(palette.error.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WifiOff,
                        contentDescription = stringResource(R.string.no_wifi),
                        tint = palette.error,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.no_wifi),
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.primaryText
                )
                Text(
                    text = "Rankings require an active Wi-Fi connection. Connect to Wi-Fi to compare levels, stars, completion times, and rank divisions with other players.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.secondaryText,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = onRetry,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("retry_wifi_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Check Wi-Fi Again")
                }
                OutlinedButton(
                    onClick = onOpenWifiSettings,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_wifi_settings_button")
                ) {
                    Icon(Icons.Rounded.Wifi, contentDescription = null, tint = palette.primaryText, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Wi-Fi Settings", color = palette.primaryText)
                }
            }
        }
    }
}

@Composable
private fun SignInForRankingsCard(
    isSigningIn: Boolean,
    onSignIn: () -> Unit
) {
    val palette = LocalGamePalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.surface,
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .border(1.dp, palette.boardGridDot, RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(palette.accent.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Leaderboard,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Text(
                    text = "Join Live Rankings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.primaryText
                )
                Text(
                    text = "Sign in with Google to publish your levels, stars, and completion times and compete across Legend, Diamond, Platinum, Gold, Silver, and Bronze divisions.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.secondaryText,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = onSignIn,
                    enabled = !isSigningIn,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("google_signin_rankings_button")
                ) {
                    if (isSigningIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = palette.onAccent,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sign in with Google")
                    }
                }
            }
        }
    }
}

@Composable
private fun RankingsAuthenticatedBody(
    currentUid: String,
    currentDisplayName: String,
    highestLevel: Int,
    levelsCompleted: Int,
    totalStars: Int,
    bestTimeSeconds: Int,
    totalTimeSeconds: Int,
    uiState: RankingsUiState,
    selectedTier: RankTier?,
    isSyncing: Boolean,
    onSelectTier: (RankTier?) -> Unit,
    onSyncNow: () -> Unit
) {
    val palette = LocalGamePalette.current
    val myTier = RankTier.compute(totalStars, levelsCompleted)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Player's Own Rank Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = palette.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .border(1.5.dp, myTier.badgeColor.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(myTier.badgeColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = myTier.badgeColor, modifier = Modifier.size(20.dp))
                        }
                        Column {
                            Text(currentDisplayName, style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
                            Text(
                                text = "${myTier.title} Division",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = myTier.badgeColor
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onSyncNow,
                        enabled = !isSyncing,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp), tint = palette.accent)
                            Spacer(Modifier.width(4.dp))
                            Text("Sync", color = palette.accent)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MiniStat("Level", "$highestLevel")
                    MiniStat("Stars", "$totalStars")
                    MiniStat("Best Time", formatRankTime(bestTimeSeconds))
                    MiniStat("Total Time", formatRankTime(totalTimeSeconds))
                }
            }
        }

        // Division Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedTier == null,
                onClick = { onSelectTier(null) },
                label = { Text("All Ranks") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = palette.accent,
                    selectedLabelColor = palette.onAccent
                )
            )
            RankTier.displayOrderDescending.forEach { tier ->
                FilterChip(
                    selected = selectedTier == tier,
                    onClick = { onSelectTier(tier) },
                    label = { Text(tier.title) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tier.badgeColor,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        // Leaderboard Content
        when (uiState) {
            is RankingsUiState.Loading -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = palette.accent)
                }
            }
            is RankingsUiState.Error -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Could not load rankings", style = MaterialTheme.typography.titleMedium, color = palette.error)
                        Text(uiState.message, style = MaterialTheme.typography.bodySmall, color = palette.secondaryText, textAlign = TextAlign.Center)
                    }
                }
            }
            is RankingsUiState.Success -> {
                val entries = uiState.entries
                if (entries.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = palette.secondaryText.copy(alpha = 0.5f), modifier = Modifier.size(40.dp))
                            Text(
                                text = if (selectedTier == null) "No players ranked yet" else "No players in ${selectedTier.title} yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.primaryText
                            )
                            Text(
                                text = "Complete levels and tap Sync to climb this division.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.secondaryText,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    // Group players by Rank Division so users are cleanly divided by rank!
                    val grouped = remember(entries) {
                        RankTier.displayOrderDescending.mapNotNull { tier ->
                            val list = entries.filter { it.tier == tier }.sortedByRank()
                            if (list.isEmpty()) null else tier to list
                        }
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) {
                        grouped.forEach { (tier, tierPlayers) ->
                            item(key = "header_${tier.name}") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(tier.badgeColor)
                                        )
                                        Text(
                                            text = "${tier.title} Division",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = tier.badgeColor
                                        )
                                    }
                                    Text(
                                        text = "${tierPlayers.size} player${if (tierPlayers.size == 1) "" else "s"} · ${tier.minStars}+ ★",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.secondaryText
                                    )
                                }
                            }
                            itemsIndexed(tierPlayers, key = { _, e -> "${tier.name}_${e.userId}" }) { index, entry ->
                                RankPlayerRow(
                                    rankNumber = index + 1,
                                    entry = entry,
                                    isCurrentUser = entry.userId == currentUid
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RankPlayerRow(
    rankNumber: Int,
    entry: RankingEntry,
    isCurrentUser: Boolean
) {
    val palette = LocalGamePalette.current
    val tierColor = entry.tier.badgeColor
    val rankTint = when (rankNumber) {
        1 -> Color(0xFFD99B26)
        2 -> Color(0xFF7B8794)
        3 -> Color(0xFF9A5B32)
        else -> palette.secondaryText
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isCurrentUser) palette.accent.copy(alpha = 0.08f) else palette.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isCurrentUser) 1.5.dp else 1.dp,
                color = if (isCurrentUser) palette.accent else palette.boardGridDot,
                shape = RoundedCornerShape(14.dp)
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(rankTint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "#$rankNumber",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = rankTint
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = entry.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isCurrentUser) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.accent)
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text("YOU", style = MaterialTheme.typography.labelSmall, color = palette.onAccent)
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Lvl ${entry.highestLevel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryText
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = palette.secondaryText, modifier = Modifier.size(12.dp))
                        Text(
                            text = "Best ${formatRankTime(entry.bestTimeSeconds)} · Total ${formatRankTime(entry.totalTimeSeconds)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryText
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Icon(Icons.Rounded.Star, contentDescription = "Stars", tint = Color(0xFFD99B26), modifier = Modifier.size(16.dp))
                    Text(
                        text = "${entry.totalStars}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.primaryText
                    )
                }
                Text(
                    text = entry.tier.title,
                    style = MaterialTheme.typography.labelSmall,
                    color = tierColor
                )
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    val palette = LocalGamePalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.primaryText)
        Text(label, style = MaterialTheme.typography.labelSmall, color = palette.secondaryText)
    }
}
