package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "hosting_deployments")
data class HostingDeployment(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val domainName: String,
    val storageBytes: Long, // e.g. 1 GB = 1 * 1024 * 1024 * 1024
    val bandwidthBytes: Long, // e.g. 20 GB
    val computeWorkload: String, // e.g., "Serverless JS", "Static Site", "AI Workload"
    val replicationLevel: Int = 3,
    val monthlyCostHost: Double,
    val uptimePct: Double = 99.99,
    val providerId: String,
    val status: String, // "DRAFT", "PACKAGING", "ESTIMATING", "RESERVING", "DEPLOYING", "PUBLISHED"
    val createdAtTimestamp: Long = System.currentTimeMillis(),
    val textContent: String = "", // Holds sample index.html content if deployable
    val appConfigJson: String = "" // Holds virtual settings representing server configuration
)

@Entity(tableName = "hosting_providers")
data class HostingProvider(
    @PrimaryKey val id: String,
    val name: String,
    val uptimePct: Double,
    val storageRate: Double, // HOST per GB/month
    val bandwidthRate: Double, // HOST per GB/month
    val computeRate: Double, // HOST per CPU hour
    val reputation: Double, // percentage e.g. 0.98 for 98%
    val region: String,
    val type: String // "Storage-Optimized", "General Purpose", "Compute-Optimized"
)

@Entity(tableName = "wallet_ledger")
data class WalletLedger(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val type: String, // "DEPOSIT", "SPEND", "REWARD", "CONVERSION"
    val asset: String, // "HOST", "BTC", "USD", "StableAsset"
    val amount: Double,
    val hostEquivalent: Double,
    val description: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "peer_nodes")
data class PeerNode(
    @PrimaryKey val ipAddress: String,
    val name: String,
    val storageContributed: Long, // Bytes
    val bandwidthContributed: Long, // Bytes
    val latencyMs: Int,
    val uptimeSec: Long,
    val status: String // "ACTIVE", "DISCONNECTED"
)

@Entity(tableName = "billing_invoices")
data class BillingInvoice(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val siteId: Int,
    val siteName: String,
    val billingPeriod: String, // e.g. "June 2026"
    val storageCost: Double,
    val bandwidthCost: Double,
    val computeCost: Double,
    val replicationCost: Double,
    val totalCost: Double,
    val isPaid: Boolean = false,
    val dueDate: Long = System.currentTimeMillis() + 86400000 * 5 // 5 days from now
)
