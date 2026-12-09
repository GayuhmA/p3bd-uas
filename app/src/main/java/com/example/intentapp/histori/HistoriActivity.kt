package com.example.intentapp.histori

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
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
import com.example.intentapp.databinding.ActivityHistoriBinding
import com.example.intentapp.databinding.ItemHistoriLombaBinding
import com.example.intentapp.home.HomeActivity
import com.example.intentapp.iuran.IuranActivity
import com.example.intentapp.lomba.LombaActivity
import com.example.intentapp.pendaftaran.PendaftaranActivity
import com.example.intentapp.profile.ProfileActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class HistoriActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHistoriBinding
    private val viewModel: HistoriViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.DKGRAY),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.DKGRAY)
        )
        binding = ActivityHistoriBinding.inflate(layoutInflater)
        setContentView(binding.root)

        applyInsets()
        bindSearchAndActions()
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
        val bottom = binding.historiBottomNav.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(binding.historiRoot) { _, insets ->
            val safe = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            binding.historiRoot.updatePadding(left = safe.left, top = safe.top, right = safe.right)
            binding.historiBottomNav.updatePadding(bottom = bottom + safe.bottom)
            insets
        }
        ViewCompat.requestApplyInsets(binding.historiRoot)
    }

    private fun bindSearchAndActions() = with(binding) {
        historiSearch.doAfterTextChanged { text ->
            viewModel.setSearchQuery(text?.toString().orEmpty())
        }

        cardPeriodeDropdown.setOnClickListener {
            val periodes = viewModel.uiState.value.periodes
            if (periodes.isNotEmpty()) {
                val items = periodes.map { "Tahun ${it.tahun} (HUT RI ke-${it.edition})" }.toTypedArray()
                MaterialAlertDialogBuilder(this@HistoriActivity)
                    .setTitle("Pilih Periode Histori")
                    .setItems(items) { _, which ->
                        viewModel.selectPeriode(periodes[which])
                    }
                    .show()
            }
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

    private fun renderUi(state: HistoriUiState) = with(binding) {
        val selected = state.selectedPeriode
        cardPeriodeDropdown.isVisible = selected != null
        cardSummary.isVisible = selected != null

        if (selected != null) {
            // Dropdown label: "Kilas Balik Semarak 2025" with 2025 in red
            val dropdownFull = getString(R.string.histori_kilas_balik_prefix) + selected.tahun
            val dropdownSpan = SpannableString(dropdownFull)
            val yrStart = dropdownFull.indexOf(selected.tahun)
            if (yrStart >= 0) {
                dropdownSpan.setSpan(
                    ForegroundColorSpan(getColor(R.color.home_red)),
                    yrStart,
                    yrStart + selected.tahun.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                dropdownSpan.setSpan(
                    StyleSpan(Typeface.BOLD),
                    yrStart,
                    yrStart + selected.tahun.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
            textDropdownLabel.text = dropdownSpan

            // Summary Card edition: "Semarak HUT RI Ke- 80" with 80 in red
            val editionFull = getString(R.string.histori_semarak_prefix) + selected.edition
            val editionSpan = SpannableString(editionFull)
            val edStart = editionFull.indexOf(selected.edition)
            if (edStart >= 0) {
                editionSpan.setSpan(
                    ForegroundColorSpan(getColor(R.color.home_red)),
                    edStart,
                    edStart + selected.edition.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                editionSpan.setSpan(
                    StyleSpan(Typeface.BOLD),
                    edStart,
                    edStart + selected.edition.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
            textSummaryEdition.text = editionSpan
            textSummaryDate.text = selected.dateRange
            textSummaryTitle.text = selected.themeTitle
            textSummaryDesc.text = selected.description
        }

        // Render Lombas
        lombaContainer.removeAllViews()
        if (state.filteredLombas.isEmpty()) {
            lombaEmpty.isVisible = !state.isLoading
        } else {
            lombaEmpty.isVisible = false
            state.filteredLombas.forEach { item ->
                val card = ItemHistoriLombaBinding.inflate(layoutInflater, lombaContainer, false)
                card.lombaName.text = item.name

                card.lombaCategory.text = item.categoryName
                when (item.categoryName.lowercase()) {
                    "anak-anak", "anak" -> {
                        card.lombaCategory.setBackgroundResource(R.drawable.bg_lomba_category_anak)
                        card.lombaCategory.setTextColor(getColor(R.color.lomba_category_anak_text))
                    }
                    "dewasa" -> {
                        card.lombaCategory.setBackgroundResource(R.drawable.bg_lomba_category_dewasa)
                        card.lombaCategory.setTextColor(getColor(R.color.lomba_category_dewasa_text))
                    }
                    else -> {
                        card.lombaCategory.setBackgroundResource(R.drawable.bg_lomba_category_umum)
                        card.lombaCategory.setTextColor(getColor(R.color.lomba_category_umum_text))
                    }
                }

                card.lombaParticipants.text = item.participantInfo
                card.lombaLocation.text = item.location

                // "Pemenang: <winnerName>" with "Pemenang:" regular and winner bold
                val fullWinner = "Pemenang: ${item.winnerName}"
                val spanWinner = SpannableString(fullWinner)
                val colonIdx = fullWinner.indexOf(":")
                if (colonIdx >= 0) {
                    spanWinner.setSpan(
                        StyleSpan(Typeface.BOLD),
                        colonIdx + 1,
                        fullWinner.length,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                }
                card.lombaWinner.text = spanWinner

                lombaContainer.addView(card.root)
            }
        }
    }

    private fun bindNavigation() = with(binding) {
        navHome.setOnClickListener {
            startActivity(Intent(this@HistoriActivity, HomeActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            })
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        navLomba.setOnClickListener {
            startActivity(Intent(this@HistoriActivity, LombaActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            })
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        navPendaftaran.setOnClickListener {
            startActivity(Intent(this@HistoriActivity, PendaftaranActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            })
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        navFinance.setOnClickListener {
            startActivity(Intent(this@HistoriActivity, IuranActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            })
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        navHistory.setOnClickListener {
            historiScroll.smoothScrollTo(0, 0)
        }
        navProfile.setOnClickListener {
            startActivity(Intent(this@HistoriActivity, ProfileActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
    }
}

