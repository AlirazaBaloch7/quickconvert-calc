package com.quickconvert.calc.data.history

import kotlinx.serialization.Serializable

@Serializable
enum class HistoryKind { CONVERSION, DISCOUNT, TIP, PERCENT_OF, PERCENT_CHANGE }

@Serializable
data class HistoryEntry(
    val id: Long,
    val timestamp: Long,
    val kind: HistoryKind,
    val title: String,
    val summary: String,
    /** Raw inputs used to reload the calculation. */
    val inputs: Map<String, String> = emptyMap(),
)
