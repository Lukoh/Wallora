package com.goforer.wallora.feature.common.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

val LocalResultEventBus: ProvidableCompositionLocal<ResultEventBus> =
    compositionLocalOf { error("No ResultEventBus has been provided") }

@Composable
inline fun <reified T> ResultEffect(
    resultEventBus: ResultEventBus = LocalResultEventBus.current,
    resultKey: String = T::class.toString(),
    crossinline onResult: suspend (T) -> Unit,
) {
    LaunchedEffect(resultKey, resultEventBus) {
        resultEventBus.getResultFlow<T>(resultKey).collect { result ->
            onResult(result)
        }
    }
}

@Stable
class ResultEventBus {
    private val channelMap = mutableMapOf<String, Channel<Any?>>()

    private fun obtainChannel(resultKey: String): Channel<Any?> =
        channelMap.getOrPut(resultKey) {
            Channel(
                capacity = 1,
                onBufferOverflow = BufferOverflow.DROP_OLDEST,
            )
        }

    @Suppress("UNCHECKED_CAST")
    fun <T> getResultFlow(resultKey: String): Flow<T> =
        obtainChannel(resultKey).receiveAsFlow() as Flow<T>

    fun <T> sendResult(
        resultKey: String,
        result: T,
    ) {
        obtainChannel(resultKey).trySend(result)
    }

    fun removeResult(resultKey: String) {
        channelMap.remove(resultKey)?.close()
    }
}
