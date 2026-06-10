package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.sin

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun DashboardScreen(
    viewModel: HostNetworkViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val systemScope = rememberCoroutineScope()

    // Database core observables
    val deployments by viewModel.deployments.collectAsStateWithLifecycle()
    val providers by viewModel.providers.collectAsStateWithLifecycle()
    val walletHistory by viewModel.walletHistory.collectAsStateWithLifecycle()
    val peers by viewModel.peers.collectAsStateWithLifecycle()
    val invoices by viewModel.invoices.collectAsStateWithLifecycle()

    // Ledger balance sums (folded reactively)
    val hostBal by viewModel.hostBalance.collectAsStateWithLifecycle()
    val btcBal by viewModel.btcBalance.collectAsStateWithLifecycle()
    val usdBal by viewModel.usdBalance.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(CyberSlateBg),
        bottomBar = {
            // Adaptive horizontal quick-switch launcher at the bottom safe-area
            BottomNavigationBar(
                currentTab = viewModel.activeTab,
                onSelected = { viewModel.activeTab = it }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(CyberSlateBg)
        ) {
            // 1. Core Cryptographic Blockchain Status Ticker (Bloomberg terminal title header)
            HeaderMetricsStrip(
                blockHeight = 14299 + (viewModel.nodeUptimeSec / 10).toInt(),
                totalPeers = peers.count { it.status == "ACTIVE" },
                avgLatencyMs = if (peers.isNotEmpty()) peers.filter { it.status == "ACTIVE" }.map { it.latencyMs }.average().toInt() else 12,
                rawHostBalance = hostBal
            )

            HorizontalDivider(color = BorderSlate, thickness = 1.dp)

            // 2. Active Screen Switcher Pane
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = viewModel.activeTab,
                    transitionSpec = {
                        slideInHorizontally { width -> -width } + fadeIn() with
                                slideOutHorizontally { width -> width } + fadeOut()
                    },
                    label = "tabChange"
                ) { targetTab ->
                    when (targetTab) {
                        "deployer" -> DeployerPanel(
                            viewModel = viewModel,
                            hostBalance = hostBal,
                            registeredProviders = providers
                        )
                        "control" -> ControlPanel(
                            viewModel = viewModel,
                            deployments = deployments
                        )
                        "operator" -> OperatorPanel(
                            viewModel = viewModel
                        )
                        "marketplace" -> MarketplacePanel(
                            viewModel = viewModel,
                            providers = providers,
                            peers = peers
                        )
                        "wallet" -> WalletPanel(
                            viewModel = viewModel,
                            walletHistory = walletHistory,
                            invoices = invoices,
                            hostBal = hostBal,
                            btcBal = btcBal,
                            usdBal = usdBal
                        )
                        "ai" -> AiTerminalPanel(
                            viewModel = viewModel
                        )
                    }
                }
            }
        }
    }
}

// ==========================================
// 1. Bloomberg Terminals Metrics Bar Strip
// ==========================================
@Composable
fun HeaderMetricsStrip(
    blockHeight: Int,
    totalPeers: Int,
    avgLatencyMs: Int,
    rawHostBalance: Double
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(TerminalConsole)
            .padding(vertical = 10.dp, horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Platform Label
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(SovereignGreen)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "HOST NETWORK OS",
                color = SovereignGreen,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.5.sp
            )
        }

        // Rolling Block height
        MetricsField(label = "BLOCK", value = "#$blockHeight", color = SpaceWhite)

        // Count of active network links
        MetricsField(label = "PEERS", value = "$totalPeers Lnk", color = SovereignBlue)

        // Network speed index
        MetricsField(label = "LATENCY", value = "${avgLatencyMs}ms", color = SovereignGreen)

        // Realtime balance check
        MetricsField(
            label = "HOST BAL",
            value = "%.2f".format(rawHostBalance),
            color = SovereignAmber,
            modifier = Modifier.testTag("header_host_balance")
        )
    }
}

@Composable
fun MetricsField(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.End,
        modifier = modifier
    ) {
        Text(text = label, color = MutedText, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
        Text(text = value, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
    }
}

// ==========================================
// 2. Tab Navigation Layout Bar (Adaptive)
// ==========================================
@Composable
fun BottomNavigationBar(
    currentTab: String,
    onSelected: (String) -> Unit
) {
    Surface(
        color = TerminalConsole,
        border = BorderStroke(1.dp, BorderSlate),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding() // Edge-to-edge guideline compliance
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TabNavItem(
                label = "Deployer",
                icon = Icons.Default.RocketLaunch,
                tagId = "tab_deployer",
                isActive = currentTab == "deployer",
                onClick = { onSelected("deployer") }
            )
            TabNavItem(
                label = "Console",
                icon = Icons.Default.Dns,
                tagId = "tab_console",
                isActive = currentTab == "control",
                onClick = { onSelected("control") }
            )
            TabNavItem(
                label = "Node Operator",
                icon = Icons.Default.DeveloperMode,
                tagId = "tab_operator",
                isActive = currentTab == "operator",
                onClick = { onSelected("operator") }
            )
            TabNavItem(
                label = "Market",
                icon = Icons.Default.Storefront,
                tagId = "tab_market",
                isActive = currentTab == "marketplace",
                onClick = { onSelected("marketplace") }
            )
            TabNavItem(
                label = "Ledger",
                icon = Icons.Default.AccountBalanceWallet,
                tagId = "tab_ledger",
                isActive = currentTab == "wallet",
                onClick = { onSelected("wallet") }
            )
            TabNavItem(
                label = "Sovereign AI",
                icon = Icons.Default.Aod,
                tagId = "tab_ai",
                isActive = currentTab == "ai",
                onClick = { onSelected("ai") }
            )
        }
    }
}

@Composable
fun RowScope.TabNavItem(
    label: String,
    icon: ImageVector,
    tagId: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val activeColor = if (isActive) SovereignGreen else MutedText
    Column(
        modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .clickable { onClick() }
            .testTag(tagId),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = activeColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            color = activeColor,
            fontSize = 9.sp,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
            fontFamily = FontFamily.SansSerif,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}


// =========================================================
// PANEL 3. SPACE DEPLOYER (Publishing Engine / Workflow)
// =========================================================
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeployerPanel(
    viewModel: HostNetworkViewModel,
    hostBalance: Double,
    registeredProviders: List<HostingProvider>
) {
    val scrollState = rememberScrollState()
    val estimateCost = viewModel.calculateDeploymentCost(
        viewModel.draftStorageGb,
        viewModel.draftBandwidthGb,
        viewModel.draftReplication
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(16.dp)
        ) {
            // Panel Header Description
            Text(
                text = "LAUNCH DECENTRALS",
                color = SpaceWhite,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "Package files into immutable decentralized snapshots. Choose seed redundancy levels.",
                color = MutedText,
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            // Card Form Container
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                border = BorderStroke(1.dp, BorderSlate),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "1. SITE IDENTITY SETTINGS",
                        color = SovereignBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    // Site name input field
                    OutlinedTextField(
                        value = viewModel.draftName,
                        onValueChange = { viewModel.draftName = it },
                        label = { Text("Site / App Workspace Name") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .testTag("deploy_name_input"),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SovereignGreen,
                            focusedLabelColor = SovereignGreen,
                            unfocusedBorderColor = BorderSlate,
                            unfocusedLabelColor = MutedText,
                            focusedTextColor = SpaceWhite,
                            unfocusedTextColor = SpaceWhite
                        )
                    )

                    // Peer domain index
                    OutlinedTextField(
                        value = viewModel.draftDomain,
                        onValueChange = { viewModel.draftDomain = it },
                        label = { Text("Desired P2P Domain ID (ends in .host)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .testTag("deploy_domain_input"),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SovereignGreen,
                            focusedLabelColor = SovereignGreen,
                            unfocusedBorderColor = BorderSlate,
                            unfocusedLabelColor = MutedText,
                            focusedTextColor = SpaceWhite,
                            unfocusedTextColor = SpaceWhite
                        )
                    )
                }
            }

            // Storage Sizing and Replication sliders card
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                border = BorderStroke(1.dp, BorderSlate),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "2. RESOURCE SCALE ALLOCATION",
                        color = SovereignBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    // Storage contribution expectation
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "Storage Space Requested", color = SpaceWhite, fontSize = 12.sp)
                        Text(
                            text = "${"%.1f".format(viewModel.draftStorageGb)} GB",
                            color = SovereignGreen,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Slider(
                        value = viewModel.draftStorageGb,
                        onValueChange = { viewModel.draftStorageGb = it },
                        valueRange = 0.5f..50.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = SovereignGreen,
                            activeTrackColor = SovereignGreen,
                            inactiveTrackColor = BorderSlate
                        ),
                        modifier = Modifier
                            .padding(vertical = 4.dp)
                            .testTag("slider_storage")
                    )

                    // Target traffic limits
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "Monthly Client Bandwidth Pool", color = SpaceWhite, fontSize = 12.sp)
                        Text(
                            text = "${viewModel.draftBandwidthGb.toInt()} GB",
                            color = SovereignBlue,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Slider(
                        value = viewModel.draftBandwidthGb,
                        onValueChange = { viewModel.draftBandwidthGb = it },
                        valueRange = 5.0f..500.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = SovereignBlue,
                            activeTrackColor = SovereignBlue,
                            inactiveTrackColor = BorderSlate
                        ),
                        modifier = Modifier
                            .padding(vertical = 4.dp)
                            .testTag("slider_bandwidth")
                    )

                    // Swarm Redundancy (Copies count across different network browsers)
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Text(text = "P2P Mirror Copies (Replicas)", color = SpaceWhite, fontSize = 12.sp)
                        Text(
                            text = "${viewModel.draftReplication} Nodes",
                            color = SovereignAmber,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Slider(
                        value = viewModel.draftReplication.toFloat(),
                        onValueChange = { viewModel.draftReplication = it.toInt() },
                        valueRange = 1f..10f,
                        steps = 8,
                        colors = SliderDefaults.colors(
                            thumbColor = SovereignAmber,
                            activeTrackColor = SovereignAmber,
                            inactiveTrackColor = BorderSlate
                        ),
                        modifier = Modifier
                            .padding(vertical = 4.dp)
                            .testTag("slider_replication")
                    )

                    // Choose Serverless Engine Task type
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(text = "Compute / Scripting Workload Type", color = MutedText, fontSize = 11.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(bottom = 6.dp))
                    FlowRow(
                        maxItemsInEachRow = 3,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf("Static HTML Engine", "Serverless API Node", "AI Agent Workers").forEach { type ->
                            val isSelected = viewModel.draftComputeType == type
                            val color = if (isSelected) SovereignGreen else BorderSlate
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, color, RoundedCornerShape(8.dp))
                                    .background(if (isSelected) CyberSlateBg else CardSurface)
                                    .clickable { viewModel.draftComputeType = type }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(text = type, color = if (isSelected) SovereignGreen else SpaceWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Core Page HTML/Markdown Source Block
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                border = BorderStroke(1.dp, BorderSlate),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "3. CONTAINER INDEX ASSEMBLY",
                        color = SovereignBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    OutlinedTextField(
                        value = viewModel.draftMarkdown,
                        onValueChange = { viewModel.draftMarkdown = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(115.dp)
                            .testTag("deploy_code_input"),
                        textStyle = androidx.compose.ui.text.TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SovereignGreen,
                            unfocusedBorderColor = BorderSlate,
                            focusedTextColor = SpaceWhite,
                            unfocusedTextColor = SpaceWhite
                        )
                    )
                }
            }

            // Estimate Summary Panel
            Card(
                colors = CardDefaults.cardColors(containerColor = TerminalConsole),
                border = BorderStroke(1.dp, SovereignGreen.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "ESTIMATED HOSTING CONTRACT:", color = SpaceWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "%.2f HOST / month".format(estimateCost),
                            color = SovereignGreen,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Text(
                        text = "Calculated resources: Storage capacity (${viewModel.draftStorageGb}GB) + bandwidth scale (${viewModel.draftBandwidthGb} GB) x redundancy multiplier.",
                        color = MutedText,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    if (hostBalance >= estimateCost) {
                        Button(
                            onClick = { viewModel.startDeploymentTimeline {} },
                            colors = ButtonDefaults.buttonColors(containerColor = SovereignGreen),
                            shape = RoundedCornerShape(8.dp),
                            enabled = !viewModel.isDeploying,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("btn_deploy_launch")
                        ) {
                            Text(
                                text = if (viewModel.isDeploying) "TRANSMITTING TO CORE..." else "DEPLOY STATIC SNAPSHOT",
                                color = CyberSlateBg,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(CyberPink.copy(alpha = 0.15f))
                                .border(1.dp, CyberPink, RoundedCornerShape(6.dp))
                                .padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "LOCKED: Balance deficit. You require %.2f more HOST utility tokens.".format(estimateCost - hostBalance),
                                color = CyberPink,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Full Interactive Overlay representing compiling progress
        if (viewModel.isDeploying || viewModel.deploymentStep > 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CyberSlateBg.copy(alpha = 0.94f))
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    CircularProgressIndicator(
                        color = SovereignGreen,
                        strokeWidth = 4.dp,
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = "HOST DEPLOYMENT PIPELINE",
                        color = SovereignGreen,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = viewModel.deploymentStatusText,
                        color = SpaceWhite,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.height(40.dp)
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Step visualization map
                    Row(
                        modifier = Modifier.fillMaxWidth(0.9f),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        for (i in 1..5) {
                            val activeState = viewModel.deploymentStep >= i
                            val color = if (activeState) SovereignGreen else BorderSlate
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(color),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (viewModel.deploymentStep > i) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = CyberSlateBg,
                                            modifier = Modifier.size(10.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = when (i) {
                                        1 -> "ESTM"
                                        2 -> "RESV"
                                        3 -> "SIGN"
                                        4 -> "SWARM"
                                        else -> "DONE"
                                    },
                                    color = if (activeState) SovereignGreen else MutedText,
                                    fontSize = 8.sp,
                                    modifier = Modifier.padding(top = 4.dp),
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun Modifier.marginTop(dp: Int) = this.padding(top = dp.dp)


// ====================================================================
// PANEL 4. CONTROL CENTER & SITES MANAGER (With custom Traffic Canvas)
// ====================================================================
@Composable
fun ControlPanel(
    viewModel: HostNetworkViewModel,
    deployments: List<HostingDeployment>
) {
    val lazyListState = rememberLazyListState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Section titles
        Text(
            text = "SOVEREIGN SITE INSTANCES",
            color = SpaceWhite,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
        Text(
            text = "Monitor bandwidth metering, verify global shard copies, or trigger stress evaluations.",
            color = MutedText,
            fontSize = 12.sp,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        if (deployments.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(CardSurface)
                    .border(1.dp, BorderSlate, RoundedCornerShape(8.dp))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.CloudQueue,
                        contentDescription = null,
                        tint = MutedText,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "NO SITES DETECTED",
                        color = SpaceWhite,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "Build a static index or upload media files inside the Deployer tab to create peer contracts.",
                        color = MutedText,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                state = lazyListState,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(deployments, key = { it.id }) { site ->
                    SiteEntryCard(
                        site = site,
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}

@Composable
fun SiteEntryCard(
    site: HostingDeployment,
    viewModel: HostNetworkViewModel
) {
    val isStressTesting = viewModel.activeTrafficSiteId == site.id
    val storageGb = site.storageBytes / (1024.0 * 1024.0 * 1024.0)
    val bandwidthGb = site.bandwidthBytes / (1024.0 * 1024.0 * 1024.0)

    Card(
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = BorderStroke(1.dp, if (isStressTesting) SovereignGreen else BorderSlate),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Title Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = site.name,
                        color = SpaceWhite,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "IPNS: ${site.domainName}",
                        color = SovereignBlue,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                // Status chip
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isStressTesting) SovereignGreen.copy(alpha = 0.15f) else SovereignBlue.copy(alpha = 0.15f))
                        .border(1.dp, if (isStressTesting) SovereignGreen else SovereignBlue, RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (isStressTesting) "STRESS ACTIVE" else site.status,
                        color = if (isStressTesting) SovereignGreen else SovereignBlue,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Resource allocation rows
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ResourceGridBlock(label = "STORAGE", value = "${"%.1f".format(storageGb)} GB", icon = Icons.Outlined.Storage)
                ResourceGridBlock(label = "REPLICATION", value = "${site.replicationLevel} Nodes", icon = Icons.Outlined.Layers)
                ResourceGridBlock(label = "MONTHLY CASH", value = "${site.monthlyCostHost.toInt()} HOST", icon = Icons.Outlined.AutoGraph)
            }

            // Expanded panel showing custom realtime wave Canvas if Stress active
            if (isStressTesting) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "LIVE BANDWIDTH THROUGHPUT: ${"%.2f".format(viewModel.liveTrafficBytesSec / (1024.0 * 1024.0))} MB/s",
                    color = SovereignGreen,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                // The Custom Traffic Wave Grid drawing on canvas!
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(TerminalConsole)
                        .border(1.dp, BorderSlate, RoundedCornerShape(6.dp))
                ) {
                    RealtimeSignalCanvas(bytesSec = viewModel.liveTrafficBytesSec)
                }

                // Dynamic mini traffic logger
                Spacer(modifier = Modifier.height(6.dp))
                val logs = viewModel.liveTrafficLogs.value
                Card(
                    colors = CardDefaults.cardColors(containerColor = TerminalConsole),
                    border = BorderStroke(1.dp, BorderSlate),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(6.dp)) {
                        logs.takeLast(2).forEach { log ->
                            Text(
                                text = log,
                                color = MutedText,
                                fontSize = 8.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Footer Actions trigger row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                // Stress Button
                OutlinedButton(
                    onClick = { viewModel.toggleTrafficBurst(site.id, site.domainName) },
                    border = BorderStroke(1.dp, if (isStressTesting) CyberPink else SovereignGreen),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .height(34.dp)
                        .testTag("btn_traffic_${site.id}")
                ) {
                    Text(
                        text = if (isStressTesting) "HALT STRESS" else "STRESS TEST",
                        color = if (isStressTesting) CyberPink else SovereignGreen,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Decommission Site
                OutlinedButton(
                    onClick = { viewModel.decommissionSite(site.id, site.name) },
                    border = BorderStroke(1.dp, CyberPink),
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberPink),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("btn_delete_${site.id}")
                ) {
                    Text(
                        text = "DECOMMISSION",
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun ResourceGridBlock(
    label: String,
    value: String,
    icon: ImageVector
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MutedText,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column {
            Text(text = label, color = MutedText, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
            Text(text = value, color = SpaceWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
        }
    }
}

// Draw custom high-tech telemetry waves directly on Jetpack Compose Canvas
@Composable
fun RealtimeSignalCanvas(bytesSec: Long) {
    val waveOffset = rememberInfiniteTransition().animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "waveOffset"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        // Draw horizontal grid divider lines
        val gridCount = 4
        for (i in 1..gridCount) {
            val y = (height / (gridCount + 1)) * i
            drawLine(
                color = BorderSlate.copy(alpha = 0.5f),
                start = Offset(0f, y),
                end = Offset(width, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        // Draw the signal path wave
        val wavePath = Path()
        val amplitude = (15.dp.toPx() + (bytesSec / 5000000.0f).coerceAtMost(25.dp.toPx()))
        val frequency = 0.015f

        for (x in 0..width.toInt() step 4) {
            val sinVal = sin((x * frequency) - waveOffset.value)
            val y = height / 2f + sinVal * amplitude
            if (x == 0) {
                wavePath.moveTo(0f, y)
            } else {
                wavePath.lineTo(x.toFloat(), y)
            }
        }

        drawPath(
            path = wavePath,
            color = SovereignGreen,
            style = Stroke(width = 2.dp.toPx())
        )
    }
}


// =======================================================================
// PANEL 5. ANDROID NODE OPERATOR - MINER (Contribute phone capabilities)
// =======================================================================
@Composable
fun OperatorPanel(viewModel: HostNetworkViewModel) {
    val scrollState = rememberScrollState()
    val consoleListState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    // Keep console scrolled to bottom when active nodes are logging
    LaunchedEffect(viewModel.nodeConsoleLogs.value.size) {
        if (viewModel.nodeConsoleLogs.value.isNotEmpty()) {
            scope.launch {
                consoleListState.animateScrollToItem(viewModel.nodeConsoleLogs.value.size - 1)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        Text(
            text = "SOVEREIGN NODE HARVESTER",
            color = SpaceWhite,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
        Text(
            text = "Convert localized file spaces and network bands to mine persistent HOST tokens.",
            color = MutedText,
            fontSize = 12.sp,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Harvesting Node Control Panel Switch
        Card(
            colors = CardDefaults.cardColors(containerColor = CardSurface),
            border = BorderStroke(1.dp, if (viewModel.isNodeRunning) SovereignGreen else BorderSlate),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (viewModel.isNodeRunning) "DAEMON STATUS: OPERATIONAL" else "DAEMON STATUS: STOPPED",
                            color = if (viewModel.isNodeRunning) SovereignGreen else SpaceWhite,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Miner Thread: ${if (viewModel.isNodeRunning) "Mining active block yields" else "Off-chain"}",
                            color = MutedText,
                            fontSize = 10.sp
                        )
                    }

                    Switch(
                        checked = viewModel.isNodeRunning,
                        onCheckedChange = { viewModel.toggleNodeRunning() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CyberSlateBg,
                            checkedTrackColor = SovereignGreen,
                            uncheckedThumbColor = MutedText,
                            uncheckedTrackColor = BorderSlate
                        ),
                        modifier = Modifier.testTag("node_miners_switch")
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Sliders configuring how much memory/storage is sacrificed!
                Text(text = "CONVERTIBLE DEVICE LIMITS", color = SovereignBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                Spacer(modifier = Modifier.height(10.dp))

                // Memory configuration
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "Contributed Storage Space", color = SpaceWhite, fontSize = 12.sp)
                    Text(
                        text = "${viewModel.nodeStorageContributedGb.toInt()} GB",
                        color = SovereignGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Slider(
                    value = viewModel.nodeStorageContributedGb,
                    onValueChange = { if (!viewModel.isNodeRunning) viewModel.nodeStorageContributedGb = it },
                    valueRange = 10f..500f,
                    enabled = !viewModel.isNodeRunning,
                    colors = SliderDefaults.colors(
                        thumbColor = SovereignGreen,
                        activeTrackColor = SovereignGreen,
                        inactiveTrackColor = BorderSlate,
                        disabledThumbColor = MutedText,
                        disabledActiveTrackColor = MutedText
                    )
                )

                // Bandwidth limits
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "Allowed Bandwidth Share Cap", color = SpaceWhite, fontSize = 12.sp)
                    Text(
                        text = "${viewModel.nodeBandwidthContributedGb.toInt()} GB",
                        color = SovereignBlue,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Slider(
                    value = viewModel.nodeBandwidthContributedGb,
                    onValueChange = { if (!viewModel.isNodeRunning) viewModel.nodeBandwidthContributedGb = it },
                    valueRange = 50f..1000f,
                    enabled = !viewModel.isNodeRunning,
                    colors = SliderDefaults.colors(
                        thumbColor = SovereignBlue,
                        activeTrackColor = SovereignBlue,
                        inactiveTrackColor = BorderSlate,
                        disabledThumbColor = MutedText,
                        disabledActiveTrackColor = MutedText
                    )
                )

                if (viewModel.isNodeRunning) {
                    Text(
                        text = "🔒 Unlock parameters to reconfigure limits.",
                        color = SovereignAmber,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // Miner Yield Ticker telemetry counters
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                border = BorderStroke(1.dp, BorderSlate),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(text = "NODE UPTIME", color = MutedText, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    Text(
                        text = formatDuration(viewModel.nodeUptimeSec),
                        color = SovereignBlue,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                border = BorderStroke(1.dp, BorderSlate),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(text = "EARNED YIELDS", color = MutedText, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    Text(
                        text = "+%.5f HOST".format(viewModel.nodeEarningsHostAccumulated),
                        color = SovereignGreen,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // Live Console log terminal feed
        Text(text = "LIVE NODE COMMUNICATIONS PROCESSOR LOGS", color = SovereignBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(bottom = 6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, BorderSlate, RoundedCornerShape(8.dp))
                .background(TerminalConsole)
                .padding(10.dp)
        ) {
            LazyColumn(
                state = consoleListState,
                modifier = Modifier.fillMaxSize()
            ) {
                items(viewModel.nodeConsoleLogs.value) { log ->
                    Text(
                        text = log,
                        color = if (log.contains("MINER LEDGER")) SovereignGreen else MutedText,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(vertical = 1.dp)
                    )
                }
            }
        }
    }
}

fun formatDuration(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return "%02d:%02d:%02d".format(h, m, s)
}


// =========================================================================
// PANEL 6. GLOBAL PROVIDERS MARKETPLACE (Browse decentralized nodes)
// =========================================================================
@Composable
fun MarketplacePanel(
    viewModel: HostNetworkViewModel,
    providers: List<HostingProvider>,
    peers: List<PeerNode>
) {
    var filterType by remember { mutableStateOf("All") }
    val filteredProviders = if (filterType == "All") providers else providers.filter { it.type == filterType }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "DECENTRAL HOST PROVIDERS",
            color = SpaceWhite,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
        Text(
            text = "Compare storage fees, audited reliability reviews, and select target routing hosts.",
            color = MutedText,
            fontSize = 12.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // Horizon Filter row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("All", "Storage-Optimized", "General Purpose", "Compute-Optimized", "High-Availability").forEach { type ->
                val active = filterType == type
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (active) SovereignGreen else BorderSlate)
                        .clickable { filterType = type }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = type,
                        color = if (active) CyberSlateBg else SpaceWhite,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Grid of available providers list
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filteredProviders, key = { it.id }) { provider ->
                ProviderMarketCard(
                    provider = provider,
                    isSelected = viewModel.selectedProviderId == provider.id,
                    onSelect = { viewModel.selectedProviderId = provider.id }
                )
            }
        }
    }
}

@Composable
fun ProviderMarketCard(
    provider: HostingProvider,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = BorderStroke(1.dp, if (isSelected) SovereignGreen else BorderSlate),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = provider.name,
                        color = SpaceWhite,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Place,
                            contentDescription = null,
                            tint = MutedText,
                            modifier = Modifier.size(10.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = provider.region, color = MutedText, fontSize = 10.sp)
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isSelected) SovereignGreen.copy(alpha = 0.15f) else BorderSlate)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (isSelected) "SELECTED BASE" else "SELECT",
                        color = if (isSelected) SovereignGreen else SpaceWhite,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Sub details metrics block
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                ProviderMetricItem(label = "UPTIME", value = "${"%.2f".format(provider.uptimePct)}%", color = SovereignGreen)
                ProviderMetricItem(label = "STORAGE COST", value = "${provider.storageRate} H/GB", color = SovereignBlue)
                ProviderMetricItem(label = "REPUTATION", value = "${(provider.reputation * 100).toInt()}%", color = SovereignAmber)
            }

            Spacer(modifier = Modifier.height(1.dp))
            HorizontalDivider(color = BorderSlate, thickness = 1.dp, modifier = Modifier.padding(vertical = 8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(SovereignGreen)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Node Class: ${provider.type} - Encrypted P2P replication enabled.",
                    color = MutedText,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
fun ProviderMetricItem(label: String, value: String, color: Color) {
    Column {
        Text(text = label, color = MutedText, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
        Text(text = value, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
    }
}


// =========================================================================
// PANEL 7. LEDGER WALLET & BILLING ENGINE (Convertors and Invoice lists)
// =========================================================================
@Composable
fun WalletPanel(
    viewModel: HostNetworkViewModel,
    walletHistory: List<WalletLedger>,
    invoices: List<BillingInvoice>,
    hostBal: Double,
    btcBal: Double,
    usdBal: Double
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        // Section Description
        Text(
            text = "SOVEREIGN LEDGER & BILLING",
            color = SpaceWhite,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
        Text(
            text = "Secure local fiat ramps, Bitcoin balances, HOST resources metering settlement, and invoice schedules.",
            color = MutedText,
            fontSize = 12.sp,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Balance Cards grid
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BalanceCardItem(title = "HOST UNITS", value = "%.2f".format(hostBal), color = SovereignGreen, icon = Icons.Default.Hexagon, modifier = Modifier.weight(1f))
            BalanceCardItem(title = "COLLATERAL BTC", value = "%.5f".format(btcBal), color = SovereignAmber, icon = Icons.Default.CurrencyBitcoin, modifier = Modifier.weight(1.1f))
            BalanceCardItem(title = "STABLE USD", value = "$%.2f".format(usdBal), color = SovereignBlue, icon = Icons.Default.AttachMoney, modifier = Modifier.weight(1f))
        }

        // Settle Invoices check panel
        Card(
            colors = CardDefaults.cardColors(containerColor = CardSurface),
            border = BorderStroke(1.dp, BorderSlate),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "PENDING LEASE INVOICES",
                    color = SovereignBlue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(bottom = 10.dp)
                )

                if (invoices.isEmpty()) {
                    Text(text = "No recorded invoices. Standing leases green.", color = MutedText, fontSize = 11.sp)
                } else {
                    invoices.forEach { invoice ->
                        InvoiceItemLine(invoice = invoice, hostBal = hostBal, onPay = {
                            viewModel.performInvoicePayment(invoice.id, invoice.totalCost)
                        })
                        HorizontalDivider(color = BorderSlate.copy(alpha = 0.5f), thickness = 1.dp, modifier = Modifier.padding(vertical = 6.dp))
                    }
                }
            }
        }

        // Token Conversion Forms
        Card(
            colors = CardDefaults.cardColors(containerColor = CardSurface),
            border = BorderStroke(1.dp, BorderSlate),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "SWAP AND MINT HOST UTILITY",
                    color = SovereignBlue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Choices
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (viewModel.modalDepositAsset == "BTC") SovereignAmber.copy(alpha = 0.15f) else BorderSlate)
                            .border(1.dp, if (viewModel.modalDepositAsset == "BTC") SovereignAmber else BorderSlate, RoundedCornerShape(6.dp))
                            .clickable { viewModel.modalDepositAsset = "BTC" }
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "Swap Bitcoin", color = if (viewModel.modalDepositAsset == "BTC") SovereignAmber else SpaceWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (viewModel.modalDepositAsset == "USD") SovereignBlue.copy(alpha = 0.15f) else BorderSlate)
                            .border(1.dp, if (viewModel.modalDepositAsset == "USD") SovereignBlue else BorderSlate, RoundedCornerShape(6.dp))
                            .clickable { viewModel.modalDepositAsset = "USD" }
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "Swap Stable USD", color = if (viewModel.modalDepositAsset == "USD") SovereignBlue else SpaceWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Quantity Text fields
                OutlinedTextField(
                    value = viewModel.modalDepositQty,
                    onValueChange = { viewModel.modalDepositQty = it },
                    label = { Text("Transfer collateral quantity") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .testTag("swap_qty_input"),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SovereignGreen,
                        unfocusedBorderColor = BorderSlate,
                        focusedTextColor = SpaceWhite,
                        unfocusedTextColor = SpaceWhite
                    )
                )

                // Live dynamic math feedback
                val rate = if (viewModel.modalDepositAsset == "BTC") 24000.0 else 10.0
                val qtyVal = viewModel.modalDepositQty.toDoubleOrNull() ?: 0.0
                val estHost = qtyVal * rate

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Converted Yield:", color = MutedText, fontSize = 11.sp)
                    Text(
                        text = "${"%.2f".format(estHost)} HOST",
                        color = SovereignGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Button(
                    onClick = { viewModel.depositAsset(viewModel.modalDepositAsset, viewModel.modalDepositQty) },
                    colors = ButtonDefaults.buttonColors(containerColor = SovereignGreen),
                    enabled = !viewModel.isDepositingState && qtyVal > 0,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .testTag("btn_swap_confirm")
                ) {
                    Text(
                        text = if (viewModel.isDepositingState) "MINING BLOCK WRAPPERS..." else "CONFIRM SWAP",
                        color = CyberSlateBg,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // Wallet ledger chronological transaction audit logs
        Text(text = "CRYPTOGRAPHIC BLOCKCHAIN LEDGER AUDIT", color = SovereignBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(bottom = 6.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = CardSurface),
            border = BorderStroke(1.dp, BorderSlate),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                walletHistory.forEach { log ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = log.description, color = SpaceWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = SimpleDateFormat("HH:mm:ss dd-MMM-yyyy", Locale.US).format(Date(log.timestamp)),
                                color = MutedText,
                                fontSize = 8.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        val isDeposit = log.type == "DEPOSIT" || log.type == "REWARD"
                        val plusMinus = if (isDeposit) "+" else ""
                        val textCol = if (isDeposit) SovereignGreen else CyberPink
                        Text(
                            text = "$plusMinus${"%.2f".format(log.amount)} ${log.asset}",
                            color = textCol,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    HorizontalDivider(color = BorderSlate.copy(alpha = 0.5f), thickness = 1.dp, modifier = Modifier.padding(vertical = 6.dp))
                }
            }
        }
    }
}

@Composable
fun BalanceCardItem(
    title: String,
    value: String,
    color: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = BorderStroke(1.dp, BorderSlate),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = title, color = MutedText, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
            Text(
                text = value,
                color = color,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun InvoiceItemLine(
    invoice: BillingInvoice,
    hostBal: Double,
    onPay: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = invoice.siteName, color = SpaceWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(text = "${invoice.billingPeriod} - Lease Cost Schedule", color = MutedText, fontSize = 9.sp)
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "${invoice.totalCost.toInt()} HOST",
                color = SovereignGreen,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )

            if (invoice.isPaid) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(SovereignGreen.copy(alpha = 0.15f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(text = "SETTLED", color = SovereignGreen, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = onPay,
                    colors = ButtonDefaults.buttonColors(containerColor = SovereignBlue),
                    shape = RoundedCornerShape(4.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    enabled = hostBal >= invoice.totalCost,
                    modifier = Modifier.height(28.dp).testTag("btn_pay_invoice_${invoice.id}")
                ) {
                    Text(text = "PAY", color = CyberSlateBg, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}


// =========================================================================
// PANEL 8. SOVEREIGN AI TERMINAL (The Gemini P2P System Architect co-pilot)
// =========================================================================
@Composable
fun AiTerminalPanel(viewModel: HostNetworkViewModel) {
    val scrollState = rememberScrollState()
    val chatListState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    // Autoscroll chat history as messages respond
    val chatHistory = viewModel.aiChatHistory.value
    LaunchedEffect(chatHistory.size) {
        if (chatHistory.isNotEmpty()) {
            scope.launch {
                chatListState.animateScrollToItem(chatHistory.size - 1)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "P2P DISTRIBUTED SYSTEMS ADVISOR",
            color = SpaceWhite,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
        Text(
            text = "Ask Gemini system equations, peer optimization formulas, network scaling models, or security details.",
            color = MutedText,
            fontSize = 11.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // Chat logs viewport weight panel
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, BorderSlate, RoundedCornerShape(8.dp))
                .background(TerminalConsole)
                .padding(8.dp)
        ) {
            if (chatHistory.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Terminal,
                        contentDescription = null,
                        tint = MutedText,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "TERMINAL SYSTEM INTEGRITY SECURE",
                        color = SovereignGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "Select one of the sample systemic questions below or input custom queries to prompt the model.",
                        color = MutedText,
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp).padding(top = 4.dp)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Easy click triggers
                    QuickTriggerPrompt(text = "Explain the 10-year security blueprint.", onClick = {
                        viewModel.aiQuery = "Explain the 10-year security blueprint of P2P Node encryption."
                    })
                    QuickTriggerPrompt(text = "How are HOST providers rewarded?", onClick = {
                        viewModel.aiQuery = "How are HOST storage providers rewarded dynamically?"
                    })
                }
            } else {
                LazyColumn(
                    state = chatListState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(chatHistory) { entry ->
                        ChatBubbleItem(question = entry.first, answer = entry.second)
                    }

                    if (viewModel.isAiLoading) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.Start,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    color = SovereignGreen,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(text = "AI System Architect calculations executing...", color = MutedText, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Input forms row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = viewModel.aiQuery,
                onValueChange = { viewModel.aiQuery = it },
                placeholder = { Text("Input architect queries...", fontSize = 11.sp, color = MutedText) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_prompt_input"),
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = SpaceWhite),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SovereignGreen,
                    unfocusedBorderColor = BorderSlate,
                    focusedContainerColor = TerminalConsole,
                    unfocusedContainerColor = TerminalConsole
                )
            )

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = { viewModel.submitAiAdvisorQuery() },
                enabled = viewModel.aiQuery.isNotBlank() && !viewModel.isAiLoading,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (viewModel.aiQuery.isNotBlank()) SovereignGreen else BorderSlate)
                    .size(46.dp)
                    .testTag("btn_send_ai_query")
            ) {
                Icon(
                    imageVector = Icons.Default.Send,
                    contentDescription = "Submit query",
                    tint = if (viewModel.aiQuery.isNotBlank()) CyberSlateBg else MutedText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun QuickTriggerPrompt(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(4.dp))
            .border(1.dp, BorderSlate, RoundedCornerShape(4.dp))
            .background(CardSurface)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(text = text, color = SovereignGreen, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
    }
}

@Composable
fun ChatBubbleItem(question: String, answer: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        // User Question
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(SovereignBlue.copy(alpha = 0.15f))
                    .padding(8.dp)
            ) {
                Text(text = "Q: $question", color = SovereignBlue, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // AI Answer Block
        if (answer.isNotBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(CardSurface)
                        .padding(8.dp)
                ) {
                    Text(text = answer, color = SpaceWhite, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}
