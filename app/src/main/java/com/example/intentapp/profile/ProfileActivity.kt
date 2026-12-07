package com.example.intentapp.profile

import android.app.DatePickerDialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.intentapp.IntentApplication
import com.example.intentapp.R
import com.example.intentapp.auth.openLogin
import com.example.intentapp.databinding.ActivityProfileBinding
import com.example.intentapp.databinding.DialogEditProfileBinding
import com.example.intentapp.databinding.DialogKelolaSandiBinding
import com.example.intentapp.histori.HistoriActivity
import com.example.intentapp.home.HomeActivity
import com.example.intentapp.iuran.IuranActivity
import com.example.intentapp.lomba.LombaActivity
import com.example.intentapp.pendaftaran.PendaftaranActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import java.util.Calendar

class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding
    private val viewModel: ProfileViewModel by viewModels()
    private var openingLogin = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.DKGRAY),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.DKGRAY),
        )
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        applyInsets()
        bindNavigation()
        bindActions()
        observeProfile()
    }

    override fun onStart() {
        super.onStart()
        if (!(application as IntentApplication).authRepository.hasSession) {
            openLogin()
            return
        }
    }

    private fun applyInsets() {
        val bottomNavPadding = binding.profileBottomNav.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(binding.profileRoot) { _, insets ->
            val safeArea = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            binding.profileRoot.updatePadding(
                left = safeArea.left,
                top = safeArea.top,
                right = safeArea.right,
            )
            binding.profileBottomNav.updatePadding(bottom = bottomNavPadding + safeArea.bottom)
            insets
        }
        ViewCompat.requestApplyInsets(binding.profileRoot)
    }

    private fun bindNavigation() = with(binding) {
        navHome.setOnClickListener {
            startActivity(Intent(this@ProfileActivity, HomeActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            })
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        navLomba.setOnClickListener {
            startActivity(Intent(this@ProfileActivity, LombaActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            })
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        navPendaftaran.setOnClickListener {
            startActivity(Intent(this@ProfileActivity, PendaftaranActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            })
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        navFinance.setOnClickListener {
            startActivity(Intent(this@ProfileActivity, IuranActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            })
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        navHistory.setOnClickListener {
            startActivity(Intent(this@ProfileActivity, HistoriActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            })
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        navProfile.setOnClickListener {
            profileScroll.smoothScrollTo(0, 0)
        }
    }

    private fun bindActions() = with(binding) {
        profileNotifications.setOnClickListener {
            MaterialAlertDialogBuilder(this@ProfileActivity)
                .setTitle("Notifikasi")
                .setMessage("Tidak ada notifikasi baru untuk Anda saat ini.")
                .setPositiveButton("Tutup", null)
                .show()
        }

        btnEditProfile.setOnClickListener {
            showEditProfileDialog()
        }

        btnContactRw.setOnClickListener {
            val phone = viewModel.state.value.rwPhone
            openWhatsApp(phone, "Halo Ketua RW 05")
        }

        btnContactRt.setOnClickListener {
            val phone = viewModel.state.value.rtPhone
            openWhatsApp(phone, "Halo Ketua RT 03")
        }

        btnKelolaSandi.setOnClickListener {
            showKelolaSandiDialog()
        }

        btnLogout.setOnClickListener {
            MaterialAlertDialogBuilder(this@ProfileActivity)
                .setTitle("Konfirmasi Logout")
                .setMessage("Apakah Anda yakin ingin keluar dari akun ini?")
                .setPositiveButton("Logout") { _, _ ->
                    viewModel.logout()
                }
                .setNegativeButton("Batal", null)
                .show()
        }
    }

    private fun observeProfile() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    with(binding) {
                        val initial = state.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "H"
                        textAvatarInitial.text = initial
                        textNavInitial.text = initial

                        textProfileName.text = state.name
                        textProfileRole.text = state.role
                        textValueNama.text = state.name
                        textValueTtl.text = state.ttlFormatted
                        textValueAlamat.text = state.alamat
                        textValuePhone.text = state.noHp

                        textRwName.text = state.rwName
                        textRwTitle.text = state.rwTitle
                        textRtName.text = state.rtName
                        textRtTitle.text = state.rtTitle

                        profileProgress.isVisible = state.isLoading || state.isLoggingOut
                        profileStatus.text = state.error
                        profileStatus.isVisible = state.error != null
                    }
                    if (state.isLoggedOut && !openingLogin) {
                        openingLogin = true
                        openLogin()
                    }
                }
            }
        }
    }

    private fun showEditProfileDialog() {
        val current = viewModel.state.value
        val dialogBinding = DialogEditProfileBinding.inflate(LayoutInflater.from(this))
        val dialog = MaterialAlertDialogBuilder(this)
            .setView(dialogBinding.root)
            .create()

        dialogBinding.editNama.setText(current.name)
        dialogBinding.editTempatLahir.setText(current.tempatLahir)
        dialogBinding.editTanggalLahir.setText(current.tanggalLahir)
        dialogBinding.editAlamat.setText(current.alamat)
        dialogBinding.editNoHp.setText(current.noHp)

        dialogBinding.editTanggalLahir.setOnClickListener {
            val cal = Calendar.getInstance()
            try {
                val parts = dialogBinding.editTanggalLahir.text.toString().trim().split("-")
                if (parts.size == 3) {
                    cal.set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt())
                }
            } catch (_: Exception) {}

            DatePickerDialog(
                this,
                { _, year, month, dayOfMonth ->
                    val formatted = String.format("%04d-%02d-%02d", year, month + 1, dayOfMonth)
                    dialogBinding.editTanggalLahir.setText(formatted)
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        dialogBinding.btnCancelEdit.setOnClickListener {
            dialog.dismiss()
        }

        dialogBinding.btnSaveEdit.setOnClickListener {
            val nama = dialogBinding.editNama.text.toString().trim()
            if (nama.isBlank()) {
                dialogBinding.editNama.error = "Nama lengkap harus diisi"
                return@setOnClickListener
            }

            dialogBinding.btnSaveEdit.isEnabled = false
            dialogBinding.btnSaveEdit.text = "Menyimpan…"

            viewModel.updateProfile(
                nama = nama,
                tempatLahir = dialogBinding.editTempatLahir.text.toString().trim(),
                tanggalLahir = dialogBinding.editTanggalLahir.text.toString().trim(),
                alamat = dialogBinding.editAlamat.text.toString().trim(),
                noHp = dialogBinding.editNoHp.text.toString().trim(),
            ) { success, message ->
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                if (success) {
                    dialog.dismiss()
                } else {
                    dialogBinding.btnSaveEdit.isEnabled = true
                    dialogBinding.btnSaveEdit.text = "Simpan Profil"
                }
            }
        }

        dialog.show()
    }

    private fun showKelolaSandiDialog() {
        val dialogBinding = DialogKelolaSandiBinding.inflate(LayoutInflater.from(this))
        val dialog = MaterialAlertDialogBuilder(this)
            .setView(dialogBinding.root)
            .create()

        dialogBinding.btnCancelPassword.setOnClickListener {
            dialog.dismiss()
        }

        dialogBinding.btnSavePassword.setOnClickListener {
            val oldPass = dialogBinding.editOldPassword.text.toString()
            val newPass = dialogBinding.editNewPassword.text.toString()
            val confirmPass = dialogBinding.editConfirmPassword.text.toString()

            if (oldPass.isBlank()) {
                dialogBinding.editOldPassword.error = "Kata sandi saat ini harus diisi"
                return@setOnClickListener
            }
            if (newPass.length < 8) {
                dialogBinding.editNewPassword.error = "Kata sandi baru minimal 8 karakter"
                return@setOnClickListener
            }
            if (newPass != confirmPass) {
                dialogBinding.editConfirmPassword.error = "Konfirmasi kata sandi tidak cocok"
                return@setOnClickListener
            }

            dialogBinding.btnSavePassword.isEnabled = false
            dialogBinding.btnSavePassword.text = "Memproses…"

            viewModel.ubahPassword(oldPass, newPass, confirmPass) { success, message ->
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                if (success) {
                    dialog.dismiss()
                } else {
                    dialogBinding.btnSavePassword.isEnabled = true
                    dialogBinding.btnSavePassword.text = "Ubah Sandi"
                }
            }
        }

        dialog.show()
    }

    private fun openWhatsApp(phone: String, message: String) {
        try {
            val cleanPhone = phone.replace("+", "").replace("-", "").replace(" ", "").trim()
            val uri = Uri.parse("https://wa.me/$cleanPhone?text=${Uri.encode(message)}")
            val intent = Intent(Intent.ACTION_VIEW, uri)
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, "Tidak dapat membuka WhatsApp", Toast.LENGTH_SHORT).show()
        }
    }
}
