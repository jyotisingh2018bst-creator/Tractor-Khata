package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Date

class FirestoreRepository(context: Context) {
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.getString(R.string.firestore_database_id)
    )

    // Generic observe collection
    private inline fun <reified T : Any> observeCollection(
        collectionPath: String,
        userId: String,
        crossinline mapper: (com.google.firebase.firestore.DocumentSnapshot) -> T?
    ): Flow<List<T>> = callbackFlow {
        if (userId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val listener = db.collection(collectionPath)
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("FirestoreRepo", "Error listening to $collectionPath", error)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val items = snapshot?.documents?.mapNotNull { mapper(it) } ?: emptyList()
                trySend(items)
            }
        awaitClose { listener.remove() }
    }

    // --- Farmers ---
    fun observeFarmers(userId: String): Flow<List<Farmer>> =
        observeCollection("farmers", userId) { it.toObject(Farmer::class.java)?.copy(id = it.id) }

    suspend fun saveFarmer(farmer: Farmer): Result<Unit> = runCatching {
        val docRef = if (farmer.id.isBlank()) db.collection("farmers").document() else db.collection("farmers").document(farmer.id)
        val data = hashMapOf(
            "userId" to farmer.userId,
            "name" to farmer.name,
            "phone" to farmer.phone,
            "village" to farmer.village,
            "totalHours" to farmer.totalHours,
            "totalMinutes" to farmer.totalMinutes,
            "totalBigha" to farmer.totalBigha,
            "totalBill" to farmer.totalBill,
            "totalReceived" to farmer.totalReceived,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (farmer.id.isBlank()) {
            data["createdAt"] = FieldValue.serverTimestamp()
        }
        docRef.set(data, com.google.firebase.firestore.SetOptions.merge()).await()
    }

    suspend fun deleteFarmer(farmerId: String): Result<Unit> = runCatching {
        db.collection("farmers").document(farmerId).delete().await()
    }

    // --- Tractors ---
    fun observeTractors(userId: String): Flow<List<Tractor>> =
        observeCollection("tractors", userId) { it.toObject(Tractor::class.java)?.copy(id = it.id) }

    suspend fun saveTractor(tractor: Tractor): Result<Unit> = runCatching {
        val docRef = if (tractor.id.isBlank()) db.collection("tractors").document() else db.collection("tractors").document(tractor.id)
        val data = hashMapOf(
            "userId" to tractor.userId,
            "registrationNumber" to tractor.registrationNumber,
            "modelName" to tractor.modelName,
            "ownerName" to tractor.ownerName,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (tractor.id.isBlank()) {
            data["createdAt"] = FieldValue.serverTimestamp()
        }
        docRef.set(data, com.google.firebase.firestore.SetOptions.merge()).await()
    }

    suspend fun deleteTractor(tractorId: String): Result<Unit> = runCatching {
        db.collection("tractors").document(tractorId).delete().await()
    }

    // --- Drivers ---
    fun observeDrivers(userId: String): Flow<List<Driver>> =
        observeCollection("drivers", userId) { it.toObject(Driver::class.java)?.copy(id = it.id) }

    suspend fun saveDriver(driver: Driver): Result<Unit> = runCatching {
        val docRef = if (driver.id.isBlank()) db.collection("drivers").document() else db.collection("drivers").document(driver.id)
        val data = hashMapOf(
            "userId" to driver.userId,
            "name" to driver.name,
            "phone" to driver.phone,
            "licenseNumber" to driver.licenseNumber,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (driver.id.isBlank()) {
            data["createdAt"] = FieldValue.serverTimestamp()
        }
        docRef.set(data, com.google.firebase.firestore.SetOptions.merge()).await()
    }

    suspend fun deleteDriver(driverId: String): Result<Unit> = runCatching {
        db.collection("drivers").document(driverId).delete().await()
    }

    // --- Work Records ---
    fun observeWorkRecords(userId: String): Flow<List<WorkRecord>> =
        observeCollection("work_records", userId) { it.toObject(WorkRecord::class.java)?.copy(id = it.id) }

    suspend fun saveWorkRecord(record: WorkRecord): Result<Unit> = runCatching {
        val docRef = if (record.id.isBlank()) db.collection("work_records").document() else db.collection("work_records").document(record.id)
        val data = hashMapOf(
            "userId" to record.userId,
            "farmerId" to record.farmerId,
            "farmerName" to record.farmerName,
            "tractorId" to record.tractorId,
            "tractorName" to record.tractorName,
            "driverId" to record.driverId,
            "driverName" to record.driverName,
            "workType" to record.workType,
            "hours" to record.hours,
            "minutes" to record.minutes,
            "bigha" to record.bigha,
            "rate" to record.rate,
            "billAmount" to record.billAmount,
            "date" to (record.date ?: Date()),
            "notes" to record.notes,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (record.id.isBlank()) {
            data["createdAt"] = FieldValue.serverTimestamp()
        }
        docRef.set(data, com.google.firebase.firestore.SetOptions.merge()).await()

        // Also update Farmer totals
        updateFarmerTotals(record.userId, record.farmerId)
    }

    suspend fun deleteWorkRecord(recordId: String, userId: String, farmerId: String): Result<Unit> = runCatching {
        db.collection("work_records").document(recordId).delete().await()
        updateFarmerTotals(userId, farmerId)
    }

    // --- Payments ---
    fun observePayments(userId: String): Flow<List<Payment>> =
        observeCollection("payments", userId) { it.toObject(Payment::class.java)?.copy(id = it.id) }

    suspend fun savePayment(payment: Payment): Result<Unit> = runCatching {
        val docRef = if (payment.id.isBlank()) db.collection("payments").document() else db.collection("payments").document(payment.id)
        val data = hashMapOf(
            "userId" to payment.userId,
            "farmerId" to payment.farmerId,
            "farmerName" to payment.farmerName,
            "workRecordId" to payment.workRecordId,
            "amount" to payment.amount,
            "paymentMode" to payment.paymentMode,
            "transactionId" to payment.transactionId,
            "date" to (payment.date ?: Date()),
            "notes" to payment.notes,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (payment.id.isBlank()) {
            data["createdAt"] = FieldValue.serverTimestamp()
        }
        docRef.set(data, com.google.firebase.firestore.SetOptions.merge()).await()

        updateFarmerTotals(payment.userId, payment.farmerId)
    }

    suspend fun deletePayment(paymentId: String, userId: String, farmerId: String): Result<Unit> = runCatching {
        db.collection("payments").document(paymentId).delete().await()
        updateFarmerTotals(userId, farmerId)
    }

    // --- Expenses ---
    fun observeExpenses(userId: String): Flow<List<Expense>> =
        observeCollection("expenses", userId) { it.toObject(Expense::class.java)?.copy(id = it.id) }

    suspend fun saveExpense(expense: Expense): Result<Unit> = runCatching {
        val docRef = if (expense.id.isBlank()) db.collection("expenses").document() else db.collection("expenses").document(expense.id)
        val data = hashMapOf(
            "userId" to expense.userId,
            "tractorId" to expense.tractorId,
            "tractorName" to expense.tractorName,
            "expenseType" to expense.expenseType,
            "amount" to expense.amount,
            "date" to (expense.date ?: Date()),
            "notes" to expense.notes,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (expense.id.isBlank()) {
            data["createdAt"] = FieldValue.serverTimestamp()
        }
        docRef.set(data, com.google.firebase.firestore.SetOptions.merge()).await()
    }

    suspend fun deleteExpense(expenseId: String): Result<Unit> = runCatching {
        db.collection("expenses").document(expenseId).delete().await()
    }

    // --- Settings ---
    fun observeSettings(userId: String): Flow<UserSettings?> = callbackFlow {
        if (userId.isBlank()) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val listener = db.collection("settings")
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, _ ->
                val settings = snapshot?.documents?.firstOrNull()?.let {
                    it.toObject(UserSettings::class.java)?.copy(id = it.id)
                }
                trySend(settings)
            }
        awaitClose { listener.remove() }
    }

    suspend fun saveSettings(settings: UserSettings): Result<Unit> = runCatching {
        val docRef = if (settings.id.isBlank()) db.collection("settings").document() else db.collection("settings").document(settings.id)
        val data = hashMapOf(
            "userId" to settings.userId,
            "defaultHourlyRate" to settings.defaultHourlyRate,
            "defaultBighaRate" to settings.defaultBighaRate,
            "upiId" to settings.upiId,
            "qrCodeUrl" to settings.qrCodeUrl,
            "themeMode" to settings.themeMode,
            "language" to settings.language,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (settings.id.isBlank()) {
            data["createdAt"] = FieldValue.serverTimestamp()
        }
        docRef.set(data, com.google.firebase.firestore.SetOptions.merge()).await()
    }

    // Helper to recalculate farmer total hours, bigha, bill and received payments
    private suspend fun updateFarmerTotals(userId: String, farmerId: String) {
        if (farmerId.isBlank()) return
        try {
            val workSnap = db.collection("work_records")
                .whereEqualTo("userId", userId)
                .whereEqualTo("farmerId", farmerId)
                .get()
                .await()

            var totalH = 0
            var totalM = 0
            var totalB = 0.0
            var totalBill = 0.0

            for (doc in workSnap.documents) {
                totalH += (doc.getLong("hours")?.toInt() ?: 0)
                totalM += (doc.getLong("minutes")?.toInt() ?: 0)
                totalB += (doc.getDouble("bigha") ?: 0.0)
                totalBill += (doc.getDouble("billAmount") ?: 0.0)
            }
            totalH += totalM / 60
            totalM %= 60

            val paySnap = db.collection("payments")
                .whereEqualTo("userId", userId)
                .whereEqualTo("farmerId", farmerId)
                .get()
                .await()

            var totalRec = 0.0
            for (doc in paySnap.documents) {
                totalRec += (doc.getDouble("amount") ?: 0.0)
            }

            val farmerRef = db.collection("farmers").document(farmerId)
            farmerRef.update(
                mapOf(
                    "totalHours" to totalH,
                    "totalMinutes" to totalM,
                    "totalBigha" to totalB,
                    "totalBill" to totalBill,
                    "totalReceived" to totalRec,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Error updating farmer totals", e)
        }
    }
}
