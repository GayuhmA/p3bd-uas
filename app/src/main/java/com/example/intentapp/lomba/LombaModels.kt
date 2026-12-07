package com.example.intentapp.lomba

import com.example.intentapp.R

/** Visual state for a schedule row's status badge. */
enum class ScheduleStatus(
    val labelRes: Int,
    val backgroundRes: Int,
) {
    SEGERA(R.string.lomba_status_segera, R.drawable.bg_lomba_badge_segera),
    SELESAI(R.string.lomba_status_selesai, R.drawable.bg_lomba_badge_selesai),
}

/** Category tag shown at the top-left of a registration card. */
enum class RegistrationCategory(
    val labelRes: Int,
    val backgroundRes: Int,
    val textColorRes: Int,
) {
    DEWASA(R.string.lomba_category_dewasa, R.drawable.bg_lomba_category_dewasa, R.color.lomba_category_dewasa_text),
    UMUM(R.string.lomba_category_umum, R.drawable.bg_lomba_category_umum, R.color.lomba_category_umum_text),
    ANAK(R.string.lomba_category_anak, R.drawable.bg_lomba_category_anak, R.color.lomba_category_anak_text),
}

fun String?.toRegistrationCategory(): RegistrationCategory = when {
    this.isNullOrBlank() -> RegistrationCategory.UMUM
    contains("dewasa", ignoreCase = true) -> RegistrationCategory.DEWASA
    contains("anak", ignoreCase = true) -> RegistrationCategory.ANAK
    else -> RegistrationCategory.UMUM
}

fun String?.toScheduleStatus(): ScheduleStatus? = when {
    this.isNullOrBlank() -> null
    contains("segera", ignoreCase = true) -> ScheduleStatus.SEGERA
    contains("selesai", ignoreCase = true) -> ScheduleStatus.SELESAI
    else -> null
}
