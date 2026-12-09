package com.example.intentapp.home

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.children
import androidx.core.view.doOnLayout
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.intentapp.R
import com.example.intentapp.IntentApplication
import com.example.intentapp.auth.openLogin
import com.example.intentapp.lomba.LombaActivity
import com.example.intentapp.pendaftaran.PendaftaranActivity
import com.example.intentapp.profile.ProfileActivity
import com.example.intentapp.databinding.ActivityHomeBinding
import com.example.intentapp.databinding.ItemHomeEmptyMatchBinding
import com.example.intentapp.databinding.ItemHomeMatchBinding
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class HomeActivity : AppCompatActivity() {
    private lateinit var binding: ActivityHomeBinding
    private val viewModel: HomeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.DKGRAY),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.DKGRAY),
        )
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyInsets()
        setUpNavigation()
        observeData()
    }

    override fun onStart() {
        super.onStart()
        if (!(application as IntentApplication).authRepository.hasSession) {
            openLogin()
        } else {
            viewModel.loadHomeData()
        }
    }

    private fun observeData() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    renderUiState(state)
                }
            }
        }
    }

    private fun applyInsets() = with(binding) {
        val navigationPadding = bottomNavigation.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val safeArea = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout(),
            )
            root.updatePadding(left = safeArea.left, top = safeArea.top, right = safeArea.right)
            bottomNavigation.updatePadding(bottom = navigationPadding + safeArea.bottom)
            insets
        }
        ViewCompat.requestApplyInsets(root)
        listOf(homeBrand, heroTitle, announcementTitle, liveTitle).forEach {
            ViewCompat.setAccessibilityHeading(it, true)
        }
    }

    private fun renderUiState(state: HomeUiState) = with(binding) {
        if (!state.heroTitle.isNullOrBlank()) {
            heroTitle.text = state.heroTitle
        }

        val announcement = state.announcement
        if (announcement != null) {
            announcementBadge.isVisible = true
            announcementBadge.text = getString(R.string.home_latest)
            announcementTime.isVisible = true
            announcementTime.text = announcement.time
            announcementTitle.text = announcement.title
            announcementSummary.text = announcement.summary
            announcementDetail.isVisible = true
            announcementDetail.setOnClickListener { showAnnouncement(announcement) }
        } else if (state.isLoading) {
            announcementBadge.isVisible = false
            announcementTime.isVisible = false
            announcementTitle.text = ""
            announcementSummary.text = ""
            announcementDetail.isVisible = false
        } else {
            announcementBadge.isVisible = true
            announcementBadge.text = getString(R.string.home_latest)
            announcementTime.isVisible = true
            announcementTime.text = ""
            announcementTitle.text = getString(R.string.home_no_announcement_title)
            announcementSummary.text = getString(R.string.home_no_announcement_desc)
            announcementDetail.isVisible = false
        }

        notificationsButton.setOnClickListener {
            val notifications = state.notifications
            if (notifications.isNotEmpty()) {
                val latest = notifications.first()
                MaterialAlertDialogBuilder(this@HomeActivity)
                    .setTitle(latest.judul ?: getString(R.string.home_notifications))
                    .setMessage(latest.pesan ?: "")
                    .setPositiveButton(R.string.home_close, null)
                    .show()
            } else if (state.announcement != null) {
                showAnnouncement(state.announcement)
            } else {
                Snackbar.make(binding.root, getString(R.string.home_no_announcement_desc), Snackbar.LENGTH_SHORT)
                    .setAnchorView(binding.bottomNavigation)
                    .show()
            }
        }

        matchesContainer.removeAllViews()
        if (state.matches.isEmpty()) {
            if (!state.isLoading) {
                ItemHomeEmptyMatchBinding.inflate(layoutInflater, matchesContainer, true)
            }
        } else {
            state.matches.forEach { match ->
                val card = ItemHomeMatchBinding.inflate(layoutInflater, matchesContainer, false)
                card.matchTitle.text = match.title
                card.stage.text = match.stage
                card.location.text = match.location
                card.firstTeam.text = match.firstTeam
                card.secondTeam.text = match.secondTeam
                card.root.contentDescription = getString(
                    R.string.home_match_accessibility,
                    match.title, match.location, match.firstTeam, match.secondTeam,
                )
                card.root.setOnClickListener {
                    MaterialAlertDialogBuilder(this@HomeActivity)
                        .setTitle(match.title)
                        .setMessage(
                            getString(
                                R.string.home_match_detail,
                                match.stage, match.location, match.firstTeam, match.secondTeam,
                            ),
                        )
                        .setPositiveButton(R.string.home_close, null)
                        .show()
                }
                matchesContainer.addView(card.root)
            }
        }
        matchesScroll.doOnLayout { resizeMatchCards() }
        matchesScroll.addOnLayoutChangeListener { _, left, _, right, _, oldLeft, _, oldRight, _ ->
            if (right - left != oldRight - oldLeft) resizeMatchCards()
        }
    }

    private fun resizeMatchCards() = with(binding) {
        val availableWidth = matchesScroll.width - matchesScroll.paddingLeft - matchesScroll.paddingRight
        if (availableWidth <= 0) return@with
        val cardWidth = minOf((availableWidth * 0.93f).toInt(), dp(400))
        matchesContainer.children.forEach { card ->
            val targetWidth = if (matchesContainer.childCount == 1) minOf(availableWidth, dp(400)) else cardWidth
            val lp = card.layoutParams
            if (lp != null && lp.width != targetWidth) {
                lp.width = targetWidth
                card.layoutParams = lp
            }
        }
    }

    private fun showAnnouncement(announcement: AnnouncementUiModel) {
        MaterialAlertDialogBuilder(this)
            .setTitle(announcement.title)
            .setMessage("${announcement.time}\n\n${announcement.body}")
            .setPositiveButton(R.string.home_close, null)
            .show()
    }

    private fun setUpNavigation() = with(binding) {
        navHome.isSelected = true
        navHome.setOnClickListener { homeScroll.smoothScrollTo(0, 0) }
        navCompetitions.setOnClickListener {
            startActivity(Intent(this@HomeActivity, LombaActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        navParticipants.setOnClickListener {
            startActivity(Intent(this@HomeActivity, PendaftaranActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        navFinance.setOnClickListener {
            startActivity(Intent(this@HomeActivity, com.example.intentapp.iuran.IuranActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        navHistory.setOnClickListener {
            startActivity(Intent(this@HomeActivity, com.example.intentapp.histori.HistoriActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        navProfile.setOnClickListener {
            startActivity(Intent(this@HomeActivity, ProfileActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
    }

    private fun bindUpcomingDestination(view: View, @StringRes title: Int) {
        view.setOnClickListener {
            Snackbar.make(binding.root, getString(R.string.home_feature_unavailable, getString(title)), Snackbar.LENGTH_SHORT)
                .setAnchorView(binding.bottomNavigation)
                .show()
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
