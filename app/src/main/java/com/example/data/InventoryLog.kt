package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "inventory_logs")
data class InventoryLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val equipmentId: Int,
    val equipmentName: String,
    val actionType: String, // "PINJAM", "KEMBALI", "TAMBAH", "KURANG", "UPDATE_KONDISI"
    val quantity: Int = 1,
    val personName: String = "", // Nama pasien / operator yang meminjam
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
