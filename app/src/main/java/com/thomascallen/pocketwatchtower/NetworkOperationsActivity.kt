package com.thomascallen.pocketwatchtower

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import java.net.InetAddress

class NetworkOperationsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { WatchtowerTheme { NetworkOperationsScreen(onBack = { finish() }) } }
    }
}

private data class NetworkSnapshot(
    val connected: Boolean,
    val transport: String,
    val validated: Boolean,
    val metered: Boolean,
    val vpnActive: Boolean,
    val interfaceName: String,
    val addresses: List<String>,
    val gateway: String?,
    val dnsServers: List<String>
) {
    companion object {
        fun collect(context: Context): NetworkSnapshot {
            val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = manager.activeNetwork
            val capabilities = network?.let(manager::getNetworkCapabilities)
            val properties = network?.let(manager::getLinkProperties)
            val vpn = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
            val transport = when {
                vpn -> "VPN tunnel"
                capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> "Wi-Fi"
                capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> "Mobile data"
                capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true -> "Ethernet"
                capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) == true -> "Bluetooth"
                network == null -> "Not exposed to this app"
                else -> "Other / not identified"
            }
            val gateway = properties?.routes?.firstOrNull { it.isDefaultRoute && it.gateway != null }?.gateway?.hostAddress
            return NetworkSnapshot(
                connected = network != null,
                transport = transport,
                validated = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true,
                metered = runCatching { manager.isActiveNetworkMetered }.getOrDefault(true),
                vpnActive = vpn,
                interfaceName = properties?.interfaceName ?: "Not exposed",
                addresses = properties?.linkAddresses?.mapNotNull { it.address.hostAddress }?.distinct().orEmpty(),
                gateway = gateway,
                dnsServers = properties?.dnsServers?.mapNotNull { it.hostAddress }?.distinct().orEmpty()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NetworkOperationsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var snapshot by remember { mutableStateOf(NetworkSnapshot.collect(context)) }
    var hostname by remember { mutableStateOf("openwrt.org") }
    var dnsResult by remember { mutableStateOf("No DNS lookup performed yet.") }
    var lookupRunning by remember { mutableStateOf(false) }
    var lookupJob by remember { mutableStateOf<Job?>(null) }
    var showRouterWarning by remember { mutableStateOf(false) }

    fun openUrl(url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    if (showRouterWarning) {
        AlertDialog(
            onDismissRequest = { showRouterWarning = false },
            title = { Text("Router connection security") },
            text = { Text("HTTPS is preferred. Some routers only provide HTTP, which does not encrypt the login page or credentials. Only continue to a router you own or are authorized to administer.") },
            confirmButton = {
                TextButton(onClick = {
                    showRouterWarning = false
                    gatewayUrlHost(snapshot.gateway.orEmpty())?.let { openUrl("https://${it}/") }
                }) { Text("OPEN HTTPS") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        showRouterWarning = false
                        gatewayUrlHost(snapshot.gateway.orEmpty())?.let { openUrl("http://${it}/") }
                    }) { Text("OPEN HTTP (UNENCRYPTED)") }
                    TextButton(onClick = { showRouterWarning = false }) { Text("CANCEL") }
                }
            }
        )
    }

    Scaffold(topBar = {
        TopAppBar(
            title = {
                Column {
                    Text("Network Operations")
                    Text("LOCAL DIAGNOSTICS & OWNER-CONTROLLED TOOLS", style = MaterialTheme.typography.labelSmall)
                }
            },
            navigationIcon = { TextButton(onClick = onBack) { Text("BACK") } }
        )
    }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("AUTHORIZED NETWORK WORK ONLY", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text("Use these tools only on networks and devices you own or have explicit permission to assess.")
                    Text("This first release performs passive, Android-reported diagnostics and an owner-requested DNS lookup. It does not scan other devices, capture traffic, bypass Android protections, or change router settings.")
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { snapshot = NetworkSnapshot.collect(context) }, modifier = Modifier.weight(1f)) { Text("REFRESH") }
                OutlinedButton(onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_VPN_SETTINGS)) } }, modifier = Modifier.weight(1f)) { Text("VPN SETTINGS") }
            }
            InfoCard("CURRENT CONNECTION", listOf(
                "Connection: ${if (snapshot.connected) "Active network exposed" else "No active/default network exposed to this app"}",
                "Transport: ${snapshot.transport}",
                "Internet validated by Android: ${snapshot.validated}",
                "Metered: ${snapshot.metered}",
                "VPN transport observed: ${snapshot.vpnActive}",
                "Interface: ${snapshot.interfaceName}"
            ))
            InfoCard("LOCAL NETWORK DETAILS", listOf(
                "Device addresses: ${snapshot.addresses.joinToString().ifBlank { "Not exposed" }}",
                "Default gateway: ${snapshot.gateway ?: "Not exposed"}",
                "DNS servers: ${snapshot.dnsServers.joinToString().ifBlank { "Not exposed" }}"
            ))
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("DNS LOOKUP", style = MaterialTheme.typography.titleMedium)
                    Text("Resolve a hostname using the DNS configuration currently supplied to Android. This does not test every DNS privacy property or prove that traffic is encrypted. Lookups time out after 8 seconds.")
                    OutlinedTextField(value = hostname, onValueChange = { hostname = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Hostname") }, placeholder = { Text("example.org") })
                    Button(enabled = !lookupRunning, onClick = {
                        val query = hostname.trim()
                        if (!isValidLookupName(query)) {
                            dnsResult = "Enter a valid hostname (for example, example.org)."
                        } else {
                            lookupJob?.cancel()
                            lookupJob = scope.launch {
                                lookupRunning = true
                                dnsResult = "Looking up ${query}…"
                                try {
                                    val addresses = withTimeout(8_000L) {
                                        withContext(Dispatchers.IO) {
                                            runInterruptible {
                                                InetAddress.getAllByName(query).mapNotNull { it.hostAddress }.distinct()
                                            }
                                        }
                                    }
                                    dnsResult = if (addresses.isEmpty()) "No addresses returned." else addresses.joinToString(separator = "\n")
                                } catch (timeout: TimeoutCancellationException) {
                                    dnsResult = "Lookup timed out after 8 seconds."
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (error: Exception) {
                                    dnsResult = "Lookup failed: ${error.javaClass.simpleName}: ${error.message ?: "No details"}"
                                } finally {
                                    lookupRunning = false
                                }
                            }
                        }
                    }) { Text(if (lookupRunning) "LOOKING UP…" else "RESOLVE HOSTNAME") }
                    Text(dnsResult, style = MaterialTheme.typography.bodySmall)
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ROUTER ADMINISTRATION", style = MaterialTheme.typography.titleMedium)
                    Text("Choose HTTPS first. HTTP is offered only as an explicit unencrypted fallback. Watchtower does not collect or store router credentials.")
                    val gateway = snapshot.gateway
                    val canOpenGateway = gateway != null && isLocalGateway(gateway)
                    Button(enabled = canOpenGateway, onClick = { showRouterWarning = true }, modifier = Modifier.fillMaxWidth()) { Text("OPEN DETECTED ROUTER PAGE") }
                    if (!canOpenGateway) Text("No private/link-local default gateway is currently available to open.", style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = {
                        val privateDnsIntent = if (android.os.Build.VERSION.SDK_INT >= 28) Intent("android.settings.PRIVATE_DNS_SETTINGS") else Intent(Settings.ACTION_WIRELESS_SETTINGS)
                        runCatching { context.startActivity(privateDnsIntent) }
                            .onFailure { context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS)) }
                    }, modifier = Modifier.fillMaxWidth()) { Text("ANDROID PRIVATE DNS SETTINGS") }
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("OPTIONAL NETWORK TOOLS", style = MaterialTheme.typography.titleMedium)
                    Text("These are separate, trusted projects. Install only from their official sources; Android permissions and hardware limits still apply.")
                    ResourceButton("Termux — Linux terminal", "https://github.com/termux/termux-app")
                    ResourceButton("Termux — F-Droid distribution", "https://f-droid.org/packages/com.termux/")
                    ResourceButton("Rethink DNS — DNS firewall", "https://rethinkdns.com/")
                    ResourceButton("WireGuard — VPN", "https://www.wireguard.com/install/")
                    ResourceButton("OpenWrt — router operating system", "https://openwrt.org/")
                    ResourceButton("OpenWrt firmware selector", "https://firmware-selector.openwrt.org/")
                }
            }
            InfoCard("WHAT ANDROID DOES NOT GIVE THIS APP", listOf(
                "Ordinary apps cannot place a Wi-Fi adapter into monitor mode or inject raw 802.11 frames.",
                "Android restricts visibility into other apps' traffic and private data.",
                "A VPN app uses Android's VPN service; only one ordinary VPN service can be active at a time.",
                "Router configuration changes require a separate router interface and owner authentication."
            ))
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun InfoCard(title: String, lines: List<String>) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

@Composable
private fun ResourceButton(label: String, url: String) {
    val context = LocalContext.current
    OutlinedButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } }, modifier = Modifier.fillMaxWidth()) {
        Text(label)
    }
}
