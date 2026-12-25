package com.example.data

import androidx.annotation.Keep
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    @ServerTimestamp val createdAt: Date? = null,
    @ServerTimestamp val updatedAt: Date? = null
)

@Keep
@IgnoreExtraProperties
data class Farmer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val village: String = "",
    val totalHours: Int = 0,
    val totalMinutes: Int = 0,
    val totalBigha: Double = 0.0,
    val totalBill: Double = 0.0,
    val totalReceived: Double = 0.0,
    @ServerTimestamp val createdAt: Date? = null,
    @ServerTimestamp val updatedAt: Date? = null
) {
    val remainingBalance: Double
        get() = totalBill - totalReceived
}

@Keep
@IgnoreExtraProperties
data class Tractor(
    @DocumentId val id: String = "",
    val userId: String = "",
    val registrationNumber: String = "",
    val modelName: String = "",
    val ownerName: String = "",
    @ServerTimestamp val createdAt: Date? = null,
    @ServerTimestamp val updatedAt: Date? = null
)

@Keep
@IgnoreExtraProperties
data class Driver(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val licenseNumber: String = "",
    @ServerTimestamp val createdAt: Date? = null,
    @ServerTimestamp val updatedAt: Date? = null
)

@Keep
@IgnoreExtraProperties
data class WorkRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val farmerId: String = "",
    val farmerName: String = "",
    val tractorId: String = "",
    val tractorName: String = "",
    val driverId: String = "",
    val driverName: String = "",
    val workType: String = "Ploughing", // Ploughing, Rotavator, Trolley, Other
    val hours: Int = 0,
    val minutes: Int = 0,
    val bigha: Double = 0.0,
    val rate: Double = 0.0, // hourly or bigha rate
    val billAmount: Double = 0.0,
    @ServerTimestamp val date: Date? = null,
    val notes: String = "",
    @ServerTimestamp val createdAt: Date? = null,
    @ServerTimestamp val updatedAt: Date? = null
)

@Keep
@IgnoreExtraProperties
data class Payment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val farmerId: String = "",
    val farmerName: String = "",
    val workRecordId: String = "",
    val amount: Double = 0.0,
    val paymentMode: String = "Cash", // Cash, UPI
    val transactionId: String = "",
    @ServerTimestamp val date: Date? = null,
    val notes: String = "",
    @ServerTimestamp val createdAt: Date? = null,
    @ServerTimestamp val updatedAt: Date? = null
)

@Keep
@IgnoreExtraProperties
data class Expense(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tractorId: String = "",
    val tractorName: String = "",
    val expenseType: String = "Diesel", // Diesel, Repair, Maintenance, Other
    val amount: Double = 0.0,
    @ServerTimestamp val date: Date? = null,
    val notes: String = "",
    @ServerTimestamp val createdAt: Date? = null,
    @ServerTimestamp val updatedAt: Date? = null
)

@Keep
@IgnoreExtraProperties
data class Reminder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val farmerId: String = "",
    val farmerName: String = "",
    val farmerPhone: String = "",
    val amount: Double = 0.0,
    val message: String = "",
    @ServerTimestamp val sentDate: Date? = null,
    val status: String = "Pending", // Pending, Sent
    @ServerTimestamp val createdAt: Date? = null,
    @ServerTimestamp val updatedAt: Date? = null
)

@Keep
@IgnoreExtraProperties
data class UserSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val defaultHourlyRate: Double = 500.0,
    val defaultBighaRate: Double = 300.0,
    val upiId: String = "tractorbook@upi",
    val qrCodeUrl: String = "",
    val themeMode: String = "System", // System, Light, Dark
    val language: String = "English",
    @ServerTimestamp val createdAt: Date? = null,
    @ServerTimestamp val updatedAt: Date? = null
)
