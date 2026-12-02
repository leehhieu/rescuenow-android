package com.example.rescueapp.core.session

/** Nơi lưu phiên bền vững — tách interface để test [SessionManager] bằng bản giả trong bộ nhớ. */
interface SessionStorage {
    suspend fun read(): Session?
    suspend fun write(session: Session)
    suspend fun clear()
}
