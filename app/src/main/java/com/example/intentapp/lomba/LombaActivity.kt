package com.example.intentapp.lomba

import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.Window
import android.view.WindowManager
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
import com.example.intentapp.databinding.ActivityLombaBinding
import com.example.intentapp.databinding.ItemLombaRegistrationBinding
import com.example.intentapp.databinding.ItemLombaScheduleBinding
import com.example.intentapp.home.HomeActivity
import com.example.intentapp.pendaftaran.PendaftaranActivity
import com.example.intentapp.profile.ProfileActivity
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class LombaActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLombaBinding
    private val viewModel: LombaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.DKGRAY),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.DKGRAY),
        )
        binding = ActivityLombaBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyInsets()
        bindFilters()
        bindSearch()
        setUpNavigation()
        observeData()
    }

    override fun onStart() {
        super.onStart()
        if (!(application as IntentApplication).authRepository.hasSession) {
            openLogin()
        } else {
            viewModel.loadData()
        }
    }

    // ── Insets ────────────────────────────────────────────────────────────────

    private fun applyInsets() = with(binding) {
        val navPadding = lombaBottomNav.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(lombaRoot) { _, insets ->
            val safe = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            lombaRoot.updatePadding(left = safe.left, top = safe.top, right = safe.right)
            lombaBottomNav.updatePadding(bottom = navPadding + safe.bottom)
            insets
        }
        ViewCompat.requestApplyInsets(lombaRoot)
    }

    // ── Data Observation ──────────────────────────────────────────────────────

    private fun observeData() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    renderUiState(state)
                }
            }
        }
    }

    private fun renderUiState(state: LombaUiState) = with(binding) {
        updateFilterTabs(state.scheduleFilter)

        // Render Schedules
        scheduleContainer.removeAllViews()
        if (state.filteredSchedules.isEmpty()) {
            emptyScheduleCard.isVisible = !state.isLoading
            emptyScheduleTitle.text = when {
                state.searchQuery.isNotBlank() -> getString(R.string.lomba_empty_schedule_title)
                state.scheduleFilter == ScheduleFilter.UPCOMING -> getString(R.string.lomba_empty_schedule_upcoming_title)
                state.scheduleFilter == ScheduleFilter.DONE -> getString(R.string.lomba_empty_schedule_done_title)
                else -> getString(R.string.lomba_empty_schedule_title)
            }
            emptyScheduleDesc.text = when {
                state.searchQuery.isNotBlank() -> getString(R.string.lomba_empty_schedule_search)
                state.scheduleFilter == ScheduleFilter.UPCOMING -> getString(R.string.lomba_empty_schedule_upcoming_desc)
                state.scheduleFilter == ScheduleFilter.DONE -> getString(R.string.lomba_empty_schedule_done_desc)
                else -> getString(R.string.lomba_empty_schedule_desc)
            }
        } else {
            emptyScheduleCard.isVisible = false
            state.filteredSchedules.forEach { item ->
                val card = ItemLombaScheduleBinding.inflate(layoutInflater, scheduleContainer, false)
                card.scheduleName.text = item.name
                card.scheduleLocation.text = item.location
                card.scheduleTime.text = item.time

                if (item.status != null) {
                    card.scheduleStatus.isVisible = true
                    card.scheduleStatus.text = getString(item.status.labelRes)
                    card.scheduleStatus.setBackgroundResource(item.status.backgroundRes)
                } else {
                    card.scheduleStatus.isVisible = false
                }
                scheduleContainer.addView(card.root)
            }
        }

        // Render Registrations
        registrationContainer.removeAllViews()
        if (state.filteredRegistrations.isEmpty()) {
            emptyRegistrationCard.isVisible = !state.isLoading
            emptyRegistrationTitle.text = if (state.searchQuery.isNotBlank()) {
                getString(R.string.lomba_empty_registration_search_title)
            } else {
                getString(R.string.lomba_empty_registration_title)
            }
            emptyRegistrationDesc.text = if (state.searchQuery.isNotBlank()) {
                getString(R.string.lomba_empty_registration_search_desc)
            } else {
                getString(R.string.lomba_empty_registration_desc)
            }
        } else {
            emptyRegistrationCard.isVisible = false
            state.filteredRegistrations.forEach { item ->
                val card = ItemLombaRegistrationBinding.inflate(layoutInflater, registrationContainer, false)
                card.regCategory.text = item.categoryName.ifBlank { getString(item.category.labelRes) }
                card.regCategory.setBackgroundResource(item.category.backgroundRes)
                card.regCategory.setTextColor(getColor(item.category.textColorRes))

                card.regName.text = item.name
                card.regDate.text = item.date
                card.regInfo.text = item.info

                when {
                    item.isRegistered -> {
                        card.regStatus.text = getString(R.string.lomba_status_terdaftar)
                        card.regStatus.setBackgroundResource(R.drawable.bg_lomba_status_open)
                        card.regRegisterBtn.isEnabled = false
                        card.regRegisterBtn.text = getString(R.string.lomba_status_terdaftar)
                        card.regRegisterBtn.backgroundTintList = getColorStateList(R.color.lomba_btn_disabled)
                        card.regRegisterBtn.setOnClickListener(null)
                    }
                    item.isOpen -> {
                        card.regStatus.text = getString(R.string.lomba_status_dibuka)
                        card.regStatus.setBackgroundResource(R.drawable.bg_lomba_status_open)
                        card.regRegisterBtn.isEnabled = !state.isRegistering
                        card.regRegisterBtn.text = getString(R.string.lomba_register_action)
                        card.regRegisterBtn.backgroundTintList = getColorStateList(R.color.home_red)
                        card.regRegisterBtn.setOnClickListener {
                            viewModel.daftarLomba(item.idLomba)
                        }
                    }
                    else -> {
                        card.regStatus.text = getString(R.string.lomba_status_ditutup)
                        card.regStatus.setBackgroundResource(R.drawable.bg_lomba_status_closed)
                        card.regRegisterBtn.isEnabled = false
                        card.regRegisterBtn.text = getString(R.string.lomba_status_ditutup)
                        card.regRegisterBtn.backgroundTintList = getColorStateList(R.color.lomba_btn_disabled)
                        card.regRegisterBtn.setOnClickListener(null)
                    }
                }
                registrationContainer.addView(card.root)
            }
        }

        // Handle one-time events
        if (state.registrationSuccessMessage != null) {
            showRegistrationSuccess()
            viewModel.clearEvents()
        }
        if (state.errorMessage != null) {
            Snackbar.make(lombaRoot, state.errorMessage, Snackbar.LENGTH_LONG)
                .setAnchorView(lombaBottomNav)
                .show()
            viewModel.clearEvents()
        }
    }

    // ── Filters & Search ──────────────────────────────────────────────────────

    private fun bindFilters() = with(binding) {
        filterAll.setOnClickListener { viewModel.setFilter(ScheduleFilter.ALL) }
        filterUpcoming.setOnClickListener { viewModel.setFilter(ScheduleFilter.UPCOMING) }
        filterDone.setOnClickListener { viewModel.setFilter(ScheduleFilter.DONE) }
    }

    private fun updateFilterTabs(filter: ScheduleFilter) = with(binding) {
        val tabs = listOf(
            filterAll to ScheduleFilter.ALL,
            filterUpcoming to ScheduleFilter.UPCOMING,
            filterDone to ScheduleFilter.DONE,
        )
        tabs.forEach { (tab, type) ->
            val isActive = filter == type
            tab.setBackgroundResource(
                if (isActive) R.drawable.bg_lomba_filter_active else R.drawable.bg_lomba_filter_inactive
            )
            tab.setTextColor(if (isActive) Color.WHITE else getColor(R.color.home_ink))
        }
    }

    private fun bindSearch() = with(binding) {
        lombaSearch.doAfterTextChanged { text ->
            viewModel.setSearchQuery(text?.toString().orEmpty())
        }
    }

    // ── Dialogs ───────────────────────────────────────────────────────────────

    private fun showRegistrationSuccess() {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_lomba_success)
        dialog.setCancelable(true)
        dialog.findViewById<View>(R.id.dialog_close).setOnClickListener { dialog.dismiss() }
        dialog.setOnShowListener {
            dialog.window?.apply {
                setBackgroundDrawableResource(android.R.color.transparent)
                setLayout(
                    (resources.displayMetrics.widthPixels - dp(32)).coerceAtLeast(dp(280)),
                    WindowManager.LayoutParams.WRAP_CONTENT,
                )
                addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                attributes = attributes.apply { dimAmount = 0.38f }
            }
        }
        dialog.show()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    // ── Navigation ────────────────────────────────────────────────────────────

    private fun setUpNavigation() = with(binding) {
        navHome.setOnClickListener {
            startActivity(Intent(this@LombaActivity, HomeActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            })
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        navProfile.setOnClickListener {
            startActivity(Intent(this@LombaActivity, ProfileActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        navParticipants.setOnClickListener {
            startActivity(Intent(this@LombaActivity, PendaftaranActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        navFinance.setOnClickListener {
            startActivity(Intent(this@LombaActivity, com.example.intentapp.iuran.IuranActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        navHistory.setOnClickListener {
            startActivity(Intent(this@LombaActivity, com.example.intentapp.histori.HistoriActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        lombaNotifications.setOnClickListener {
            Snackbar.make(lombaRoot, getString(R.string.home_notifications), Snackbar.LENGTH_SHORT)
                .setAnchorView(lombaBottomNav)
                .show()
        }
    }
}
