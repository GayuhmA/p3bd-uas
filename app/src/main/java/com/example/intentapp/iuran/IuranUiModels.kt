package com.example.intentapp.iuran

import android.graphics.Bitmap
import android.net.Uri

enum class PaymentTab {
    QRIS, TRANSFER
}

enum class TransparansiStatus(val label: String, val textColorHex: String) {
    LUNAS("Lunas", "#1FA463"),
    BELUM_LUNAS("Belum Lunas", "#C8102E"),
    MENUNGGU_KONFIRMASI("Menunggu Konfirmasi", "#D48800"),
}

data class TransparansiUiModel(
    val idIuran: Long,
    val name: String,
    val nominalFormatted: String,
    val status: TransparansiStatus,
    val dateFormatted: String,
)

data class TransferInfoUiModel(
    val bankName: String = "Bank Central Asia (BCA)",
    val accountHolder: String = "Panitia Semarak HUT RI ke-81",
    val accountNumber: String = "88301928471",
)

data class IuranUiState(
    val isLoading: Boolean = false,
    val transparansiList: List<TransparansiUiModel> = emptyList(),
    val activeFilter: String = "Semua",
    val searchQuery: String = "",
    val currentPage: Int = 1,
    val totalPages: Int = 1,
    val lastUpdatedText: String = "Hari ini, 22:37 WIB",
    val selectedTab: PaymentTab = PaymentTab.QRIS,
    val transferInfo: TransferInfoUiModel = TransferInfoUiModel(),
    val qrisImageUrl: String? = null,
    val qrisBitmap: Bitmap? = null,
    val citizenName: String = "",
    val nominalText: String = "",
    val selectedMethod: String = "QRIS",
    val proofUri: Uri? = null,
    val proofFileName: String? = null,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val myPendingIuranId: Long? = null,
)

