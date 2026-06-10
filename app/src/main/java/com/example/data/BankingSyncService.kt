package com.example.data

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

object BankingSyncService {

    private const val TAG = "BankingSyncService"
    private const val COLLECTION_NAME = "database"
    private const val DOCUMENT_NAME = "master"

    // Payload definition
    class MasterPayload(
        var accounts: List<BankAccount> = emptyList(),
        var transactions: List<BankTransaction> = emptyList(),
        var notifications: List<AppNotification> = emptyList(),
        var loans: List<BankLoan> = emptyList()
    )

    private val db by lazy { FirebaseFirestore.getInstance() }

    // Stream of real-time updates from Firestore
    fun observeMaster(): Flow<MasterPayload?> = callbackFlow {
        val listener = db.collection(COLLECTION_NAME).document(DOCUMENT_NAME)
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    Log.w(TAG, "Listen failed.", e)
                    trySend(null)
                    return@addSnapshotListener
                }

                if (snapshot != null && snapshot.exists()) {
                    val payload = snapshot.toObject(MasterPayload::class.java)
                    trySend(payload)
                } else {
                    Log.d(TAG, "Current data: null")
                    trySend(null)
                }
            }
        
        awaitClose { listener.remove() }
    }
    
    suspend fun fetchMaster(): MasterPayload? {
        return try {
            val snapshot = db.collection(COLLECTION_NAME).document(DOCUMENT_NAME).get().await()
            if (snapshot.exists()) {
                snapshot.toObject(MasterPayload::class.java)
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching master payload", e)
            null
        }
    }

    suspend fun saveMaster(payload: MasterPayload): Boolean {
        return try {
            db.collection(COLLECTION_NAME).document(DOCUMENT_NAME)
                .set(payload)
                .await()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error saving master payload", e)
            false
        }
    }

    suspend fun saveAccounts(accounts: List<BankAccount>): Boolean {
        return try {
            db.collection(COLLECTION_NAME).document(DOCUMENT_NAME)
                .set(mapOf("accounts" to accounts), SetOptions.merge())
                .await()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error saving accounts", e)
            false
        }
    }

    suspend fun saveTransactions(txs: List<BankTransaction>): Boolean {
        return try {
            db.collection(COLLECTION_NAME).document(DOCUMENT_NAME)
                .set(mapOf("transactions" to txs), SetOptions.merge())
                .await()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error saving transactions", e)
            false
        }
    }

    suspend fun saveNotifications(notifs: List<AppNotification>): Boolean {
        return try {
            db.collection(COLLECTION_NAME).document(DOCUMENT_NAME)
                .set(mapOf("notifications" to notifs), SetOptions.merge())
                .await()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error saving notifications", e)
            false
        }
    }

    suspend fun saveLoans(loans: List<BankLoan>): Boolean {
        return try {
            db.collection(COLLECTION_NAME).document(DOCUMENT_NAME)
                .set(mapOf("loans" to loans), SetOptions.merge())
                .await()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error saving loans", e)
            false
        }
    }
}
