package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class HostingRepository(private val hostingDao: HostingDao) {

    val deployments: Flow<List<HostingDeployment>> = hostingDao.getAllDeployments()
    val providers: Flow<List<HostingProvider>> = hostingDao.getAllProviders()
    val walletHistory: Flow<List<WalletLedger>> = hostingDao.getWalletHistory()
    val peers: Flow<List<PeerNode>> = hostingDao.getPeers()
    val invoices: Flow<List<BillingInvoice>> = hostingDao.getAllInvoices()

    suspend fun getDeploymentById(id: Int): HostingDeployment? = hostingDao.getDeploymentById(id)

    suspend fun insertDeployment(deployment: HostingDeployment): Long = 
        hostingDao.insertDeployment(deployment)

    suspend fun updateDeploymentStatus(id: Int, status: String) = 
        hostingDao.updateDeploymentStatus(id, status)

    suspend fun deleteDeployment(id: Int) = 
        hostingDao.deleteDeploymentById(id)

    suspend fun insertTransaction(entry: WalletLedger): Long = 
        hostingDao.insertTransaction(entry)

    suspend fun insertProvider(provider: HostingProvider) = 
        hostingDao.insertProvider(provider)

    suspend fun insertPeer(peer: PeerNode) = 
        hostingDao.insertPeer(peer)

    suspend fun updatePeerStatus(ip: String, status: String) = 
        hostingDao.updatePeerStatus(ip, status)

    suspend fun insertInvoice(invoice: BillingInvoice): Long = 
        hostingDao.insertInvoice(invoice)

    suspend fun payInvoice(invoiceId: Int) = 
        hostingDao.payInvoice(invoiceId)

    // Helper to seed the database with vibrant sandbox hosting data
    suspend fun seedDatabaseIfEmpty() {
        val currentProviders = providers.first()
        if (currentProviders.isEmpty()) {
            // Seed Hosting Providers
            val defaultProviders = listOf(
                HostingProvider(
                    id = "northern_storage",
                    name = "Northern Storage Collective",
                    uptimePct = 99.99,
                    storageRate = 2.0, // HOST/GB
                    bandwidthRate = 0.5,
                    computeRate = 1.2,
                    reputation = 0.99,
                    region = "Reykjavík, IS",
                    type = "Storage-Optimized"
                ),
                HostingProvider(
                    id = "euronode",
                    name = "EuroNode Systems",
                    uptimePct = 99.95,
                    storageRate = 1.8,
                    bandwidthRate = 0.8,
                    computeRate = 1.0,
                    reputation = 0.97,
                    region = "Frankfurt, DE",
                    type = "General Purpose"
                ),
                HostingProvider(
                    id = "atlantic_compute",
                    name = "Atlantic Compute-Aero",
                    uptimePct = 99.98,
                    storageRate = 2.5,
                    bandwidthRate = 0.4,
                    computeRate = 0.8,
                    reputation = 0.98,
                    region = "Dublin, IE",
                    type = "Compute-Optimized"
                ),
                HostingProvider(
                    id = "tokyo_solid",
                    name = "Tokyo Solid Base-6",
                    uptimePct = 99.99,
                    storageRate = 3.0,
                    bandwidthRate = 0.3,
                    computeRate = 1.5,
                    reputation = 0.99,
                    region = "Tokyo, JP",
                    type = "High-Availability"
                )
            )
            hostingDao.insertProviders(defaultProviders)
        }

        val currentPeers = peers.first()
        if (currentPeers.isEmpty()) {
            // Seed global blockchain network peers
            val defaultPeers = listOf(
                PeerNode("185.12.33.1", "P2P-Sovereign-Alpha", 26843545600L, 161061273600L, 14, 829100L, "ACTIVE"),
                PeerNode("92.48.109.12", "Svalbard-Vault-09", 128849018880L, 450971566080L, 28, 1290333L, "ACTIVE"),
                PeerNode("64.21.32.22", "Shenzhen-Compute-Node", 10737418240L, 96636764160L, 93, 38100L, "DISCONNECTED"),
                PeerNode("4.2.2.1", "Atlantic-Fibre-Hub", 85899345920L, 2061584302080L, 8, 4920942L, "ACTIVE")
            )
            hostingDao.insertPeers(defaultPeers)
        }

        val currentWallet = walletHistory.first()
        if (currentWallet.isEmpty()) {
            // Seed transaction log with default Host balances
            hostingDao.insertTransaction(WalletLedger(type = "DEPOSIT", asset = "BTC", amount = 0.05, hostEquivalent = 1200.0, description = "Converted Bitcoin wallet collateral"))
            hostingDao.insertTransaction(WalletLedger(type = "DEPOSIT", asset = "USD", amount = 50.0, hostEquivalent = 500.0, description = "Direct Visa payment authorization"))
            hostingDao.insertTransaction(WalletLedger(type = "SPEND", asset = "HOST", amount = -120.0, hostEquivalent = -120.0, description = "Reserved hosting lease for 'Global Commerce'"))
        }

        val currentInvoices = invoices.first()
        if (currentInvoices.isEmpty()) {
            // Seed a historical paid invoice and a pending invoice
            val inv1 = BillingInvoice(
                siteId = 1,
                siteName = "Cosmic Storefront",
                billingPeriod = "May 2026",
                storageCost = 30.0,
                bandwidthCost = 60.0,
                computeCost = 40.0,
                replicationCost = 10.0,
                totalCost = 140.0,
                isPaid = true,
                dueDate = System.currentTimeMillis() - 86400000 * 5
            )
            val inv2 = BillingInvoice(
                siteId = 2,
                siteName = "Personal Wiki V3",
                billingPeriod = "June 2026",
                storageCost = 10.0,
                bandwidthCost = 20.0,
                computeCost = 15.0,
                replicationCost = 5.0,
                totalCost = 50.0,
                isPaid = false,
                dueDate = System.currentTimeMillis() + 86400000 * 3
            )
            hostingDao.insertInvoice(inv1)
            hostingDao.insertInvoice(inv2)
        }
    }
}
