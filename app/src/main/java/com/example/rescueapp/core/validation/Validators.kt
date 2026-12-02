package com.example.rescueapp.core.validation

import androidx.annotation.StringRes
import com.example.rescueapp.R

/**
 * Kiểm dữ liệu nhập tại app, **cùng quy tắc với server** (Plan/02-api.md mục 3, `ValidationMessages` phía server) để
 * báo lỗi ngay tại ô mà không phải gọi API; server vẫn kiểm lại (NFR-03). Sửa quy tắc thì sửa cả hai bên và bảng
 * "dữ liệu đầu vào" của báo cáo. Mỗi hàm trả `null` nếu hợp lệ, ngược lại là id thông báo.
 */
object Validators {

    private val PHONE = Regex("^0\\d{9}$")
    private val COMPANY_PHONE = Regex("^0\\d{9,10}$")
    private val LICENSE_NO = Regex("^\\d{10}(-\\d{3})?$")
    private val EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
    /** Áp dụng sau khi đã viết hoa (vd "29c-123.45" → "29C-123.45"). */
    private val PLATE_NO = Regex("^\\d{2}[A-Z]{1,2}\\d?-\\d{3}\\.?\\d{1,2}$")

    @StringRes
    fun fullName(value: String): Int? =
        if (value.trim().length in 2..100) null else R.string.validation_full_name

    @StringRes
    fun phone(value: String): Int? =
        if (PHONE.matches(value.trim())) null else R.string.validation_phone

    /** Email không bắt buộc. */
    @StringRes
    fun email(value: String): Int? {
        val trimmed = value.trim()
        return if (trimmed.isEmpty() || (trimmed.length <= 100 && EMAIL.matches(trimmed))) null
        else R.string.validation_email
    }

    @StringRes
    fun password(value: String): Int? =
        if (value.length in 6..64) null else R.string.validation_password

    /** Đăng nhập chỉ cần có mật khẩu — sai thì server trả 401 như mọi mật khẩu sai. */
    @StringRes
    fun loginPassword(value: String): Int? =
        if (value.isNotEmpty()) null else R.string.validation_password_required

    @StringRes
    fun passwordConfirm(password: String, confirm: String): Int? =
        if (password == confirm) null else R.string.validation_password_confirm

    @StringRes
    fun companyName(value: String): Int? =
        if (value.trim().length in 3..150) null else R.string.validation_company_name

    @StringRes
    fun licenseNo(value: String): Int? =
        if (LICENSE_NO.matches(value.trim())) null else R.string.validation_license_no

    @StringRes
    fun address(value: String): Int? =
        if (value.trim().length in 5..255) null else R.string.validation_address

    @StringRes
    fun companyPhone(value: String): Int? =
        if (COMPANY_PHONE.matches(value.trim())) null else R.string.validation_company_phone

    @StringRes
    fun serviceRadius(value: String): Int? {
        val radius = value.trim().replace(',', '.').toDoubleOrNull()
        return if (radius != null && radius in 1.0..50.0) null else R.string.validation_service_radius
    }

    @StringRes
    fun locationChosen(locationId: String?): Int? =
        if (locationId.isNullOrBlank()) R.string.validation_location_required else null

    /** Biển số viết hoa trước khi kiểm và gửi đi — cùng cách server xử lý. */
    fun normalizePlate(value: String): String = value.trim().uppercase()

    @StringRes
    fun plateNo(value: String): Int? =
        if (PLATE_NO.matches(normalizePlate(value))) null else R.string.validation_plate_no

    @StringRes
    fun equipment(value: String): Int? =
        if (value.trim().length <= 255) null else R.string.validation_equipment

    @StringRes
    fun basePrice(value: String): Int? =
        if (value.trim().toLongOrNull()?.let { it in 0..10_000_000 } == true) null else R.string.validation_base_price

    @StringRes
    fun pricePerKm(value: String): Int? =
        if (value.trim().toLongOrNull()?.let { it in 0..1_000_000 } == true) null else R.string.validation_price_per_km
}
