package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "equipment")
data class Equipment(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val category: String,
    val brand: String = "",
    val serialNumber: String = "",
    val totalQty: Int = 1,
    val loanedQty: Int = 0,
    val condition: String = "Baik", // "Baik", "Rusak Ringan", "Perlu Servis"
    val lastChecked: Long = System.currentTimeMillis(),
    val notes: String = ""
) : java.io.Serializable {
    val availableQty: Int
        get() = (totalQty - loanedQty).coerceAtLeast(0)
}
