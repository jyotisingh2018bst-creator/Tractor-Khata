package com.example.ui.main

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FirestoreRepository(application)

    private val _currentUser = MutableStateFlow(FirebaseAuth.getInstance().currentUser)
    val currentUser: StateFlow<com.google.firebase.auth.FirebaseUser?> = _currentUser.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // Data flows scoped to current user
    val farmers: StateFlow<List<Farmer>> = _currentUser.flatMapLatest { user ->
        if (user != null) repository.observeFarmers(user.uid) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val tractors: StateFlow<List<Tractor>> = _currentUser.flatMapLatest { user ->
        if (user != null) repository.observeTractors(user.uid) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val drivers: StateFlow<List<Driver>> = _currentUser.flatMapLatest { user ->
        if (user != null) repository.observeDrivers(user.uid) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val workRecords: StateFlow<List<WorkRecord>> = _currentUser.flatMapLatest { user ->
        if (user != null) repository.observeWorkRecords(user.uid) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val payments: StateFlow<List<Payment>> = _currentUser.flatMapLatest { user ->
        if (user != null) repository.observePayments(user.uid) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val expenses: StateFlow<List<Expense>> = _currentUser.flatMapLatest { user ->
        if (user != null) repository.observeExpenses(user.uid) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val settings: StateFlow<UserSettings?> = _currentUser.flatMapLatest { user ->
        if (user != null) repository.observeSettings(user.uid) else flowOf(null)
    }.stateIn(viewModelScope, SharingStarted.Lazily, null)

    fun refreshUser() {
        _currentUser.value = FirebaseAuth.getInstance().currentUser
    }

    fun setLoading(loading: Boolean) {
        _isLoading.value = loading
    }

    fun setError(msg: String?) {
        _errorMessage.value = msg
    }

    // --- Actions ---
    fun saveFarmer(farmer: Farmer, onSuccess: () -> Unit) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            _isLoading.value = true
            val fToSave = if (farmer.id.isBlank()) farmer.copy(userId = user.uid) else farmer
            val result = repository.saveFarmer(fToSave)
            _isLoading.value = false
            result.fold(
                onSuccess = { onSuccess() },
                onFailure = { _errorMessage.value = it.localizedMessage }
            )
        }
    }

    fun deleteFarmer(farmerId: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.deleteFarmer(farmerId)
            _isLoading.value = false
            result.fold(
                onSuccess = { onSuccess() },
                onFailure = { _errorMessage.value = it.localizedMessage }
            )
        }
    }

    fun saveTractor(tractor: Tractor, onSuccess: () -> Unit) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            _isLoading.value = true
            val tToSave = if (tractor.id.isBlank()) tractor.copy(userId = user.uid) else tractor
            val result = repository.saveTractor(tToSave)
            _isLoading.value = false
            result.fold(
                onSuccess = { onSuccess() },
                onFailure = { _errorMessage.value = it.localizedMessage }
            )
        }
    }

    fun deleteTractor(tractorId: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.deleteTractor(tractorId)
            _isLoading.value = false
            result.fold(
                onSuccess = { onSuccess() },
                onFailure = { _errorMessage.value = it.localizedMessage }
            )
        }
    }

    fun saveDriver(driver: Driver, onSuccess: () -> Unit) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            _isLoading.value = true
            val dToSave = if (driver.id.isBlank()) driver.copy(userId = user.uid) else driver
            val result = repository.saveDriver(dToSave)
            _isLoading.value = false
            result.fold(
                onSuccess = { onSuccess() },
                onFailure = { _errorMessage.value = it.localizedMessage }
            )
        }
    }

    fun deleteDriver(driverId: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.deleteDriver(driverId)
            _isLoading.value = false
            result.fold(
                onSuccess = { onSuccess() },
                onFailure = { _errorMessage.value = it.localizedMessage }
            )
        }
    }

    fun saveWorkRecord(record: WorkRecord, onSuccess: () -> Unit) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            _isLoading.value = true
            val rToSave = if (record.id.isBlank()) record.copy(userId = user.uid) else record
            val result = repository.saveWorkRecord(rToSave)
            _isLoading.value = false
            result.fold(
                onSuccess = { onSuccess() },
                onFailure = { _errorMessage.value = it.localizedMessage }
            )
        }
    }

    fun deleteWorkRecord(recordId: String, farmerId: String, onSuccess: () -> Unit) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.deleteWorkRecord(recordId, user.uid, farmerId)
            _isLoading.value = false
            result.fold(
                onSuccess = { onSuccess() },
                onFailure = { _errorMessage.value = it.localizedMessage }
            )
        }
    }

    fun savePayment(payment: Payment, onSuccess: () -> Unit) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            _isLoading.value = true
            val pToSave = if (payment.id.isBlank()) payment.copy(userId = user.uid) else payment
            val result = repository.savePayment(pToSave)
            _isLoading.value = false
            result.fold(
                onSuccess = { onSuccess() },
                onFailure = { _errorMessage.value = it.localizedMessage }
            )
        }
    }

    fun saveExpense(expense: Expense, onSuccess: () -> Unit) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            _isLoading.value = true
            val eToSave = if (expense.id.isBlank()) expense.copy(userId = user.uid) else expense
            val result = repository.saveExpense(eToSave)
            _isLoading.value = false
            result.fold(
                onSuccess = { onSuccess() },
                onFailure = { _errorMessage.value = it.localizedMessage }
            )
        }
    }

    fun saveSettings(settings: UserSettings, onSuccess: () -> Unit) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            _isLoading.value = true
            val sToSave = if (settings.id.isBlank()) settings.copy(userId = user.uid) else settings
            val result = repository.saveSettings(sToSave)
            _isLoading.value = false
            result.fold(
                onSuccess = { onSuccess() },
                onFailure = { _errorMessage.value = it.localizedMessage }
            )
        }
    }

    fun logout() {
        FirebaseAuth.getInstance().signOut()
        _currentUser.value = null
    }
}
