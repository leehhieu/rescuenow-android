package com.example.rescueapp.core.session

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Điểm mẫu người dùng chọn gần nhất (ADR-018): trang chủ và form tạo yêu cầu dùng chung, nhớ qua lần mở app sau.
 * Chỉ là id điểm mẫu (vd `BACH_KHOA`), không phải vị trí thật.
 */
interface SelectedLocationStore {
    val selectedLocationId: Flow<String?>
    suspend fun select(locationId: String)

    /** Quên điểm đã chọn khi đăng xuất — người dùng sau trên cùng máy không thấy vị trí của người trước (QA-03). */
    suspend fun clear()
}

private val Context.preferenceDataStore by preferencesDataStore(name = "preferences")

@Singleton
class DataStoreSelectedLocationStore @Inject constructor(
    @ApplicationContext private val context: Context,
) : SelectedLocationStore {

    override val selectedLocationId: Flow<String?> = context.preferenceDataStore.data.map { it[LOCATION_ID] }

    override suspend fun select(locationId: String) {
        context.preferenceDataStore.edit { it[LOCATION_ID] = locationId }
    }

    override suspend fun clear() {
        context.preferenceDataStore.edit { it.remove(LOCATION_ID) }
    }

    private companion object {
        val LOCATION_ID = stringPreferencesKey("selected_location_id")
    }
}
