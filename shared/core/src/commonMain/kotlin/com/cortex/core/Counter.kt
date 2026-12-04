package com.cortex.core

data class Counter(
    val title: String,
    val startEpochMillis: Long,
    val targetDays: Long? = null,
)
