package com.dapurpintar.app.ui.profile

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.TextView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.widget.Toast
import com.dapurpintar.app.data.AppDatabase
import com.dapurpintar.app.R

class ProfileFragment : Fragment(R.layout.fragment_profile) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val privacy = view.findViewById<TextView>(R.id.btnPrivacy)
        val terms = view.findViewById<TextView>(R.id.btnTerms)
        val about = view.findViewById<TextView>(R.id.btnAbout)
        val history = view.findViewById<TextView>(R.id.btnCookingHistory)

        view.findViewById<TextView>(R.id.btnManageRecipes).setOnClickListener {
            startActivity(
                Intent(requireContext(), com.dapurpintar.app.RecipeManagementActivity::class.java)
            )
        }

        history.setOnClickListener {
            startActivity(
                Intent(requireContext(), com.dapurpintar.app.CookingHistoryActivity::class.java)
            )
        }

        val version = view.findViewById<TextView>(R.id.tvProfileVersion)

        val appVersion = try {
            requireContext().packageManager
                .getPackageInfo(requireContext().packageName, 0)
                .versionName ?: "1.0.0"
        } catch (error: PackageManager.NameNotFoundException) {
            "1.0.0"
        }

        version.text = "DAPUR PINTAR • Versi $appVersion"

        val appContext = requireContext().applicationContext

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val counts = withContext(Dispatchers.IO) {
                    val dao = AppDatabase.get(appContext).recipeDao()
                    dao.count() to dao.countFavorites()
                }
                view.findViewById<TextView>(R.id.tvRecipeCount).text = counts.first.toString()
                view.findViewById<TextView>(R.id.tvFavoriteCount).text = counts.second.toString()
                view.findViewById<TextView>(R.id.tvStorageInfo).text =
                    "Data resep dan Favorit tersimpan di perangkat Anda."
            } catch (error: Exception) {
                view.findViewById<TextView>(R.id.tvRecipeCount).text = "—"
                view.findViewById<TextView>(R.id.tvFavoriteCount).text = "—"
                view.findViewById<TextView>(R.id.tvStorageInfo).text =
                    "Informasi data belum dapat dimuat."
            }
        }

        view.findViewById<TextView>(R.id.btnClearSearch).setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Hapus Pencarian Tersimpan?")
                .setMessage("Kata pencarian dan pilihan filter yang tersimpan akan dihapus. Resep dan Favorit Anda tetap aman.")
                .setNegativeButton("Batal", null)
                .setPositiveButton("Hapus") { _, _ ->
                    appContext.getSharedPreferences(
                        "dapur_pintar_search_state",
                        android.content.Context.MODE_PRIVATE
                    ).edit().clear().apply()
                    Toast.makeText(requireContext(), "Pencarian tersimpan berhasil dihapus.", Toast.LENGTH_SHORT).show()
                }
                .show()
        }

        privacy.setOnClickListener {
            showInformation(
                "Kebijakan Privasi",
                """
                KEBIJAKAN PRIVASI
                DAPUR PINTAR

                Terakhir diperbarui: 16 November 2026

                1. PENDAHULUAN

                Kebijakan ini menjelaskan bagaimana aplikasi DAPUR PINTAR mengelola informasi ketika digunakan. Kami berupaya menjaga transparansi dan membatasi pengelolaan data sesuai fungsi aplikasi.

                2. DATA YANG DISIMPAN

                DAPUR PINTAR tidak menyediakan pembuatan akun atau proses login.

                Data resep, status Favorit, serta preferensi pencarian yang digunakan aplikasi disimpan secara lokal pada perangkat melalui penyimpanan aplikasi dan database Room.

                Pada versi saat ini, aplikasi tidak mengirimkan daftar Favorit atau preferensi pencarian tersebut ke server pengembang.

                3. KONEKSI INTERNET DAN PEMBARUAN RESEP

                Aplikasi memiliki mekanisme pembaruan data resep melalui koneksi HTTPS. Mekanisme ini hanya dapat digunakan apabila alamat sumber pembaruan telah dikonfigurasi dan fitur pembaruan dijalankan.

                Versi saat ini belum memiliki alamat server pembaruan aktif. Apabila fitur tersebut diaktifkan, perangkat akan mengakses sumber pembaruan untuk mengambil data resep.

                4. IKLAN DAN LAYANAN PIHAK KETIGA

                Pada versi aplikasi saat ini, Google AdMob dan SDK analitik pihak ketiga belum diintegrasikan.

                Karena itu, aplikasi saat ini tidak menggunakan SDK AdMob untuk menayangkan iklan.

                Apabila layanan iklan atau layanan pihak ketiga ditambahkan pada versi berikutnya, informasi mengenai penyedia layanan, jenis data yang diproses, tujuan pemrosesan, serta pilihan privasi pengguna akan disesuaikan dengan implementasi yang benar-benar digunakan.

                5. KEAMANAN DATA

                Data lokal aplikasi disimpan pada ruang penyimpanan aplikasi di perangkat. Pengguna bertanggung jawab menjaga keamanan perangkat, termasuk akses oleh orang lain dan pencadangan data pribadi perangkat.

                Penghapusan data aplikasi atau penghapusan aplikasi dapat mengakibatkan data lokal, termasuk Favorit, ikut terhapus.

                6. HAK PENGGUNA

                Pengguna dapat menghapus data aplikasi melalui pengaturan perangkat Android atau menghapus aplikasi. Tindakan tersebut dapat menghapus data lokal yang tersimpan.

                7. PERUBAHAN KEBIJAKAN

                Kebijakan ini dapat diperbarui apabila terdapat perubahan fitur, teknologi, layanan, atau ketentuan yang berlaku. Versi terbaru akan disediakan melalui halaman informasi aplikasi.

                8. KONTAK

                Untuk pertanyaan mengenai privasi, pengguna dapat menghubungi pengembang melalui informasi kontak yang dicantumkan pada halaman resmi DAPUR PINTAR di Google Play.

                Dengan menggunakan aplikasi, pengguna dapat membaca dan memahami ketentuan dalam kebijakan ini.
                """.trimIndent()
            )
        }

        terms.setOnClickListener {
            showInformation(
                "Syarat & Ketentuan",
                """
                SYARAT & KETENTUAN
                DAPUR PINTAR

                Terakhir diperbarui: 16 November 2026

                1. KETENTUAN UMUM

                DAPUR PINTAR merupakan aplikasi informasi dan inspirasi memasak yang menyediakan resep, daftar bahan, serta panduan langkah memasak.

                Dengan menggunakan aplikasi, pengguna dianggap telah membaca dan memahami syarat dan ketentuan ini.

                2. PENGGUNAAN APLIKASI

                Pengguna diperbolehkan menggunakan aplikasi untuk keperluan pribadi, pembelajaran, dan inspirasi memasak.

                Pengguna tidak diperkenankan menyalahgunakan aplikasi, mengganggu operasionalnya, atau menggunakan konten aplikasi untuk tindakan yang melanggar hukum.

                3. INFORMASI RESEP

                Resep disediakan sebagai panduan. Hasil memasak dapat berbeda berdasarkan kualitas bahan, takaran, peralatan, kondisi, dan teknik memasak.

                Pengguna dianjurkan menyesuaikan resep dengan kebutuhan dan kondisi masing-masing.

                4. KEAMANAN DAN KESEHATAN PANGAN

                Pengguna bertanggung jawab memeriksa kesegaran dan kelayakan bahan makanan, menjaga kebersihan, memperhatikan alergi makanan, serta memastikan bahan dimasak dan disimpan dengan aman.

                DAPUR PINTAR bukan pengganti saran ahli gizi, tenaga kesehatan, atau otoritas keamanan pangan.

                5. FAVORIT DAN DATA PERANGKAT

                Fitur Favorit dan preferensi tertentu disimpan secara lokal pada perangkat. Pengguna memahami bahwa data tersebut dapat hilang apabila data aplikasi dihapus, aplikasi dihapus, atau perangkat mengalami kerusakan.

                6. PEMBARUAN APLIKASI DAN KONTEN

                Fitur, resep, dan isi aplikasi dapat diperbaiki, ditambahkan, atau diubah untuk meningkatkan kualitas layanan.

                Ketersediaan pembaruan resep bergantung pada konfigurasi sumber pembaruan dan koneksi internet.

                7. BATAS TANGGUNG JAWAB

                Aplikasi disediakan sebagai sarana informasi dan inspirasi. Pengguna bertanggung jawab atas keputusan, pemilihan bahan, penyesuaian resep, dan proses memasak yang dilakukan.

                Kami berupaya menjaga informasi tetap bermanfaat, tetapi tidak menjamin setiap resep selalu sesuai dengan seluruh kondisi, kebutuhan, atau peralatan pengguna.

                8. HAK KEKAYAAN INTELEKTUAL

                Nama, identitas visual, desain, dan materi aplikasi merupakan bagian dari identitas DAPUR PINTAR atau pemilik hak terkait. Penggunaan atau penggandaan materi di luar penggunaan yang diizinkan harus memperoleh izin dari pemilik hak.

                9. PERUBAHAN KETENTUAN

                Syarat dan ketentuan dapat diperbarui mengikuti perkembangan aplikasi dan ketentuan yang berlaku. Versi terbaru akan disediakan melalui aplikasi atau halaman resminya.

                10. KONTAK

                Pertanyaan mengenai penggunaan aplikasi dapat disampaikan melalui informasi kontak pengembang pada halaman resmi DAPUR PINTAR di Google Play.

                Terima kasih telah menggunakan DAPUR PINTAR.
                """.trimIndent()
            )
        }

        about.setOnClickListener {
            showInformation(
                "Tentang DAPUR PINTAR",
                """
                DAPUR PINTAR
                Teman Memasak Setiap Hari.

                Aplikasi resep masakan untuk membantu masyarakat Indonesia menemukan inspirasi memasak, mengenal bahan makanan, dan mengikuti panduan memasak.

                FITUR APLIKASI
                • Jelajahi resep masakan
                • Cari resep berdasarkan nama atau bahan
                • Temukan resep berdasarkan kategori
                • Simpan resep Favorit
                • Baca bahan dan langkah memasak

                FITUR APLIKASI
                • Jelajahi berbagai resep masakan Indonesia
                • Cari resep berdasarkan nama atau bahan
                • Temukan resep berdasarkan kategori
                • Simpan dan kelola resep Favorit
                • Lihat detail bahan dan langkah memasak
                • Gunakan Mode Memasak dan timer
                • Sesuaikan takaran bahan berdasarkan porsi
                • Lihat riwayat aktivitas memasak
                • Susun perencanaan menu mingguan
                • Buat dan kelola daftar belanja
                • Tambahkan dan kelola resep pribadi
                • Dapatkan pembaruan koleksi resep online

                Versi: $appVersion

                Terima kasih telah memilih DAPUR PINTAR sebagai teman memasak Anda.
                """.trimIndent()
            )
        }
    }

    private fun showInformation(title: String, message: String) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("Mengerti", null)
            .show()
    }
}
