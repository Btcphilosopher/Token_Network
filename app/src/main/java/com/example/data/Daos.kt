package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface HostingDao {

    // --- Hosting Deployments ---
    @Query("SELECT * FROM hosting_deployments ORDER BY createdAtTimestamp DESC")
    fun getAllDeployments(): Flow<List<HostingDeployment>>

    @Query("SELECT * FROM hosting_deployments WHERE id = :id")
    suspend fun getDeploymentById(id: Int): HostingDeployment?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeployment(deployment: HostingDeployment): Long

    @Query("UPDATE hosting_deployments SET status = :status WHERE id = :id")
    suspend fun updateDeploymentStatus(id: Int, status: String)

    @Query("DELETE FROM hosting_deployments WHERE id = :id")
    suspend fun deleteDeploymentById(id: Int)

    // --- Hosting Providers ---
    @Query("SELECT * FROM hosting_providers ORDER BY uptimePct DESC")
    fun getAllProviders(): Flow<List<HostingProvider>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProviders(providers: List<HostingProvider>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProvider(provider: HostingProvider)

    // --- Wallet Ledger ---
    @Query("SELECT * FROM wallet_ledger ORDER BY timestamp DESC")
    fun getWalletHistory(): Flow<List<WalletLedger>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(entry: WalletLedger): Long

    // --- Peer Nodes ---
    @Query("SELECT * FROM peer_nodes")
    fun getPeers(): Flow<List<PeerNode>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeers(peers: List<PeerNode>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeer(peer: PeerNode)

    @Query("UPDATE peer_nodes SET status = :status WHERE ipAddress = :ipAddress")
    suspend fun updatePeerStatus(ipAddress: String, status: String)

    // --- Billing Invoices ---
    @Query("SELECT * FROM billing_invoices ORDER BY dueDate DESC")
    fun getAllInvoices(): Flow<List<BillingInvoice>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(invoice: BillingInvoice): Long

    @Query("UPDATE billing_invoices SET isPaid = 1 WHERE id = :invoiceId")
    suspend fun payInvoice(invoiceId: Int)
}
