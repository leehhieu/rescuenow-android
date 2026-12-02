package com.example.rescueapp.core.result

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Chu kỳ làm mới "thời gian thực" của app (ADR-007: polling thay push notification). */
const val POLL_INTERVAL_MS = 5_000L

/**
 * Gọi [fetch] ngay rồi lặp lại mỗi [intervalMs] cho tới khi [stopWhen] đúng. Flow lạnh: chỉ chạy khi có người thu —
 * ViewModel `stateIn(WhileSubscribed)` + màn `collectAsStateWithLifecycle` nên rời màn hay app chạy nền là dừng gọi.
 */
fun <T> pollingFlow(
    intervalMs: Long = POLL_INTERVAL_MS,
    stopWhen: (T) -> Boolean = { false },
    fetch: suspend () -> T,
): Flow<T> = flow {
    while (true) {
        val value = fetch()
        emit(value)
        if (stopWhen(value)) break
        delay(intervalMs)
    }
}
