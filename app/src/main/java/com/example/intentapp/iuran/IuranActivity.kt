package com.example.intentapp.iuran

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.view.View
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.intentapp.IntentApplication
import com.example.intentapp.R
import com.example.intentapp.auth.openLogin
import com.example.intentapp.databinding.ActivityIuranBinding
import com.example.intentapp.databinding.ItemTransparansiIuranBinding
import com.example.intentapp.home.HomeActivity
import com.example.intentapp.lomba.LombaActivity
import com.example.intentapp.pendaftaran.PendaftaranActivity
import com.example.intentapp.profile.ProfileActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class IuranActivity : AppCompatActivity() {

    private lateinit var binding: ActivityIuranBinding
    private val viewModel: IuranViewModel by viewModels()

    private val imagePickerLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val fileName = queryFileName(uri) ?: "bukti_pembayaran_${System.currentTimeMillis()}.jpg"
            viewModel.setProof(uri, fileName)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.DKGRAY),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.DKGRAY)
        )
        binding = ActivityIuranBinding.inflate(layoutInflater)
        setContentView(binding.root)

        applyInsets()
        bindSearchAndFilters()
        bindPaymentMethods()
        bindFormInputs()
        bindNavigation()
        observeUi()
    }

    override fun onStart() {
        super.onStart()
        if (!(application as IntentApplication).authRepository.hasSession) {
            openLogin()
            return
        }
    }

    private fun applyInsets() {
        val bottom = binding.iuranBottomNav.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(binding.iuranRoot) { _, insets ->
            val safe = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            binding.iuranRoot.updatePadding(left = safe.left, top = safe.top, right = safe.right)
            binding.iuranBottomNav.updatePadding(bottom = bottom + safe.bottom)
            insets
        }
        ViewCompat.requestApplyInsets(binding.iuranRoot)
    }

    private fun bindSearchAndFilters() = with(binding) {
        iuranSearch.doAfterTextChanged { text ->
            viewModel.setSearchQuery(text?.toString().orEmpty())
        }

        filterSemua.setOnClickListener { viewModel.setFilter("Semua") }
        filterLunas.setOnClickListener { viewModel.setFilter("Lunas") }
        filterBelumLunas.setOnClickListener { viewModel.setFilter("Belum Lunas") }

        pagePrev.setOnClickListener { viewModel.setPage(viewModel.uiState.value.currentPage - 1) }
        page1.setOnClickListener { viewModel.setPage(1) }
        page2.setOnClickListener { viewModel.setPage(2) }
        page3.setOnClickListener { viewModel.setPage(3) }
        page5.setOnClickListener { viewModel.setPage(viewModel.uiState.value.totalPages) }
        pageNext.setOnClickListener { viewModel.setPage(viewModel.uiState.value.currentPage + 1) }
    }

    private fun bindPaymentMethods() = with(binding) {
        tabQris.setOnClickListener { viewModel.selectPaymentTab(PaymentTab.QRIS) }
        tabTransfer.setOnClickListener { viewModel.selectPaymentTab(PaymentTab.TRANSFER) }

        btnUnduhQris.setOnClickListener {
            val bitmap = viewModel.uiState.value.qrisBitmap
            if (bitmap == null) {
                Toast.makeText(this@IuranActivity, "Gambar QRIS belum tersedia", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            saveQrisBitmapToGallery(bitmap)
        }

        btnCopyAtasNama.setOnClickListener {
            val text = transferAtasNamaVal.text.toString()
            copyToClipboard("Atas Nama", text)
            Snackbar.make(iuranRoot, "Nama rekening berhasil disalin", Snackbar.LENGTH_SHORT)
                .setAnchorView(iuranBottomNav)
                .show()
        }

        btnCopyNoRek.setOnClickListener {
            val text = transferNoRekVal.text.toString()
            copyToClipboard("Nomor Rekening", text)
            Snackbar.make(iuranRoot, "Nomor rekening berhasil disalin", Snackbar.LENGTH_SHORT)
                .setAnchorView(iuranBottomNav)
                .show()
        }
    }

    private fun bindFormInputs() = with(binding) {
        inputNamaKk.doAfterTextChanged { text ->
            if (inputNamaKk.hasFocus()) {
                viewModel.setCitizenName(text?.toString().orEmpty())
            }
        }

        inputNominal.doAfterTextChanged { text ->
            if (inputNominal.hasFocus()) {
                viewModel.setNominalText(text?.toString().orEmpty())
            }
        }

        layoutMetodeDropdown.setOnClickListener {
            val options = arrayOf("QRIS", "Transfer Bank")
            MaterialAlertDialogBuilder(this@IuranActivity)
                .setTitle(getString(R.string.iuran_label_metode))
                .setItems(options) { _, which ->
                    val chosen = options[which]
                    viewModel.selectMethod(chosen)
                }
                .show()
        }

        layoutUploadBox.setOnClickListener {
            imagePickerLauncher.launch("image/*")
        }

        btnKirimBukti.setOnClickListener {
            viewModel.submitPayment()
        }
    }

    private fun observeUi() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    renderUi(state)
                }
            }
        }
    }

    private fun renderUi(state: IuranUiState) = with(binding) {
        // Filter tabs style
        filterSemua.setBackgroundResource(if (state.activeFilter == "Semua") R.drawable.bg_lomba_filter_active else android.R.color.transparent)
        filterSemua.setTextColor(if (state.activeFilter == "Semua") Color.WHITE else getColor(R.color.home_muted))

        filterLunas.setBackgroundResource(if (state.activeFilter == "Lunas") R.drawable.bg_lomba_filter_active else android.R.color.transparent)
        filterLunas.setTextColor(if (state.activeFilter == "Lunas") Color.WHITE else getColor(R.color.home_muted))

        filterBelumLunas.setBackgroundResource(if (state.activeFilter == "Belum Lunas") R.drawable.bg_lomba_filter_active else android.R.color.transparent)
        filterBelumLunas.setTextColor(if (state.activeFilter == "Belum Lunas") Color.WHITE else getColor(R.color.home_muted))

        // Transparansi list
        transparansiContainer.removeAllViews()
        if (state.transparansiList.isEmpty()) {
            transparansiEmpty.isVisible = !state.isLoading
        } else {
            transparansiEmpty.isVisible = false
            state.transparansiList.forEachIndexed { index, item ->
                val card = ItemTransparansiIuranBinding.inflate(layoutInflater, transparansiContainer, false)
                card.itemWargaName.text = item.name
                card.itemWargaNominal.text = item.nominalFormatted
                card.itemWargaStatus.text = item.status.label
                card.itemWargaStatus.setTextColor(Color.parseColor(item.status.textColorHex))

                if (item.status == TransparansiStatus.BELUM_LUNAS || item.dateFormatted == "-") {
                    card.itemWargaDate.isVisible = false
                } else {
                    card.itemWargaDate.isVisible = true
                    card.itemWargaDate.text = item.dateFormatted
                }

                card.itemDivider.isVisible = index < state.transparansiList.size - 1
                transparansiContainer.addView(card.root)
            }
        }

        transparansiLastUpdated.isVisible = state.lastUpdatedText.isNotBlank()
        if (state.lastUpdatedText.isNotBlank()) {
            transparansiLastUpdated.text = "Terakhir diperbarui: ${state.lastUpdatedText}"
        }

        // Pagination buttons
        val cur = state.currentPage
        val total = state.totalPages
        pagePrev.isEnabled = cur > 1
        pagePrev.alpha = if (cur > 1) 1.0f else 0.35f
        pageNext.isEnabled = cur < total
        pageNext.alpha = if (cur < total) 1.0f else 0.35f

        page1.isVisible = total >= 1
        page2.isVisible = total >= 2
        page3.isVisible = total >= 3
        pageDots.isVisible = total > 4
        page5.isVisible = total >= 4
        if (total >= 4) {
            page5.text = total.toString()
        }

        val pageButtons = listOf(page1 to 1, page2 to 2, page3 to 3, page5 to total)
        pageButtons.forEach { (btn, pageNum) ->
            if (cur == pageNum) {
                btn.setBackgroundResource(R.drawable.bg_lomba_filter_active)
                btn.setTextColor(Color.WHITE)
            } else {
                btn.setBackgroundResource(android.R.color.transparent)
                btn.setTextColor(getColor(R.color.home_red))
            }
        }

        // Payment Tabs
        if (state.selectedTab == PaymentTab.QRIS) {
            tabQris.setBackgroundResource(R.drawable.bg_lomba_filter_active)
            tabQris.setTextColor(Color.WHITE)
            tabTransfer.setBackgroundResource(R.drawable.bg_iuran_tab_inactive)
            tabTransfer.setTextColor(getColor(R.color.home_muted))
            layoutQrisContent.isVisible = true
            layoutTransferContent.isVisible = false
        } else {
            tabTransfer.setBackgroundResource(R.drawable.bg_lomba_filter_active)
            tabTransfer.setTextColor(Color.WHITE)
            tabQris.setBackgroundResource(R.drawable.bg_iuran_tab_inactive)
            tabQris.setTextColor(getColor(R.color.home_muted))
            layoutQrisContent.isVisible = false
            layoutTransferContent.isVisible = true
        }

        // QRIS image
        if (state.qrisBitmap != null) {
            qrisImageView.isVisible = true
            qrisImageView.setImageBitmap(state.qrisBitmap)
            btnUnduhQris.isEnabled = true
        } else {
            qrisImageView.setImageDrawable(null)
            qrisImageView.isVisible = false
            btnUnduhQris.isEnabled = false
        }

        // Transfer info
        transferBankName.text = state.transferInfo.bankName
        transferAtasNamaVal.text = state.transferInfo.accountHolder
        transferNoRekVal.text = state.transferInfo.accountNumber

        // Form fields pre-fill if empty
        if (!inputNamaKk.hasFocus() && inputNamaKk.text.toString() != state.citizenName) {
            inputNamaKk.setText(state.citizenName)
        }
        if (!inputNominal.hasFocus() && inputNominal.text.toString() != state.nominalText) {
            inputNominal.setText(state.nominalText)
        }
        textSelectedMetode.text = state.selectedMethod

        // Upload state
        if (state.proofUri != null) {
            layoutUploadPlaceholder.isVisible = false
            layoutUploadSelected.isVisible = true
            imageProofPreview.setImageURI(state.proofUri)
            textProofFilename.text = state.proofFileName ?: "bukti_pembayaran.jpg"
        } else {
            layoutUploadPlaceholder.isVisible = true
            layoutUploadSelected.isVisible = false
        }

        btnKirimBukti.isEnabled = !state.isSubmitting
        btnKirimBukti.text = if (state.isSubmitting) getString(R.string.iuran_sending) else getString(R.string.iuran_action_kirim)

        // Events
        if (state.errorMessage != null) {
            Snackbar.make(iuranRoot, state.errorMessage, Snackbar.LENGTH_LONG)
                .setAnchorView(iuranBottomNav)
                .show()
            viewModel.clearMessages()
        }

        if (state.successMessage != null) {
            MaterialAlertDialogBuilder(this@IuranActivity)
                .setTitle("Pembayaran Berhasil Diajukan")
                .setMessage(state.successMessage)
                .setPositiveButton("Selesai") { dialog, _ ->
                    dialog.dismiss()
                }
                .show()
            viewModel.clearMessages()
        }
    }

    private fun saveQrisBitmapToGallery(bitmap: Bitmap) {
        lifecycleScope.launch {
            val saved = withContext(Dispatchers.IO) {
                try {
                    val filename = "QRIS_HUT_RI_${System.currentTimeMillis()}.png"
                    val contentValues = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/HUT_RI")
                            put(MediaStore.Images.Media.IS_PENDING, 1)
                        }
                    }
                    val resolver = contentResolver
                    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                        ?: return@withContext false
                    resolver.openOutputStream(uri)?.use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        contentValues.clear()
                        contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                        resolver.update(uri, contentValues, null, null)
                    }
                    true
                } catch (_: Exception) {
                    false
                }
            }
            val msg = if (saved) "QRIS berhasil disimpan ke galeri" else "Gagal menyimpan gambar QRIS"
            Toast.makeText(this@IuranActivity, msg, Toast.LENGTH_SHORT).show()
        }
    }

    private fun copyToClipboard(label: String, text: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, text)
        clipboard.setPrimaryClip(clip)
    }

    private fun queryFileName(uri: Uri): String? {
        var result: String? = null
        if (uri.scheme == "content") {
            val cursor: Cursor? = contentResolver.query(uri, null, null, null, null)
            cursor?.use {
                if (it.moveToFirst()) {
                    val index = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0) {
                        result = it.getString(index)
                    }
                }
            }
        }
        if (result == null) {
            result = uri.path?.substringAfterLast('/')
        }
        return result
    }

    private fun bindNavigation() = with(binding) {
        navHome.setOnClickListener {
            startActivity(Intent(this@IuranActivity, HomeActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            })
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        navLomba.setOnClickListener {
            startActivity(Intent(this@IuranActivity, LombaActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            })
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        navPendaftaran.setOnClickListener {
            startActivity(Intent(this@IuranActivity, PendaftaranActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            })
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        navFinance.setOnClickListener {
            iuranScroll.smoothScrollTo(0, 0)
        }
        navHistory.setOnClickListener {
            startActivity(Intent(this@IuranActivity, com.example.intentapp.histori.HistoriActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        navProfile.setOnClickListener {
            startActivity(Intent(this@IuranActivity, ProfileActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
    }
}

