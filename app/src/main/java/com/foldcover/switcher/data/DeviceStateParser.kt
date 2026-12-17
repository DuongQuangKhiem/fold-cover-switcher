package com.foldcover.switcher.data

/**
 * Parses `cmd device_state print-states` and `cmd device_state state` outputs
 * across Android 12-16 OEMs (Samsung Galaxy Z Fold 6/7, vivo X Fold 5, Pixel Fold, OnePlus Open).
 */
object DeviceStateParser {

    // Matches: DeviceState{identifier=0, name='CLOSED', ...} or DeviceState{identifier=0, name="CLOSED"}
    private val DEVICE_STATE_REGEX = Regex(
        """identifier\s*=\s*(\d+)\s*,\s*name\s*=\s*['"]?([^'",}\n]+)['"]?""",
        RegexOption.IGNORE_CASE,
    )

    // Fallback matches: "0: CLOSED" or "0 - CLOSED"
    private val SIMPLE_LINE_REGEX = Regex("""^\s*(\d+)\s*[:\-]\s*([A-Za-z0-9_\-\s]+?)\s*$""")

    // Matches base / committed lines from `cmd device_state state`
    private val BASE_STATE_REGEX = Regex(
        """Base\s+state\s*:\s*.*?(\d+)(?:.*?name\s*=\s*['"]?([^'",}\n]+)['"]?)?""",
        RegexOption.IGNORE_CASE,
    )
    private val COMMITTED_STATE_REGEX = Regex(
        """Committed\s+state\s*:\s*.*?(\d+)(?:.*?name\s*=\s*['"]?([^'",}\n]+)['"]?)?""",
        RegexOption.IGNORE_CASE,
    )

    fun parseSupportedStates(output: String): List<FoldDeviceState> {
        val parsed = linkedMapOf<Int, FoldDeviceState>()

        for (line in output.lines()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue

            val match = DEVICE_STATE_REGEX.find(trimmed)
            if (match != null) {
                val id = match.groupValues[1].toIntOrNull() ?: continue
                val name = match.groupValues[2].trim()
                val category = classifyState(id, name)
                parsed[id] = FoldDeviceState(
                    id = id,
                    name = name,
                    rawLine = trimmed,
                    category = category,
                )
                continue
            }

            val simple = SIMPLE_LINE_REGEX.find(trimmed)
            if (simple != null) {
                val id = simple.groupValues[1].toIntOrNull() ?: continue
                val name = simple.groupValues[2].trim()
                val category = classifyState(id, name)
                parsed[id] = FoldDeviceState(
                    id = id,
                    name = name,
                    rawLine = trimmed,
                    category = category,
                )
            }
        }

        val list = parsed.values.sortedBy { it.id }
        val recommendedId = pickRecommendedCoverStateId(list)
        return list.map { state ->
            state.copy(isRecommendedCover = state.id == recommendedId)
        }
    }

    fun parseCurrentState(output: String): CurrentStateInfo {
        val baseMatch = BASE_STATE_REGEX.find(output)
        val committedMatch = COMMITTED_STATE_REGEX.find(output)

        val baseId = baseMatch?.groupValues?.getOrNull(1)?.toIntOrNull()
        val baseName = baseMatch?.groupValues?.getOrNull(2)?.trim()?.takeIf { it.isNotEmpty() }

        val committedId = committedMatch?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: Regex("""\b(\d+)\b""").find(output)?.groupValues?.getOrNull(1)?.toIntOrNull()
        val committedName = committedMatch?.groupValues?.getOrNull(2)?.trim()?.takeIf { it.isNotEmpty() }

        val isOverridden = (baseId != null && committedId != null && baseId != committedId) ||
            output.contains("overridden", ignoreCase = true)

        return CurrentStateInfo(
            baseStateId = baseId,
            baseStateName = baseName,
            committedStateId = committedId,
            committedStateName = committedName,
            isOverridden = isOverridden,
            rawOutput = output.trim(),
        )
    }

    /**
     * Picks the best default state ID to turn OFF the inner display and turn ON the outer cover screen:
     * 1. Prefer REAR_DISPLAY / TENT / COVER / SUB_DISPLAY if explicitly exposed as a standalone outer-only mode?
     *    Actually, on Samsung Z Fold 6/7 & vivo X Fold 5, state 0 (CLOSED) is the universal outer-screen-only
     *    state (inner off, outer on), while TENT / REAR_DISPLAY is a great secondary option if CLOSED is ignored
     *    by the hinge sensor. So we prioritize COVER_CLOSED (e.g. CLOSED / 0) first, then REAR_OR_TENT.
     */
    fun pickRecommendedCoverStateId(states: List<FoldDeviceState>): Int? {
        if (states.isEmpty()) return null
        states.firstOrNull { it.category == StateCategory.COVER_CLOSED }?.let { return it.id }
        states.firstOrNull { it.category == StateCategory.REAR_OR_TENT }?.let { return it.id }
        return states.firstOrNull { it.id == 0 }?.id ?: states.first().id
    }

    fun classifyState(id: Int, name: String): StateCategory {
        val upper = name.uppercase()
        return when {
            upper.contains("REAR") ||
                upper.contains("TENT") ||
                upper.contains("SUB") ||
                upper.contains("COVER") ||
                upper.contains("OUTER") ||
                upper.contains("DUAL_REAR") -> StateCategory.REAR_OR_TENT

            upper.contains("HALF") ||
                upper.contains("FLEX") ||
                upper.contains("TABLETOP") -> StateCategory.HALF_OPENED

            upper.contains("CLOSE") ||
                upper.contains("FOLDED") -> StateCategory.COVER_CLOSED

            upper.contains("OPEN") ||
                upper.contains("UNFOLD") ||
                upper.contains("FLAT") ||
                upper.contains("MAIN") -> StateCategory.INNER_OPENED

            id == 0 -> StateCategory.COVER_CLOSED
            else -> StateCategory.OTHER
        }
    }
}
