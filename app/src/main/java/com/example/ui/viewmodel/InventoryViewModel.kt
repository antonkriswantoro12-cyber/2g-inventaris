package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.Equipment
import com.example.data.EquipmentRepository
import com.example.data.InventoryLog
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class InventoryViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: EquipmentRepository

    // Search and Filter State
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("Semua")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _selectedCondition = MutableStateFlow("Semua")
    val selectedCondition: StateFlow<String> = _selectedCondition.asStateFlow()

    init {
        val database = AppDatabase.getDatabase(application)
        repository = EquipmentRepository(database.equipmentDao())
        
        // Auto prepopulate template data if empty
        viewModelScope.launch {
            repository.allEquipment.first().let { list ->
                if (list.isEmpty()) {
                    prepopulateDemoData()
                }
            }
        }
    }

    val allEquipment: StateFlow<List<Equipment>> = repository.allEquipment
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allLogs: StateFlow<List<InventoryLog>> = repository.allLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filtered equipment list based on Search & Category & Condition
    val filteredEquipment: StateFlow<List<Equipment>> = combine(
        repository.allEquipment,
        _searchQuery,
        _selectedCategory,
        _selectedCondition
    ) { list, query, category, condition ->
        list.filter { item ->
            val matchesQuery = item.name.contains(query, ignoreCase = true) || 
                               item.brand.contains(query, ignoreCase = true) || 
                               item.serialNumber.contains(query, ignoreCase = true)
            val matchesCategory = category == "Semua" || item.category == category
            val matchesCondition = condition == "Semua" || item.condition == condition
            matchesQuery && matchesCategory && matchesCondition
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateCategoryFilter(category: String) {
        _selectedCategory.value = category
    }

    fun updateConditionFilter(condition: String) {
        _selectedCondition.value = condition
    }

    // Repository Actions wrapper
    fun saveEquipment(equipment: Equipment) {
        viewModelScope.launch {
            if (equipment.id == 0) {
                repository.insertEquipment(equipment)
            } else {
                repository.updateEquipment(equipment)
            }
        }
    }

    fun deleteEquipment(equipment: Equipment) {
        viewModelScope.launch {
            repository.deleteEquipment(equipment)
        }
    }

    fun loanEquipment(id: Int, personName: String, qty: Int, notes: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val success = repository.loanEquipment(id, personName, qty, notes)
            if (success) {
                onSuccess()
            } else {
                onError("Gagal meminjam: Stok tersedia tidak mencukupi!")
            }
        }
    }

    fun returnEquipment(id: Int, personName: String, qty: Int, condition: String, notes: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val success = repository.returnEquipment(id, personName, qty, condition, notes)
            if (success) {
                onSuccess()
            } else {
                onError("Gagal mengembalikan: Jumlah pinjaman tidak sesuai!")
            }
        }
    }

    fun updateCondition(id: Int, condition: String, notes: String) {
        viewModelScope.launch {
            repository.updateConditionDirect(id, condition, notes)
        }
    }

    private suspend fun prepopulateDemoData() {
        val list = listOf(
            Equipment(
                name = "Oxygen Concentrator 5L",
                category = "Oksigenasi",
                brand = "Yuwell",
                serialNumber = "OC-YW-9821",
                totalQty = 3,
                loanedQty = 1,
                condition = "Baik",
                notes = "Dilengkapi botol humidifier dan selang kanula cadangan."
            ),
            Equipment(
                name = "Tensimeter Digital",
                category = "Diagnostik",
                brand = "Omron Hem-7156",
                serialNumber = "TD-OM-4029",
                totalQty = 5,
                loanedQty = 2,
                condition = "Baik",
                notes = "Sudah dikalibrasi bulan ini. Menggunakan baterai AA atau adaptor usb."
            ),
            Equipment(
                name = "Kasur Decubitus Angin",
                category = "Perawatan Pasien",
                brand = "Apex Excel",
                serialNumber = "KD-AP-1033",
                totalQty = 2,
                loanedQty = 0,
                condition = "Baik",
                notes = "Dilengkapi dengan pompa motorik kasur elektrik otomatis."
            ),
            Equipment(
                name = "Tabung Oksigen Portable 1m3",
                category = "Oksigenasi",
                brand = "Aico",
                serialNumber = "TO-AC-8877",
                totalQty = 6,
                loanedQty = 3,
                condition = "Baik",
                notes = "Harap cek regulasi tekanan sebelum dipinjamkan."
            ),
            Equipment(
                name = "Kursi Roda Standard",
                category = "Mobilitas",
                brand = "Sella KY809",
                serialNumber = "KR-SL-7762",
                totalQty = 4,
                loanedQty = 1,
                condition = "Rusak Ringan",
                notes = "Rem kiri sedikit longgar tapi aman digunakan."
            ),
            Equipment(
                name = "Suction Pump Portable",
                category = "Perawatan Pasien",
                brand = "Surgilite",
                serialNumber = "SP-SL-3301",
                totalQty = 2,
                loanedQty = 1,
                condition = "Perlu Servis",
                notes = "Penghisap sedikit lemah, perlu perawatan filter mesin."
            )
        )
        for (item in list) {
            repository.insertEquipment(item)
        }
    }
}
