package app.lockit.ui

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.lockit.data.Apps
import app.lockit.data.Prefs
import app.lockit.data.RelockPolicy
import app.lockit.ui.components.PixelSwitch
import app.lockit.ui.components.SectionHeader
import app.lockit.ui.components.SettingRow
import app.lockit.ui.components.ShapedIcon
import app.lockit.ui.components.AppRow
import app.lockit.ui.theme.PixelSurfaces
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private class UiApp(val packageName: String, val label: String, val icon: ImageBitmap)

private fun RelockPolicy.title() = when (this) {
    RelockPolicy.IMMEDIATELY -> "Immediately"
    RelockPolicy.ONE_MINUTE -> "After 1 minute"
    RelockPolicy.FIVE_MINUTES -> "After 5 minutes"
    RelockPolicy.SCREEN_OFF -> "When the screen turns off"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    prefs: Prefs,
    resumeTick: Int,
    serviceEnabled: () -> Boolean,
    hasScreenLock: () -> Boolean,
    onTurnOn: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onOpenSecuritySettings: () -> Unit,
) {
    val context = LocalContext.current
    val locked by prefs.lockedPackages.collectAsState()
    val relock by prefs.relockPolicy.collectAsState()
    val lockSelf by prefs.lockSelf.collectAsState()
    val enabled = remember(resumeTick) { serviceEnabled() }
    val secure = remember(resumeTick) { hasScreenLock() }

    val apps by produceState<List<UiApp>?>(initialValue = null, resumeTick) {
        value = withContext(Dispatchers.IO) {
            Apps.loadLaunchable(context).map { UiApp(it.packageName, it.label, it.icon.asImageBitmap()) }
        }
    }

    var query by rememberSaveable { mutableStateOf("") }
    var showRelock by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    var showLog by remember { mutableStateOf(false) }

    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val page = PixelSurfaces.page

    Scaffold(
        modifier = Modifier.fillMaxSize().nestedScroll(scroll.nestedScrollConnection),
        containerColor = page,
        topBar = {
            LargeTopAppBar(
                title = { Text("App lock") },
                scrollBehavior = scroll,
                colors = TopAppBarDefaults.topAppBarColors(containerColor = page, scrolledContainerColor = page),
            )
        },
    ) { padding ->
        val list = apps
        if (list == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val lockedApps = list.filter { it.packageName in locked }
        val q = query.trim()
        val otherApps = list.filter { it.packageName !in locked && (q.isEmpty() || it.label.contains(q, ignoreCase = true)) }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + 24.dp,
            ),
        ) {
            item(key = "status") {
                StatusCard(enabled = enabled, secure = secure, lockedCount = lockedApps.size, onTurnOn = onTurnOn,
                    onSetScreenLock = onOpenSecuritySettings, onHelp = { showHelp = true })
            }

            if (lockedApps.isNotEmpty()) {
                item(key = "h_locked") { SectionHeader("Locked") }
                itemsIndexed(lockedApps, key = { _, a -> a.packageName }) { i, app ->
                    AppRow(app.label, app.icon, true, i, lockedApps.size,
                        onToggle = { prefs.setLocked(app.packageName, it) }, modifier = Modifier.animateItem())
                }
            }

            item(key = "h_all") { SectionHeader("Apps") }
            item(key = "search") {
                SearchField(query) { query = it }
                Spacer(Modifier.height(12.dp))
            }
            if (otherApps.isEmpty()) {
                item(key = "empty") {
                    Text(
                        "No apps match \"$q\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
            itemsIndexed(otherApps, key = { _, a -> a.packageName }) { i, app ->
                AppRow(app.label, app.icon, false, i, otherApps.size,
                    onToggle = { prefs.setLocked(app.packageName, it) }, modifier = Modifier.animateItem())
            }

            item(key = "h_settings") { SectionHeader("Settings") }
            item(key = "relock") {
                SettingRow("Lock again", relock.title(), 0, 4, onClick = { showRelock = true })
            }
            item(key = "self") {
                SettingRow("Lock Lockit too", "Ask before anyone can change these settings", 1, 4,
                    onClick = { prefs.setLockSelf(!lockSelf) }) {
                    PixelSwitch(lockSelf) { prefs.setLockSelf(it) }
                }
            }
            item(key = "help") {
                SettingRow("Can't turn it on?", "Allow restricted settings for Lockit", 2, 4, onClick = { showHelp = true })
            }
            item(key = "log") {
                SettingRow("Recent activity", "What the lock saw, for bug reports", 3, 4, onClick = { showLog = true })
            }
            item(key = "footer") {
                Text(
                    "Tip: lock Settings as well, so nobody can switch Lockit off without your fingerprint, face or PIN.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp).navigationBarsPadding(),
                )
            }
        }
    }

    if (showLog) {
        val text = remember { app.lockit.lock.LockSession.recentEvents() }
        val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
        AlertDialog(
            onDismissRequest = { showLog = false },
            title = { Text("Recent activity") },
            text = {
                androidx.compose.foundation.text.selection.SelectionContainer {
                    Text(
                        text,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                        modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { clipboard.setText(androidx.compose.ui.text.AnnotatedString(text)); showLog = false }) { Text("Copy") }
            },
            dismissButton = { TextButton(onClick = { showLog = false }) { Text("Close") } },
        )
    }
    if (showRelock) {
        RelockDialog(current = relock, onPick = { prefs.setRelockPolicy(it); showRelock = false }, onDismiss = { showRelock = false })
    }
    if (showHelp) {
        AlertDialog(
            onDismissRequest = { showHelp = false },
            title = { Text("Turn on Lockit") },
            text = {
                Text(
                    "Android blocks accessibility for apps that weren't installed from a store until you allow it.\n\n" +
                        "1. Tap App info below.\n" +
                        "2. Tap the ⋮ menu, then Allow restricted settings, and confirm.\n" +
                        "3. Come back and tap Turn on, then switch on Lockit app lock.\n\n" +
                        "If you installed Lockit with adb, you can skip steps 1 and 2.",
                )
            },
            confirmButton = { TextButton(onClick = { showHelp = false; onOpenAppInfo() }) { Text("App info") } },
            dismissButton = { TextButton(onClick = { showHelp = false }) { Text("Close") } },
        )
    }
}

@Composable
private fun StatusCard(
    enabled: Boolean,
    secure: Boolean,
    lockedCount: Int,
    onTurnOn: () -> Unit,
    onSetScreenLock: () -> Unit,
    onHelp: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val (container, onContainer, iconBg, iconFg) = when {
        !secure || !enabled -> listOf(cs.errorContainer, cs.onErrorContainer, cs.error, cs.onError)
        else -> listOf(cs.primaryContainer, cs.onPrimaryContainer, cs.primary, cs.onPrimary)
    }
    val title = when {
        !secure -> "Set a screen lock first"
        !enabled -> "App lock is off"
        lockedCount == 0 -> "App lock is on"
        lockedCount == 1 -> "1 app is locked"
        else -> "$lockedCount apps are locked"
    }
    val body = when {
        !secure -> "Lockit uses your fingerprint, face or screen lock PIN. Add a screen lock to use it."
        !enabled -> "Turn on Lockit app lock in Accessibility so locked apps ask for your fingerprint, face or PIN."
        lockedCount == 0 -> "Pick the apps below that should ask for your fingerprint, face or PIN."
        else -> "Opening them asks for your fingerprint, face or PIN."
    }

    Surface(shape = RoundedCornerShape(28.dp), color = container, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Column(Modifier.padding(24.dp)) {
            ShapedIcon(
                icon = if (!secure || !enabled) Icons.Filled.Warning else Icons.Filled.Lock,
                container = iconBg,
                content = iconFg,
                cookie = enabled && secure,
            )
            Spacer(Modifier.height(16.dp))
            Text(title, style = MaterialTheme.typography.headlineSmall, color = onContainer)
            Spacer(Modifier.height(4.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium, color = onContainer)
            if (!secure || !enabled) {
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = if (!secure) onSetScreenLock else onTurnOn,
                        colors = ButtonDefaults.buttonColors(containerColor = iconBg, contentColor = iconFg),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text(if (!secure) "Set screen lock" else "Turn on") }
                    if (secure) {
                        TextButton(onClick = onHelp) { Text("Help", color = onContainer) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    TextField(
        value = query,
        onValueChange = onChange,
        singleLine = true,
        placeholder = { Text("Search apps") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onChange("") }) { Icon(Icons.Filled.Clear, contentDescription = "Clear") }
            }
        },
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = PixelSurfaces.card,
            unfocusedContainerColor = PixelSurfaces.card,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun RelockDialog(current: RelockPolicy, onPick: (RelockPolicy) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Lock again") },
        text = {
            Column {
                Text(
                    "After you leave a locked app. Every app locks again when the screen turns off.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                RelockPolicy.entries.forEach { p ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(selected = p == current, onClick = { onPick(p) }, role = Role.RadioButton),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = p == current, onClick = null)
                        Spacer(Modifier.width(16.dp))
                        Text(p.title(), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
    )
}
