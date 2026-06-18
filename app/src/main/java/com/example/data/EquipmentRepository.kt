package com.example.data

import kotlinx.coroutines.flow.Flow

class EquipmentRepository(private val dao: EquipmentDao) {
    val allEquipment: Flow<List<Equipment>> = dao.getAllEquipment()
    val allLogs: Flow<List<InventoryLog>> = dao.getAllLogs()

    suspend fun insertEquipment(equipment: Equipment): Long {
        val id = dao.insertEquipment(equipment)
        dao.insertLog(
            InventoryLog(
                equipmentId = id.toInt(),
                equipmentName = equipment.name,
                actionType = "TAMBAH",
                quantity = equipment.totalQty,
                personName = "Sistem",
                notes = "Registrasi alat baru. Total stok awal: ${equipment.totalQty}"
            )
        )
        return id
    }

    suspend fun updateEquipment(equipment: Equipment) {
        val old = dao.getEquipmentById(equipment.id)
        dao.updateEquipment(equipment)
        if (old != null) {
            val notes = StringBuilder()
            if (old.name != equipment.name) notes.append("Nama diubah dari '${old.name}' ke '${equipment.name}'. ")
            if (old.totalQty != equipment.totalQty) notes.append("Total stok diubah dari ${old.totalQty} ke ${equipment.totalQty}. ")
            if (old.condition != equipment.condition) notes.append("Kondisi diubah dari ${old.condition} ke ${equipment.condition}. ")
            if (notes.isNotEmpty()) {
                dao.insertLog(
                    InventoryLog(
                        equipmentId = equipment.id,
                        equipmentName = equipment.name,
                        actionType = "UPDATE_ALAT",
                        quantity = equipment.totalQty,
                        personName = "Sistem",
                        notes = notes.toString()
                    )
                )
            }
        }
    }

    suspend fun deleteEquipment(equipment: Equipment) {
        dao.deleteEquipment(equipment)
        dao.deleteLogsForEquipment(equipment.id)
    }

    suspend fun loanEquipment(equipmentId: Int, personName: String, qty: Int, notes: String): Boolean {
        val eq = dao.getEquipmentById(equipmentId) ?: return false
        if (eq.availableQty < qty) return false

        val updated = eq.copy(
            loanedQty = eq.loanedQty + qty,
            lastChecked = System.currentTimeMillis()
        )
        dao.updateEquipment(updated)
        dao.insertLog(
            InventoryLog(
                equipmentId = equipmentId,
                equipmentName = eq.name,
                actionType = "PINJAM",
                quantity = qty,
                personName = personName,
                notes = notes
            )
        )
        return true
    }

    suspend fun returnEquipment(equipmentId: Int, personName: String, qty: Int, newCondition: String, notes: String): Boolean {
        val eq = dao.getEquipmentById(equipmentId) ?: return false
        if (eq.loanedQty < qty) return false

        val updated = eq.copy(
            loanedQty = (eq.loanedQty - qty).coerceAtLeast(0),
            condition = newCondition,
            lastChecked = System.currentTimeMillis()
        )
        dao.updateEquipment(updated)
        dao.insertLog(
            InventoryLog(
                equipmentId = equipmentId,
                equipmentName = eq.name,
                actionType = "KEMBALI",
                quantity = qty,
                personName = personName,
                notes = "Kembali: $qty unit. Kondisi: $newCondition. $notes"
            )
        )
        return true
    }

    suspend fun updateConditionDirect(equipmentId: Int, newCondition: String, notes: String): Boolean {
        val eq = dao.getEquipmentById(equipmentId) ?: return false
        val oldCondition = eq.condition
        val updated = eq.copy(
            condition = newCondition,
            lastChecked = System.currentTimeMillis()
        )
        dao.updateEquipment(updated)
        dao.insertLog(
            InventoryLog(
                equipmentId = equipmentId,
                equipmentName = eq.name,
                actionType = "KONDISI",
                quantity = 0,
                personName = "Staf Perawat",
                notes = "Ubah kondisi dari '$oldCondition' ke '$newCondition'. $notes"
            )
        )
        return true
    }
}
