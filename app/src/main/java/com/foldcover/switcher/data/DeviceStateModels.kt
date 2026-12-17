package com.foldcover.switcher.data

enum class ExecutionBackend(val label: String) {
    AUTO("Tự động (Shizuku → Root)"),
    SHIZUKU("Shizuku (Không cần Root)"),
    ROOT("Root (su)"),
}

enum class StateCategory {
    COVER_CLOSED,
    REAR_OR_TENT,
    HALF_OPENED,
    INNER_OPENED,
    OTHER,
}

data class FoldDeviceState(
    val id: Int,
    val name: String,
    val rawLine: String,
    val category: StateCategory,
    val isRecommendedCover: Boolean = false,
)

data class CurrentStateInfo(
    val baseStateId: Int?,
    val baseStateName: String?,
    val committedStateId: Int?,
    val committedStateName: String?,
    val isOverridden: Boolean,
    val rawOutput: String,
)
