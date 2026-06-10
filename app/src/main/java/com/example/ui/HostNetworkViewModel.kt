package com.example.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.api.GeminiClient
import com.example.data.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.random.Random

class HostNetworkViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = HostingRepository(db.hostingDao())

    val deployments: StateFlow<List<HostingDeployment>> = repository.deployments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val providers: StateFlow<List<HostingProvider>> = repository.providers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val walletHistory: StateFlow<List<WalletLedger>> = repository.walletHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val peers: StateFlow<List<PeerNode>> = repository.peers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val invoices: StateFlow<List<BillingInvoice>> = repository.invoices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Computed Balances from Database Ledger (Blockchain emulation) ---
    val hostBalance: StateFlow<Double> = walletHistory.map { list ->
        list.filter { it.asset == "HOST" }.sumOf { it.amount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val btcBalance: StateFlow<Double> = walletHistory.map { list ->
        list.filter { it.asset == "BTC" }.sumOf { it.amount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val usdBalance: StateFlow<Double> = walletHistory.map { list ->
        list.filter { it.asset == "USD" }.sumOf { it.amount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // --- Tab Navigation ---
    var activeTab by mutableStateOf("deployer")

    // --- Deployment Engine Parameters (Form state) ---
    var draftName by mutableStateOf("Sovereign Wiki V2")
    var draftDomain by mutableStateOf("sowiki.host")
    var draftStorageGb by mutableStateOf(2.0f)
    var draftBandwidthGb by mutableStateOf(40.0f)
    var draftComputeType by mutableStateOf("Static HTML Engine") // "Static HTML Engine", "Serverless API Node", "AI Agent Workers"
    var draftReplication by mutableStateOf(3)
    var selectedProviderId by mutableStateOf("northern_storage")
    var draftMarkdown by mutableStateOf("<h1>Sovereign Web Space</h1>\n<p>Published peer-to-peer on Host Network.</p>")
    
    // Deployment Progress Stepper
    var isDeploying by mutableStateOf(false)
    var deploymentStep by mutableStateOf(0) // 0: Idle, 1: Estimating Cost, 2: Reserving Token Balance, 3: Cryptographic Packaging, 4: Distributing to Swarm, 5: Completed
    var deploymentStatusText by mutableStateOf("")

    // -- Live Traffic Peak Generator State --
    var activeTrafficSiteId by mutableStateOf<Int?>(null)
    var liveTrafficBytesSec by mutableStateOf(0L)
    var liveTrafficLogs = mutableStateOf<List<String>>(emptyList())
    private var trafficJob: Job? = null

    // --- Android Node Operator Server Simulator ---
    var isNodeRunning by mutableStateOf(false)
    var nodeStorageContributedGb by mutableStateOf(50.0f)
    var nodeBandwidthContributedGb by mutableStateOf(200.0f)
    var nodeUptimeSec by mutableStateOf(0L)
    var nodeEarningsHostAccumulated by mutableStateOf(0.0)
    var nodeConsoleLogs = mutableStateOf<List<String>>(emptyList())
    private var nodeJob: Job? = null

    // --- Wallet Conversions Form ---
    var modalDepositAsset by mutableStateOf("BTC") // "BTC" or "USD"
    var modalDepositQty by mutableStateOf("0.02")
    var isDepositingState by mutableStateOf(false)

    // --- Gemini AI Sovereign Advisor ---
    var aiQuery by mutableStateOf("What are the architectural formulas for calculating bandwidth-to-token yields of global node pools?")
    var isAiLoading by mutableStateOf(false)
    var aiChatHistory = mutableStateOf<List<Pair<String, String>>>(emptyList())

    init {
        viewModelScope.launch {
            // Seed database with standard components on fresh startup
            repository.seedDatabaseIfEmpty()
            
            // Add introductory logs to simulated peer terminal and operator console
            addNodeLog("SYSTEM: Host Sovereign client v1.1.2 initialized successfully.")
            addNodeLog("SYSTEM: Cryptographic hardware wallet link SECURE.")
            addNodeLog("INFO: Standing by for hosting node commands.")
        }
    }

    // --- Deployment Action ---
    fun startDeploymentTimeline(onFinished: () -> Unit) {
        if (isDeploying) return
        isDeploying = true
        deploymentStep = 1
        deploymentStatusText = "INITIATING RESOURCE COST ASSESSMENT..."

        viewModelScope.launch {
            // Step 1: Estimating Cost
            delay(1200)
            val computedCost = calculateDeploymentCost(draftStorageGb, draftBandwidthGb, draftReplication)
            deploymentStep = 2
            deploymentStatusText = "RESERVING $computedCost HOST UTILITY CREDITS (LEDGER CONTRACT)..."

            // Check if user has sufficient HOST credits
            val currentBalance = hostBalance.value
            if (currentBalance < computedCost) {
                deploymentStatusText = "ABORTED: Insufficient HOST credit balance ($currentBalance < $computedCost). Please convert BTC or USD in Wallet panel!"
                isDeploying = false
                return@launch
            }

            // Step 2: Reserving Balance
            delay(1500)
            deploymentStep = 3
            deploymentStatusText = "PACKAGING STATIC BUNDLE AND SIGNING WITH SHARD PRE-KEYS..."

            // Step 3: Cryptographic Packaging
            delay(1500)
            deploymentStep = 4
            deploymentStatusText = "DISTRIBUTING SEED SHARDS TO P2P REPLICATION NODES..."

            // Step 4: Swarm mirroring
            delay(1800)
            deploymentStep = 5
            deploymentStatusText = "DEPLOYMENT INJECTED INTO GENESIS BLOCK. PUBLISH RESOLVED."
            isDeploying = false

            // Write deployment entity into Room SQLite Database
            val newSite = HostingDeployment(
                name = draftName,
                domainName = draftDomain,
                storageBytes = (draftStorageGb * 1024 * 1024 * 1024).toLong(),
                bandwidthBytes = (draftBandwidthGb * 1024 * 1024 * 1024).toLong(),
                computeWorkload = draftComputeType,
                replicationLevel = draftReplication,
                monthlyCostHost = computedCost,
                providerId = selectedProviderId,
                status = "PUBLISHED",
                textContent = draftMarkdown
            )
            val insertedId = repository.insertDeployment(newSite)

            // Deduct cost from wallet balance
            repository.insertTransaction(
                WalletLedger(
                    type = "SPEND",
                    asset = "HOST",
                    amount = -computedCost,
                    hostEquivalent = -computedCost,
                    description = "Contract Lease: '${draftName}' (${draftDomain})"
                )
            )

            // Trigger an invoice record to show active accounting
            repository.insertInvoice(
                BillingInvoice(
                    siteId = insertedId.toInt(),
                    siteName = draftName,
                    billingPeriod = "Current Cycle Cluster",
                    storageCost = computedCost * 0.3,
                    bandwidthCost = computedCost * 0.4,
                    computeCost = computedCost * 0.2,
                    replicationCost = computedCost * 0.1,
                    totalCost = computedCost,
                    isPaid = true,
                    dueDate = System.currentTimeMillis() + 86400000 * 30
                )
            )

            // Reset deployment steps and invoke finish
            delay(1000)
            deploymentStep = 0
            onFinished()
        }
    }

    fun calculateDeploymentCost(storageGb: Float, bandwidthGb: Float, replication: Int): Double {
        // Simple formula modeling Web3 utility token supply valuation
        val baseStorageCost = storageGb * 2.5
        val baseBandwidthCost = bandwidthGb * 0.4
        return (baseStorageCost + baseBandwidthCost) * (1.0 + (replication - 1) * 0.25)
    }

    // --- Direct Wallet Deposits simulator ---
    fun depositAsset(asset: String, qtyText: String) {
        val qty = qtyText.toDoubleOrNull() ?: return
        if (qty <= 0) return

        isDepositingState = true
        viewModelScope.launch {
            delay(1200) // Emulate blockchain latency check
            val rate = if (asset == "BTC") 24000.0 else 10.0 // Custom host conversions
            val hostYield = qty * rate

            // Add the asset transfer transaction (e.g., +0.02 BTC)
            repository.insertTransaction(
                WalletLedger(
                    type = "DEPOSIT",
                    asset = asset,
                    amount = qty,
                    hostEquivalent = hostYield,
                    description = "Direct block conversion of external $asset collateral"
                )
            )

            // Add corresponding HOST utility credits in the ledger
            repository.insertTransaction(
                WalletLedger(
                    type = "DEPOSIT",
                    asset = "HOST",
                    amount = hostYield,
                    hostEquivalent = hostYield,
                    description = "Minted utility credits from $asset swap"
                )
            )

            isDepositingState = false
            modalDepositQty = "0.01" // Reset
        }
    }

    // --- Node Operator Simulation Core ---
    fun toggleNodeRunning() {
        if (isNodeRunning) {
            // Stop
            isNodeRunning = false
            nodeJob?.cancel()
            nodeJob = null
            addNodeLog("STOP: Node operations deactivated. Storage pool unmounted.")
        } else {
            // Start
            isNodeRunning = true
            addNodeLog("START: Activating Android Node client daemon...")
            addNodeLog("INFO: Local directory mount '/host_p2p_pool/' verified. Allocated ${nodeStorageContributedGb}GB.")
            addNodeLog("INFO: P2P Network protocol interface bounds bound to interface wlan0.")
            addNodeLog("SEARCHING: Looking for seeds or bootstraps in the global chain...")

            nodeJob = viewModelScope.launch {
                var ticks = 0
                while (isNodeRunning) {
                    delay(1000)
                    ticks++
                    nodeUptimeSec++

                    // Generate logging events representing interesting peer communication
                    val logOptions = listOf(
                        "PEER: Connected to node 192.168.0.42. Verifying key identities...",
                        "LEDGER: Validated integrity of block height #${14299 + ticks / 5}",
                        "METRICS: Bandwidth contributed 1.2MB/s. Current CPU utilization: 4.2%",
                        "REPLICATION: Received storage chunk block UUID_b8df9_f92... written successfully to core.",
                        "PROOF: Executing localized storage heartbeat challenge...",
                        "REPLY: Challenge SHA256 verified in 2.1ms. Node reputation updated: 0.999",
                        "BILLING: Metered resource ticks uploaded to EuroNode client swarm."
                    )

                    if (Random.nextInt(5) == 1) {
                        addNodeLog(logOptions.random())
                    }

                    // Earn HOST credits incrementally based on host capabilities
                    val baseEarningRateSec = 0.002 * (nodeStorageContributedGb / 10.0) * (nodeBandwidthContributedGb / 50.0)
                    val earned = baseEarningRateSec * 1.15
                    nodeEarningsHostAccumulated += earned

                    // Every 15 seconds, automatically bundle earnings and insert them into the actual persistent database!
                    if (ticks % 15 == 0) {
                        val earningInt = (nodeEarningsHostAccumulated * 100).toInt() / 100.0
                        if (earningInt > 0.1) {
                            repository.insertTransaction(
                                WalletLedger(
                                    type = "REWARD",
                                    asset = "HOST",
                                    amount = earningInt,
                                    hostEquivalent = earningInt,
                                    description = "Android Node Miner rewards: Storage/Bandwidth contribution cluster #${ticks}"
                                )
                            )
                            addNodeLog("MINER LEDGER: Successfully settled +$earningInt HOST to wallet.")
                            // Reset local visual counter slightly to show transfer to balance
                            nodeEarningsHostAccumulated -= earningInt
                        }
                    }
                }
            }
        }
    }

    private fun addNodeLog(message: String) {
        val currentLogs = nodeConsoleLogs.value.toMutableList()
        currentLogs.add("[${System.currentTimeMillis() % 1000000}] $message")
        if (currentLogs.size > 80) currentLogs.removeAt(0)
        nodeConsoleLogs.value = currentLogs
    }

    // --- Dynamic Traffic Simulator ---
    fun toggleTrafficBurst(siteId: Int, domain: String) {
        if (activeTrafficSiteId == siteId) {
            // Stop
            activeTrafficSiteId = null
            liveTrafficBytesSec = 0L
            trafficJob?.cancel()
            trafficJob = null
            addTrafficLog("TRAFFIC_GEN: Stress workload offloaded.")
        } else {
            // Start
            activeTrafficSiteId = siteId
            addTrafficLog("TRAFFIC_GEN: Initiating traffic injection stress test on '$domain'")
            addTrafficLog("INFO: Scaling virtual user concurrent pool from 100 to 5000 requests/sec...")

            trafficJob = viewModelScope.launch {
                while (activeTrafficSiteId == siteId) {
                    delay(800)
                    val concurrentUsers = Random.nextInt(2000, 8000)
                    // Compute bytes transferred
                    val transferRate = concurrentUsers * Random.nextLong(2000L, 10000L) // bytes per sec
                    liveTrafficBytesSec = transferRate

                    // Write logs
                    val logs = listOf(
                        "GET /index.html 200 OK - peer direct route Reykjavik [${concurrentUsers / 3} concurrent]",
                        "GET /assets/main.js 200 OK - peer direct route Dublin [${concurrentUsers / 4} concurrent]",
                        "API /billing/calculate 200 OK - direct core execution in Atlantic-Fibre-Hub",
                        "METERED: Billing engine reports bandwidth consumption: +${(transferRate / (1024 * 1024)) / 10.0} HOST credits aggregated."
                    )
                    addTrafficLog(logs.random())
                }
            }
        }
    }

    private fun addTrafficLog(msg: String) {
        val cl = liveTrafficLogs.value.toMutableList()
        cl.add("[TRF] $msg")
        if (cl.size > 25) cl.removeAt(0)
        liveTrafficLogs.value = cl
    }

    // --- Settle/Pay Invoices ---
    fun performInvoicePayment(invoiceId: Int, cost: Double) {
        viewModelScope.launch {
            val balance = hostBalance.value
            if (balance < cost) {
                // Insufficient HOST
                return@launch
            }

            // Deduct cost from wallet
            repository.insertTransaction(
                WalletLedger(
                    type = "SPEND",
                    asset = "HOST",
                    amount = -cost,
                    hostEquivalent = -cost,
                    description = "Paid Invoice settlement cluster #$invoiceId"
                )
            )

            // Mark paid in database
            repository.payInvoice(invoiceId)
        }
    }

    // --- Delete Site ---
    fun decommissionSite(id: Int, siteName: String) {
        viewModelScope.launch {
            repository.deleteDeployment(id)
            repository.insertTransaction(
                WalletLedger(
                    type = "DEPOSIT",
                    asset = "HOST",
                    amount = 20.0, // Reclaim partial collateral
                    hostEquivalent = 20.0,
                    description = "Decommissioned site '$siteName'. Reclaimed locked lease collateral"
                )
            )
        }
    }

    // --- Gemini AI Sovereign Co-Pilot Call ---
    fun submitAiAdvisorQuery() {
        val query = aiQuery.trim()
        if (query.isBlank() || isAiLoading) return

        isAiLoading = true
        // Add User query to chat
        val currentHistory = aiChatHistory.value.toMutableList()
        currentHistory.add(Pair(query, "")) // Blank placeholder for AI response
        aiChatHistory.value = currentHistory
        val activeIndex = currentHistory.size - 1

        viewModelScope.launch {
            val prompt = """
                The user has submitted an architectural distributed systems / web 3.0 question: "$query"
                
                Please reply in the tone of an expert sovereign cloud-native systems architect, cryptography specialist, and Web 3.0 economist.
                Keep your answer highly technical but clear, referencing peer latency mitigation, economic token inflation structures, consensus storage proofs, metadata tables, or sovereign cloud nodes.
                Limit the response to 3-4 professional, concise paragraphs. Do not mention system-internal prompt codes. Use markdown spacing beautifully.
            """.trimIndent()

            val systemPrompt = """
                You are the Sovereign Network distributed systems co-pilot architect, embedded inside the browser dashboard shell of the HOST NETWORK system.
                The HOST NETWORK is an AWS + Cloudflare + Bitcoin Wallet sovereign replacement built of peer browser daemon nodes.
                HOST is the metered resource utility token.
                Provide expert, highly descriptive, structured, and factual systems details.
            """.trimIndent()

            val rawReply = GeminiClient.askGemini(prompt, systemPrompt)

            val finalizedReply = if (rawReply == "STANDBY") {
                // High-fidelity fallback knowledge engine in case API key is unconfigured or offline
                generateOfflineKnowledgeResponse(query)
            } else if (rawReply.startsWith("FAIL_NETWORK")) {
                "**[NETWORK STANDBY COMPILER INTERRUPT]**\n\nDirect cloud gateway reported connectivity blocks. Engaging localized browser-native knowledge library:\n\n${generateOfflineKnowledgeResponse(query)}"
            } else {
                rawReply
            }

            // Update state safely
            val updatedHistory = aiChatHistory.value.toMutableList()
            updatedHistory[activeIndex] = Pair(query, finalizedReply)
            aiChatHistory.value = updatedHistory

            isAiLoading = false
            aiQuery = "" // Clear input field
        }
    }

    // High fidelity offline-engine modeling Web 3.0 browser-native cloud specifications
    private fun generateOfflineKnowledgeResponse(query: String): String {
        val lower = query.lowercase()
        return when {
            lower.contains("pricing") || lower.contains("inflation") || lower.contains("cost") || lower.contains("token") -> """
                **Sovereign Tokenomics Pricing & Dynamic Resource Settlement Model**
                
                1. **Dynamic Elastic Supply**: The HOST utility core represents the physical volume of resources aggregated globally on connected peer browser networks. Tokens are minted as miners verify hard cryptographic node storage proofs (Proofs-of-Uptime-and-Storage-Density) and burned as clients deploy containerized HTML/JS apps or request API streams.
                
                2. **Gas & Metering Architecture**: Every single network asset (index.html, video, application snapshots, API functions) triggers a sub-penny metered transaction code. Billing is verified directly on-client by a low-footprint WASM Virtual Storage Engine, settling balance swaps every epoch directly through browser wallets.
                
                3. **Mitigating Speculative Inflation**: Traditional tokens encounter extreme speculative volatility. HOST avoids this by pegging resource bundles to a relative resource pool model (e.g. 1 HOST strictly maps to 100MB month-round storage or 2GB high-availability edge routing bandwidth), encouraging structural price-stability.
            """.trimIndent()
            
            lower.contains("architecture") || lower.contains("p2p") || lower.contains("peer") || lower.contains("rust") || lower.contains("node") -> """
                **Host Network Core Node & P2P Routing Architecture**
                
                1. **Browser-Native Rust Daemon**: The node storage and compute kernel is compiled into WebAssembly which mounts local browser sandbox storage (IndexedDB wrapped via native directory links). Communication runs on an encrypted Noise-protocol peer state ledger utilizing Libp2p with Kademlia DHT for provider routing checks.
                
                2. **Consensus Cryptographic Proofs**: Storage providers must periodically respond to random SHA-256 seed challenges. If their localized browser-sandbox fails to serve the required verified shard bytes under a 50ms latency cap, their node reputation state degrades, and the peer router automatically replicates the loss across stable regional nodes (such as *Northern Storage* or *EuroNode*).
                
                3. **Zero-Trust Replication**: Files are shredded into encrypted chunk layers using Reed-Solomon erasure coding. Even if an individual node operator is adversarial or decompiles local sandbox caches, they only possess encrypted random chunks, maintaining total decentralized privacy and security.
            """.trimIndent()

            else -> """
                **Host Network Sovereign Web 3.0 Platform Blueprint**
                
                1. **Decentralized Provisioning**: We bypass centralized hyper-scale cloud points entirely. By distributing containerized serverless tasks and static content arrays across standard browser client slots (Android, Desktop, DeX, IoT), application deployment becomes serverless and native to the web layer itself.
                
                2. **Settlement Matrix**: Balance layers support cross-chain bridge conversions directly from native Bitcoin (via LN hashes), USD/EUR fiat corridors, and native HOST metered storage units, with automated escrow and localized invoicing metrics.
                
                3. **Ten-Year Scalability Path**: Phase 1 introduces static caching and CDN networks. Phase 2 extends browser environments to execute serverless WASM container workflows. Phase 3 unites millions of global screen hosts to create an autonomous, sovereign computational network resistant to traditional backbone choking.
            """.trimIndent()
        }
    }
}

// factory configuration to instantiate viewmodel with Android application context
class HostNetworkViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HostNetworkViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return HostNetworkViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
