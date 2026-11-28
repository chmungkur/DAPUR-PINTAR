package com.dapurpintar.app.update

import android.content.Context
import com.dapurpintar.app.data.AppDatabase
import com.dapurpintar.app.data.SeedImporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

class RecipeUpdateManager(private val context: Context) {

    suspend fun update(): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val manifestUrl = UpdateConfig.MANIFEST_URL.trim()

            require(isHttps(manifestUrl) && !manifestUrl.contains("example.com")) {
                "Sumber pembaruan belum dikonfigurasi. Lihat README."
            }

            val manifestText = downloadText(manifestUrl)
            val manifest = JSONObject(manifestText)

            val dataUrl = manifest.getString("dataUrl").trim()
            val expectedHash = manifest.getString("sha256")
                .trim()
                .lowercase()

            require(isHttps(dataUrl)) {
                "Alamat data resep harus menggunakan HTTPS."
            }

            require(expectedHash.matches(Regex("^[a-f0-9]{64}$"))) {
                "Format SHA-256 pada manifest tidak valid."
            }

            val json = downloadText(dataUrl)
            val actualHash = sha256(json.toByteArray(Charsets.UTF_8))

            require(
                MessageDigest.isEqual(
                    actualHash.toByteArray(Charsets.UTF_8),
                    expectedHash.toByteArray(Charsets.UTF_8)
                )
            ) {
                "Pemeriksaan keamanan data gagal (SHA-256 tidak cocok)."
            }

            val recipes = SeedImporter.parseRecipes(json)
            require(recipes.isNotEmpty()) {
                "Paket resep kosong."
            }

            val dao = AppDatabase.get(context).recipeDao()
            dao.mergeRecipes(recipes)

            recipes.size
        }
    }

    private fun isHttps(address: String): Boolean {
        return runCatching {
            val url = URL(address)
            url.protocol.equals("https", ignoreCase = true) &&
                url.host.isNotBlank() &&
                url.userInfo == null
        }.getOrDefault(false)
    }

    private fun downloadText(address: String): String {
        require(isHttps(address)) {
            "Koneksi pembaruan wajib menggunakan HTTPS."
        }

        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 20000
            requestMethod = "GET"
            instanceFollowRedirects = false
            setRequestProperty("Accept", "application/json")
        }

        try {
            val responseCode = connection.responseCode
            require(responseCode in 200..299) {
                "Server mengembalikan HTTP $responseCode."
            }

            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var totalBytes = 0

            connection.inputStream.use { input ->
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break

                    totalBytes += read
                    require(totalBytes <= MAX_DOWNLOAD_BYTES) {
                        "Ukuran unduhan melebihi batas 10 MB."
                    }

                    output.write(buffer, 0, read)
                }
            }

            return String(output.toByteArray(), Charsets.UTF_8)
        } finally {
            connection.disconnect()
        }
    }

    private fun sha256(bytes: ByteArray): String {
        return MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val MAX_DOWNLOAD_BYTES = 10 * 1024 * 1024
    }
}
