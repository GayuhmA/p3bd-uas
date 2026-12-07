package com.example.intentapp.pendaftaran

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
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
import com.example.intentapp.databinding.ActivityPendaftaranBinding
import com.example.intentapp.databinding.ItemPendaftaranBinding
import com.example.intentapp.home.HomeActivity
import com.example.intentapp.lomba.LombaActivity
import com.example.intentapp.profile.ProfileActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class PendaftaranActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPendaftaranBinding
    private val viewModel: PendaftaranViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.DKGRAY),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.DKGRAY)
        )
        binding = ActivityPendaftaranBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyInsets()
        bindSearchAndFilters()
        bindNavigation()
        observeUi()
    }

    override fun onStart() {
        super.onStart()
        if (!(application as IntentApplication).authRepository.hasSession) {
            openLogin()
            return
        }
        viewModel.loadData()
    }

    private fun applyInsets() {
        val bottom = binding.pendaftaranBottomNav.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(binding.pendaftaranRoot) { _, insets ->
            val safe = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            binding.pendaftaranRoot.updatePadding(left = safe.left, top = safe.top, right = safe.right)
            binding.pendaftaranBottomNav.updatePadding(bottom = bottom + safe.bottom)
            insets
        }
        ViewCompat.requestApplyInsets(binding.pendaftaranRoot)
    }

    private fun bindSearchAndFilters() {
        binding.pendaftaranSearch.doAfterTextChanged { text ->
            viewModel.setSearchQuery(text?.toString().orEmpty())
        }

        val filterMap = listOf(
            binding.filterAll to "all",
            binding.filterReceived to "Diterima",
            binding.filterWaiting to "Menunggu",
            binding.filterRejected to "Ditolak",
        )
        filterMap.forEach { (view, key) ->
            view.setOnClickListener {
                viewModel.setFilter(key)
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

    private fun renderUi(state: PendaftaranUiState) {
        updateFilterTabs(state.activeFilter)

        binding.pendaftaranCards.removeAllViews()

        if (state.filteredItems.isEmpty()) {
            binding.emptyPendaftaranCard.isVisible = !state.isLoading
            if (state.searchQuery.isNotBlank()) {
                binding.emptyPendaftaranTitle.text = "Pendaftaran Tidak Ditemukan"
                binding.emptyPendaftaranDesc.text = "Tidak ada hasil untuk \"${state.searchQuery}\""
            } else if (state.activeFilter != "all") {
                binding.emptyPendaftaranTitle.text = "Tidak Ada Pendaftaran"
                binding.emptyPendaftaranDesc.text = "Tidak ada pendaftaran dengan status ${state.activeFilter}."
            } else {
                binding.emptyPendaftaranTitle.text = "Belum Ada Pendaftaran"
                binding.emptyPendaftaranDesc.text = "Anda belum mendaftar perlombaan apapun."
            }
        } else {
            binding.emptyPendaftaranCard.isVisible = false
            state.filteredItems.forEach { item ->
                val card = ItemPendaftaranBinding.inflate(layoutInflater, binding.pendaftaranCards, false)
                val displayStatus = item.status.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                card.registrationName.text = item.name
                card.registrationDate.text = item.date
                card.registrationLocation.text = item.location
                card.registrationStatus.text = displayStatus

                when {
                    item.status.equals("Diterima", ignoreCase = true) -> {
                        card.registrationStatus.setBackgroundResource(R.drawable.bg_lomba_status_open)
                        card.registrationStatus.setTextColor(Color.WHITE)
                        card.registrationName.setTextColor(Color.parseColor("#55253C"))
                        card.registrationDate.setTextColor(getColor(R.color.home_ink))
                        card.registrationLocation.setTextColor(getColor(R.color.home_muted))
                        card.root.setCardBackgroundColor(getColor(R.color.home_white))
                        card.registrationCancel.isVisible = false
                        card.registrationError.isVisible = false
                    }
                    item.status.equals("Menunggu", ignoreCase = true) -> {
                        card.registrationStatus.setBackgroundResource(R.drawable.bg_lomba_category_dewasa)
                        card.registrationStatus.setTextColor(Color.parseColor("#A96500"))
                        card.registrationName.setTextColor(Color.parseColor("#55253C"))
                        card.registrationDate.setTextColor(getColor(R.color.home_ink))
                        card.registrationLocation.setTextColor(getColor(R.color.home_muted))
                        card.root.setCardBackgroundColor(getColor(R.color.home_white))
                        card.registrationCancel.isVisible = item.canCancel
                        card.registrationCancel.setOnClickListener {
                            confirmCancel(item)
                        }
                        card.registrationError.isVisible = false
                    }
                    item.status.equals("Dibatalkan", ignoreCase = true) -> {
                        card.registrationStatus.setBackgroundResource(R.drawable.bg_lomba_status_closed)
                        card.registrationStatus.setTextColor(Color.WHITE)
                        card.registrationName.setTextColor(Color.parseColor("#858B9B"))
                        card.registrationDate.setTextColor(Color.parseColor("#858B9B"))
                        card.registrationLocation.setTextColor(Color.parseColor("#858B9B"))
                        card.root.setCardBackgroundColor(Color.parseColor("#F0F0F4"))
                        card.registrationCancel.isVisible = false
                        card.registrationError.isVisible = false
                    }
                    else -> { // Ditolak
                        card.registrationStatus.setBackgroundResource(R.drawable.bg_lomba_status_closed)
                        card.registrationStatus.setTextColor(Color.WHITE)
                        card.registrationName.setTextColor(Color.parseColor("#858B9B"))
                        card.registrationDate.setTextColor(Color.parseColor("#858B9B"))
                        card.registrationLocation.setTextColor(Color.parseColor("#858B9B"))
                        card.root.setCardBackgroundColor(Color.parseColor("#F0F0F4"))
                        card.registrationCancel.isVisible = false
                        if (!item.rejectionReason.isNullOrBlank()) {
                            card.registrationError.isVisible = true
                            card.registrationError.text = item.rejectionReason
                        } else {
                            card.registrationError.isVisible = false
                        }
                    }
                }
                binding.pendaftaranCards.addView(card.root)
            }
        }

        if (state.successMessage != null) {
            Snackbar.make(binding.pendaftaranRoot, state.successMessage, Snackbar.LENGTH_LONG)
                .setAnchorView(binding.pendaftaranBottomNav)
                .show()
            viewModel.clearMessages()
        }

        if (state.errorMessage != null) {
            Snackbar.make(binding.pendaftaranRoot, state.errorMessage, Snackbar.LENGTH_LONG)
                .setAnchorView(binding.pendaftaranBottomNav)
                .show()
            viewModel.clearMessages()
        }
    }

    private fun confirmCancel(item: PendaftaranUiModel) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Batalkan Pendaftaran?")
            .setMessage("Apakah Anda yakin ingin membatalkan pendaftaran untuk ${item.name}?")
            .setPositiveButton("Ya, Batalkan") { _, _ ->
                viewModel.batalkanPendaftaran(item.idPendaftaran)
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun updateFilterTabs(activeKey: String) {
        val tabs = listOf(
            binding.filterAll to "all",
            binding.filterReceived to "Diterima",
            binding.filterWaiting to "Menunggu",
            binding.filterRejected to "Ditolak",
        )
        tabs.forEach { (tab, key) ->
            val isActive = activeKey == key
            tab.setBackgroundResource(if (isActive) R.drawable.bg_lomba_filter_active else android.R.color.transparent)
            tab.setTextColor(if (isActive) Color.WHITE else getColor(R.color.home_muted))
        }
    }

    private fun bindNavigation() = with(binding) {
        navHome.setOnClickListener {
            startActivity(Intent(this@PendaftaranActivity, HomeActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            })
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        navLomba.setOnClickListener {
            startActivity(Intent(this@PendaftaranActivity, LombaActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            })
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        navProfile.setOnClickListener {
            startActivity(Intent(this@PendaftaranActivity, ProfileActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        navFinance.setOnClickListener {
            startActivity(Intent(this@PendaftaranActivity, com.example.intentapp.iuran.IuranActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        navHistory.setOnClickListener {
            startActivity(Intent(this@PendaftaranActivity, com.example.intentapp.histori.HistoriActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
    }
}
