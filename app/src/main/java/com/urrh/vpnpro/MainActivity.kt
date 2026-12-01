package com.urrh.vpnpro

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.urrh.vpnpro.data.Server
import com.urrh.vpnpro.data.ServerRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = darkColorScheme()) { VpnProApp() } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VpnProApp() {
    val context = LocalContext.current
    val repo = remember { ServerRepository() }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    var servers by remember { mutableStateOf<List<Server>>(emptyList()) }
    var selected by remember { mutableStateOf<Server?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var busyId by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val favoritePrefs = remember { context.getSharedPreferences("vpnpro_preferences", android.content.Context.MODE_PRIVATE) }
    var favorites by remember { mutableStateOf(favoritePrefs.getStringSet("favorite_server_ids", emptySet())?.toSet() ?: emptySet()) }
    var showFavorites by remember { mutableStateOf(false) }
    var tab by remember { mutableIntStateOf(0) }

    fun refresh() {
        scope.launch {
            if (loading) return@launch
            loading = true; error = null
            try {
                val data = withContext(Dispatchers.IO) { repo.fetchServers() }
                check(data.isNotEmpty()) { "The server repository returned no valid servers. Keeping the previous list." }
                servers = data
                val previousId = selected?.id
                selected = data.firstOrNull { it.id == previousId }
                    ?: data.minByOrNull { if (it.pingMs < 0) Int.MAX_VALUE else it.pingMs }
            } catch (e: Exception) { error = e.message ?: "Could not load servers" }
            finally { loading = false }
        }
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) {
        refresh()
        while (true) {
            delay(15 * 60 * 1000L)
            refresh()
        }
    }

    fun importProfile(server: Server) {
        scope.launch {
            busyId = server.id; message = null
            try {
                val profile = withContext(Dispatchers.IO) { repo.downloadProfile(server) }
                val dir = File(context.cacheDir, "profiles").apply { mkdirs() }
                val safeId = server.id.replace(Regex("[^A-Za-z0-9_-]"), "_")
                val file = File(dir, "$safeId.ovpn").canonicalFile
                require(file.parentFile == dir.canonicalFile) { "Invalid profile filename" }
                file.writeText(profile)
                val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/x-openvpn-profile")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Open VPN profile with"))
                message = "Profile downloaded. Choose an installed OpenVPN client to connect."
            } catch (e: Exception) { message = e.message ?: "Could not prepare profile" }
            finally { busyId = null }
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("VpnPro", fontWeight = FontWeight.Bold) }, actions = {
            IconButton(onClick = { refresh() }) { Icon(Icons.Default.Refresh, "Refresh servers") }
            IconButton(onClick = { showFavorites = !showFavorites }) { Icon(Icons.Default.Favorite, "Favorites") }
        }) },
        bottomBar = { NavigationBar {
            NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Icon(Icons.Default.Home, null) }, label = { Text("Home") })
            NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = { Icon(Icons.Default.Dns, null) }, label = { Text("Servers") })
            NavigationBarItem(selected = tab == 2, onClick = { tab = 2 }, icon = { Icon(Icons.Default.Settings, null) }, label = { Text("About") })
        } }
    ) { padding ->
        when (tab) {
            0 -> Column(Modifier.fillMaxSize().padding(padding).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Spacer(Modifier.height(12.dp))
                Text("YOUR VPN CONNECTION", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.size(190.dp)) {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Shield, null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
                        Text("NOT CONNECTED", fontWeight = FontWeight.Bold)
                    }
                }
                Text("No VPN tunnel is active. Choose a server and prepare its profile for a compatible OpenVPN client.", style = MaterialTheme.typography.bodyMedium)
                selected?.let { ServerCard(it, favorites.contains(it.id), { favorites = (if (it.id in favorites) favorites - it.id else favorites + it.id).also { favoritePrefs.edit().putStringSet("favorite_server_ids", it).apply() } }, { tab = 1 }) }
                Button(onClick = { selected?.let(::importProfile) }, enabled = selected != null && busyId == null, modifier = Modifier.fillMaxWidth().height(54.dp)) {
                    if (busyId != null) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Icon(Icons.Default.Download, null)
                    Spacer(Modifier.width(8.dp)); Text("Prepare OpenVPN Profile")
                }
                message?.let { Text(it, color = MaterialTheme.colorScheme.secondary) }
                Text("Connection is completed in an installed OpenVPN client. This app does not claim an active tunnel.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            1 -> Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
                OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Search country, city or IP") }, leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${servers.size} servers", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                    TextButton(onClick = { showFavorites = !showFavorites }) { Text(if (showFavorites) "All servers" else "Favorites") }
                    TextButton(onClick = { servers = servers.sortedBy { if (it.pingMs < 0) Int.MAX_VALUE else it.pingMs } }) { Text("Sort ping") }
                }
                if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                val visibleServers = servers.filter {
                    (query.isBlank() || "${it.country} ${it.city} ${it.ip}".contains(query.trim(), true)) &&
                        (!showFavorites || it.id in favorites)
                }
                if (!loading && visibleServers.isEmpty()) {
                    Text(
                        text = when {
                            servers.isEmpty() && error != null -> "Could not load servers. Tap refresh to try again."
                            showFavorites && favorites.isEmpty() -> "No favorite servers yet. Tap the heart on a server to save it."
                            showFavorites -> "No favorite servers match this search."
                            query.isNotBlank() -> "No servers match “$query”."
                            else -> "No servers are currently available."
                        },
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(visibleServers, key = { it.id }) { s ->
                        ServerCard(
                            s,
                            s.id in favorites,
                            {
                                val updated = (if (s.id in favorites) favorites - s.id else favorites + s.id).toSet()
                                favorites = updated
                                favoritePrefs.edit().putStringSet("favorite_server_ids", updated).apply()
                            },
                            { selected = s; tab = 0 }
                        )
                    }
                }
            }
            else -> Column(Modifier.fillMaxSize().padding(padding).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("VpnPro", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("OpenVPN TCP/UDP client companion")
                Text("Server source: UrRaihanX/OneVpnServer, data branch")
                Text("Server list refreshes on launch and every 15 minutes while this screen is active. New data-branch servers appear after repository metadata is updated.")
                Text("For a private, in-app VPN tunnel, this build still needs an embedded OpenVPN engine. Until that integration is completed, connection is handed to a compatible installed OpenVPN client.")
                Text("No server uptime or live bandwidth is fabricated.")
            }
        }
    }
}

@Composable
private fun ServerCard(server: Server, favorite: Boolean, onFavorite: () -> Unit, onSelect: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onSelect)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(server.flag, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(server.country, fontWeight = FontWeight.Bold)
                Text("${server.city} • ${server.ip}:${server.port}", style = MaterialTheme.typography.bodySmall)
                Text("OpenVPN ${server.protocol.uppercase()} • repository ping ${if (server.pingMs >= 0) "${server.pingMs} ms" else "unknown"}", style = MaterialTheme.typography.labelSmall)
            }
            IconButton(onClick = onFavorite) { Icon(if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, "Favorite") }
        }
    }
}
