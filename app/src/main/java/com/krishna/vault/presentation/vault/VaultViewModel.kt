package com.krishna.vault.presentation.vault

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.krishna.vault.data.model.HealthStatus
import com.krishna.vault.data.model.VaultItem
import com.krishna.vault.domain.repository.VaultRepository
import com.krishna.vault.domain.usecase.PasswordHealthUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class VaultUiState(
    val items: List<VaultItem> = emptyList(),
    val query: String = "",
    val health: Map<Long, HealthStatus> = emptyMap(),
    val showFavouritesOnly: Boolean = false,
)

@HiltViewModel
class VaultViewModel @Inject constructor(
    private val repository: VaultRepository,
) : ViewModel() {
    private val query = MutableStateFlow("")
    private val favouritesOnly = MutableStateFlow(false)

    val uiState: StateFlow<VaultUiState> = combine(
        repository.observeAll(), query, favouritesOnly,
    ) { items, q, favOnly ->
        val filtered = items.filter {
            (!favOnly || it.isFavourite) &&
                (q.isBlank() || it.title.contains(q, ignoreCase = true) ||
                    it.username.contains(q, ignoreCase = true) ||
                    it.url.contains(q, ignoreCase = true))
        }
        VaultUiState(filtered, q, PasswordHealthUseCase.check(items), favOnly)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VaultUiState())

    fun setQuery(q: String) { query.value = q }
    fun toggleFavouritesOnly() { favouritesOnly.value = !favouritesOnly.value }
    fun delete(item: VaultItem) = viewModelScope.launch { repository.delete(item) }
    fun toggleFavourite(item: VaultItem) = viewModelScope.launch {
        repository.save(item.copy(isFavourite = !item.isFavourite))
    }
    fun clearDemoData() = viewModelScope.launch { repository.deleteAll() }
    fun saveItem(item: VaultItem) = viewModelScope.launch { repository.save(item) }
    suspend fun getById(id: Long): VaultItem? = repository.getById(id)
}
