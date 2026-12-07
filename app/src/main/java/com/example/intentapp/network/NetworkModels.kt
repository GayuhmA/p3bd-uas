package com.example.intentapp.network

import com.google.gson.annotations.SerializedName

// ── Request bodies ────────────────────────────────────────────────────────────

data class LoginRequest(
    val username: String,
    val password: String,
)

// ── Generic envelope ─────────────────────────────────────────────────────────

data class ApiResponse<T>(
    val success: Boolean,
    val data: T?,
    val message: String?,
)

// ── Response data ─────────────────────────────────────────────────────────────

data class LoginData(
    val token: String,
    @SerializedName("token_type") val tokenType: String? = null,
    val akun: AkunData,
)

data class AkunData(
    @SerializedName("id_akun") val idAkun: Long? = null,
    val username: String? = null,
    val role: RoleData? = null,
    val warga: WargaData? = null,
)

data class RoleData(
    @SerializedName("id_role") val idRole: Long? = null,
    @SerializedName("nama_role") val namaRole: String? = null,
)

data class ProfileData(
    @SerializedName("id_akun") val idAkun: Long? = null,
    val username: String? = null,
    val role: RoleData? = null,
    val warga: WargaData? = null,
)

data class WargaData(
    @SerializedName("id_warga") val idWarga: Long? = null,
    @SerializedName("nama") val nama: String? = null,
    @SerializedName("tempat_lahir") val tempatLahir: String? = null,
    @SerializedName("tanggal_lahir") val tanggalLahir: String? = null,
    @SerializedName("no_hp") val noHp: String? = null,
    val alamat: String? = null,
    val rt: RtData? = null,
    val rw: RwData? = null,
)

data class RtData(
    @SerializedName("id_rt") val idRt: Long? = null,
    @SerializedName("nomor_rt") val nomorRt: String? = null,
)

data class RwData(
    @SerializedName("id_rw") val idRw: Long? = null,
    @SerializedName("nomor_rw") val nomorRw: String? = null,
)

data class UpdateProfileRequest(
    val nama: String,
    @SerializedName("tempat_lahir") val tempatLahir: String? = null,
    @SerializedName("tanggal_lahir") val tanggalLahir: String? = null,
    val alamat: String? = null,
    @SerializedName("no_hp") val noHp: String? = null,
)

data class UbahPasswordRequest(
    @SerializedName("current_password") val currentPassword: String,
    @SerializedName("new_password") val newPassword: String,
    @SerializedName("new_password_confirmation") val newPasswordConfirmation: String,
)

// ── Beranda models ────────────────────────────────────────────────────────────

data class BerandaData(
    val banner: BannerData? = null,
    @SerializedName("tanggal_filter") val tanggalFilter: String? = null,
    @SerializedName("jadwal_agenda") val jadwalAgenda: List<JadwalAgendaItem>? = null,
    @SerializedName("pengumuman_terbaru") val pengumumanTerbaru: PengumumanItem? = null,
    @SerializedName("sedang_berlangsung") val sedangBerlangsung: List<PertandinganBerlangsungItem>? = null,
)

data class BannerData(
    @SerializedName("id_periode") val idPeriode: Long? = null,
    val judul: String? = null,
    val tahun: String? = null,
    val deskripsi: String? = null,
    val logo: String? = null,
)

data class JadwalAgendaItem(
    @SerializedName("id_jadwal") val idJadwal: Long? = null,
    @SerializedName("id_lomba") val idLomba: Long? = null,
    @SerializedName("nama_lomba") val namaLomba: String? = null,
    @SerializedName("nama_kategori") val namaKategori: String? = null,
    val tanggal: String? = null,
    @SerializedName("waktu_mulai") val waktuMulai: String? = null,
    @SerializedName("waktu_selesai") val waktuSelesai: String? = null,
    val lokasi: String? = null,
)

data class PengumumanItem(
    @SerializedName("id_pengumuman") val idPengumuman: Long? = null,
    val judul: String? = null,
    val isi: String? = null,
    @SerializedName("tanggal_publikasi") val tanggalPublikasi: String? = null,
)

data class PertandinganBerlangsungItem(
    @SerializedName("id_pertandingan") val idPertandingan: Long? = null,
    @SerializedName("id_lomba") val idLomba: Long? = null,
    @SerializedName("nama_lomba") val namaLomba: String? = null,
    @SerializedName("peserta_1") val peserta1: String? = null,
    @SerializedName("peserta_2") val peserta2: String? = null,
    val babak: String? = null,
    @SerializedName("waktu_mulai") val waktuMulai: String? = null,
    @SerializedName("waktu_selesai") val waktuSelesai: String? = null,
    val status: String? = null,
    val lokasi: String? = null,
)

// ── Notifikasi models ─────────────────────────────────────────────────────────

data class NotifikasiItem(
    @SerializedName("id_notifikasi") val idNotifikasi: Long? = null,
    @SerializedName("id_warga") val idWarga: Long? = null,
    val judul: String? = null,
    val pesan: String? = null,
    val tipe: String? = null,
    @SerializedName("status_baca") val statusBaca: Boolean? = null,
    @SerializedName("created_at") val createdAt: String? = null,
)

// ── Lomba models ─────────────────────────────────────────────────────────────

data class LombaItem(
    @SerializedName("id_lomba") val idLomba: Long,
    @SerializedName("nama_lomba") val namaLomba: String,
    @SerializedName("jenis_pendaftaran") val jenisPendaftaran: String? = null,
    val status: String? = null,
    val deskripsi: String? = null,
    val kategori: KategoriLombaData? = null,
    @SerializedName("kapasitas_peserta") val kapasitasPeserta: Int? = null,
    @SerializedName("batas_anggota_tim") val batasAnggotaTim: Int? = null,
    @SerializedName("sudah_mendaftar") val sudahMendaftar: Boolean = false,
    val jadwal: List<JadwalLombaDetailItem>? = null,
)

data class KategoriLombaData(
    @SerializedName("id_kategori") val idKategori: Long? = null,
    @SerializedName("nama_kategori") val namaKategori: String? = null,
)

data class JadwalLombaDetailItem(
    @SerializedName("id_jadwal") val idJadwal: Long? = null,
    val tanggal: String? = null,
    @SerializedName("waktu_mulai") val waktuMulai: String? = null,
    @SerializedName("waktu_selesai") val waktuSelesai: String? = null,
    val lokasi: String? = null,
    @SerializedName("status_jadwal") val statusJadwal: String? = null,
)

data class JadwalItem(
    @SerializedName("id_jadwal") val idJadwal: Long,
    @SerializedName("id_lomba") val idLomba: Long? = null,
    @SerializedName("nama_lomba") val namaLomba: String,
    val kategori: String? = null,
    val tanggal: String? = null,
    @SerializedName("waktu_mulai") val waktuMulai: String? = null,
    @SerializedName("waktu_selesai") val waktuSelesai: String? = null,
    val lokasi: String? = null,
)

data class DaftarLombaRequest(
    @SerializedName("id_lomba") val idLomba: Long,
)

data class RiwayatPendaftaranItem(
    @SerializedName("id_pendaftaran") val idPendaftaran: Long? = null,
    @SerializedName("id_lomba") val idLomba: Long? = null,
    @SerializedName("id_warga") val idWarga: Long? = null,
    @SerializedName("status_pendaftaran") val statusPendaftaran: String? = null,
    val status: String? = null,
    val lomba: LombaItem? = null,
    @SerializedName("nama_lomba") val namaLomba: String? = null,
    val catatan: String? = null,
    @SerializedName("alasan_penolakan") val alasanPenolakan: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
)

data class TransparansiIuranPagination(
    @SerializedName("current_page") val currentPage: Int = 1,
    @SerializedName("last_page") val lastPage: Int = 1,
    @SerializedName("per_page") val perPage: Int = 10,
    val total: Int = 0,
    val data: List<TransparansiIuranItem> = emptyList(),
)

data class TransparansiIuranItem(
    @SerializedName("id_iuran") val idIuran: Long? = null,
    @SerializedName("id_periode") val idPeriode: Long? = null,
    @SerializedName("nama_kepala_keluarga") val namaKepalaKeluarga: String? = null,
    val nominal: String? = null,
    val status: String? = null,
    @SerializedName("waktu_pembayaran") val waktuPembayaran: String? = null,
)

data class PengaturanPembayaranItem(
    @SerializedName("id_pengaturan") val idPengaturan: Long? = null,
    @SerializedName("nama_bank") val namaBank: String? = null,
    @SerializedName("nomor_rekening") val nomorRekening: String? = null,
    @SerializedName("atas_nama") val atasNama: String? = null,
    @SerializedName("qris_image") val qrisImage: String? = null,
)

data class WargaIuranItem(
    @SerializedName("id_iuran") val idIuran: Long? = null,
    @SerializedName("id_periode") val idPeriode: Long? = null,
    @SerializedName("nama_kepala_keluarga") val namaKepalaKeluarga: String? = null,
    @SerializedName("nominal_wajib") val nominalWajib: String? = null,
    val nominal: String? = null,
    val status: String? = null,
)

data class HistoriPeriodeItem(
    @SerializedName("id_periode") val idPeriode: Long? = null,
    val tahun: String? = null,
    val judul: String? = null,
    @SerializedName("nama_kegiatan") val namaKegiatan: String? = null,
    val deskripsi: String? = null,
    @SerializedName("tanggal_mulai") val tanggalMulai: String? = null,
    @SerializedName("tanggal_selesai") val tanggalSelesai: String? = null,
    val status: String? = null,
    val logo: String? = null,
    @SerializedName("jumlah_lomba") val jumlahLomba: Int? = null,
)

data class HistoriDetailItem(
    @SerializedName("id_periode") val idPeriode: Long? = null,
    val tahun: String? = null,
    val judul: String? = null,
    @SerializedName("nama_kegiatan") val namaKegiatan: String? = null,
    val deskripsi: String? = null,
    @SerializedName("tanggal_mulai") val tanggalMulai: String? = null,
    @SerializedName("tanggal_selesai") val tanggalSelesai: String? = null,
    val status: String? = null,
    val logo: String? = null,
    @SerializedName("jumlah_lomba") val jumlahLomba: Int? = null,
    val lomba: List<HistoriLombaItem>? = null,
)

data class HistoriLombaItem(
    @SerializedName("id_lomba") val idLomba: Long? = null,
    @SerializedName("nama_lomba") val namaLomba: String? = null,
    val kategori: String? = null,
    @SerializedName("jenis_pendaftaran") val jenisPendaftaran: String? = null,
    @SerializedName("jumlah_peserta") val jumlahPeserta: Int? = null,
    @SerializedName("jumlah_regu") val jumlahRegu: Int? = null,
    val lokasi: List<String>? = null,
    val pemenang: List<HistoriPemenangItem>? = null,
)

data class HistoriPemenangItem(
    @SerializedName("id_pemenang") val idPemenang: Long? = null,
    val juara: String? = null,
    @SerializedName("nama_pemenang") val namaPemenang: String? = null,
    val hadiah: String? = null,
)

data class AlbumDokumentasiItem(
    @SerializedName("id_album") val idAlbum: Long? = null,
    @SerializedName("nama_album") val namaAlbum: String? = null,
    @SerializedName("tanggal_album") val tanggalAlbum: String? = null,
    val kategori: String? = null,
    @SerializedName("id_periode") val idPeriode: Long? = null,
    @SerializedName("id_lomba") val idLomba: Long? = null,
    val cover: String? = null,
    @SerializedName("jumlah_media") val jumlahMedia: Int? = null,
)

