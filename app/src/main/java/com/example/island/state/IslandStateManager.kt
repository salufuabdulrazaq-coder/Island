package com.example.island.state

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class IslandMode {
    COLLAPSED,
    SPLIT,
    EXPANDED
}

enum class IslandOrientation {
    PORTRAIT,
    LANDSCAPE
}

data class IslandActivityItem(
    val id: String,
    val packageName: String,
    val title: String,
    val subtitle: String = "",
    val isMedia: Boolean = false
)

data class IslandUiState(
    val mode: IslandMode = IslandMode.COLLAPSED,
    val orientation: IslandOrientation = IslandOrientation.PORTRAIT,
    val activities: List<IslandActivityItem> = emptyList()
)

object IslandStateManager {
    private const val MAX_ACTIVITIES = 3

    private val _uiState = MutableStateFlow(IslandUiState())
    val uiState: StateFlow<IslandUiState> = _uiState.asStateFlow()

    fun upsertActivity(item: IslandActivityItem) {
        _uiState.update { current ->
            val filtered = current.activities.filterNot { it.id == item.id }
            val updated = (listOf(item) + filtered).take(MAX_ACTIVITIES)
            val nextMode = when {
                current.mode == IslandMode.EXPANDED -> IslandMode.EXPANDED
                updated.size > 1 -> IslandMode.SPLIT
                else -> IslandMode.COLLAPSED
            }
            current.copy(activities = updated, mode = nextMode)
        }
    }

    fun removeActivity(id: String) {
        _uiState.update { current ->
            val updated = current.activities.filterNot { it.id == id }
            val nextMode = when {
                updated.isEmpty() -> IslandMode.COLLAPSED
                current.mode == IslandMode.EXPANDED -> IslandMode.EXPANDED
                updated.size > 1 -> IslandMode.SPLIT
                else -> IslandMode.COLLAPSED
            }
            current.copy(activities = updated, mode = nextMode)
        }
    }

    fun setMode(mode: IslandMode) {
        _uiState.update { it.copy(mode = mode) }
    }

    fun setOrientation(orientation: IslandOrientation) {
        _uiState.update { it.copy(orientation = orientation) }
    }
}
