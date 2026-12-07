package com.smarttasbeeh.service

import kotlinx.coroutines.flow.MutableStateFlow

data class ListeningState(
    val listening: Boolean = false,
    val speaking: Boolean = false,
    val message: String? = null
)

object ListeningBus {
    val state = MutableStateFlow(ListeningState())
}
