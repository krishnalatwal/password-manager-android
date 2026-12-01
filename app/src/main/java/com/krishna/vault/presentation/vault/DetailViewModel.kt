package com.krishna.vault.presentation.vault

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.krishna.vault.data.model.VaultItem
import com.krishna.vault.domain.repository.VaultRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DetailViewModel @Inject constructor(
    private val repository: VaultRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val _item = MutableStateFlow<VaultItem?>(null)
    val item: StateFlow<VaultItem?> = _item

    init {
        val id = savedStateHandle.get<Long>("id") ?: 0L
        viewModelScope.launch { _item.value = repository.getById(id) }
    }

    fun delete(item: VaultItem) = viewModelScope.launch { repository.delete(item) }
}
