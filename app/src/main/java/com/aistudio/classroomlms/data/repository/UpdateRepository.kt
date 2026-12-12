package com.aistudio.classroomlms.data.repository

import com.aistudio.classroomlms.BuildConfig
import com.aistudio.classroomlms.data.network.GitHubReleaseService
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import javax.inject.Inject

data class UpdateInfo(
    val isUpdateAvailable: Boolean,
    val currentVersionName: String,
    val latestVersionName: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val publishedAt: String = "",
    val sha256: String? = null
)

@Singleton
class UpdateRepository @Inject constructor() {

    private val gitHubService: GitHubReleaseService by lazy {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY else HttpLoggingInterceptor.Level.NONE
        }

        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(loggingInterceptor)
            .build()

        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        Retrofit.Builder()
            .baseUrl("https://gist.githubusercontent.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GitHubReleaseService::class.java)
    }

    suspend fun checkLatestRelease(
        currentVersion: String = BuildConfig.VERSION_NAME,
        currentVersionCode: Int = BuildConfig.VERSION_CODE
    ): Result<UpdateInfo> = withContext(Dispatchers.IO) {
        try {
            val versionInfo = gitHubService.getVersionInfo()
            val latestVersionTag = versionInfo.latestVersionName.trim()
            val cleanLatestVersion = latestVersionTag.trimStart('v', 'V')
            val cleanCurrentVersion = currentVersion.trim().trimStart('v', 'V')

            val hasNewerCode = versionInfo.latestVersionCode > currentVersionCode
            val hasNewerVersion = hasNewerCode || isVersionHigher(cleanLatestVersion, cleanCurrentVersion)

            val updateInfo = UpdateInfo(
                isUpdateAvailable = hasNewerVersion,
                currentVersionName = currentVersion,
                latestVersionName = latestVersionTag,
                releaseTitle = "Classroom LMS v$latestVersionTag",
                releaseNotes = versionInfo.releaseNotes.ifBlank { "New features and enhancements available." },
                downloadUrl = versionInfo.downloadUrl,
                sha256 = versionInfo.sha256
            )

            Result.success(updateInfo)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadApk(
        downloadUrl: String,
        destinationFile: File,
        expectedSha256: String? = null,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        val tempFile = File(destinationFile.parentFile, "${destinationFile.name}.tmp")
        try {
            destinationFile.parentFile?.mkdirs()
            if (tempFile.exists()) tempFile.delete()

            val downloadClient = OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(120, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .build()

            val request = Request.Builder().url(downloadUrl).build()
            downloadClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Download failed with HTTP ${response.code}")
                    )
                }
                val body = response.body ?: return@withContext Result.failure(
                    IllegalStateException("Empty download response")
                )
                val totalBytes = body.contentLength()
                var bytesCopied = 0L

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(8192)
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                            bytesCopied += read
                            if (totalBytes > 0L) {
                                onProgress((bytesCopied.toFloat() / totalBytes).coerceIn(0f, 1f))
                            }
                        }
                        output.flush()
                    }
                }
            }

            if (expectedSha256.isNullOrBlank()) {
                tempFile.delete()
                return@withContext Result.failure(
                    SecurityException("Missing SHA-256 checksum for downloaded APK; refusing install")
                )
            }
            if (!verifyFileSha256(tempFile, expectedSha256)) {
                tempFile.delete()
                return@withContext Result.failure(
                    SecurityException("Downloaded APK failed SHA-256 verification")
                )
            }

            if (destinationFile.exists()) destinationFile.delete()
            if (!tempFile.renameTo(destinationFile)) {
                tempFile.copyTo(destinationFile, overwrite = true)
                tempFile.delete()
            }
            onProgress(1f)
            Result.success(destinationFile)
        } catch (e: Exception) {
            tempFile.delete()
            Result.failure(e)
        }
    }

    companion object {
        fun isVersionHigher(latest: String, current: String): Boolean {
            val latestParts = latest.split(".").mapNotNull { it.takeWhile { char -> char.isDigit() }.toIntOrNull() }
            val currentParts = current.split(".").mapNotNull { it.takeWhile { char -> char.isDigit() }.toIntOrNull() }

            val maxLength = maxOf(latestParts.size, currentParts.size)
            for (i in 0 until maxLength) {
                val latestNum = latestParts.getOrElse(i) { 0 }
                val currentNum = currentParts.getOrElse(i) { 0 }
                if (latestNum > currentNum) return true
                if (latestNum < currentNum) return false
            }
            return false
        }

        fun verifyFileSha256(file: File, expectedSha256: String): Boolean {
            if (!file.exists() || !file.isFile || expectedSha256.isBlank()) return false
            return try {
                val digest = MessageDigest.getInstance("SHA-256")
                FileInputStream(file).use { fis ->
                    val buffer = ByteArray(8192)
                    var bytesRead: Int
                    while (fis.read(buffer).also { bytesRead = it } != -1) {
                        digest.update(buffer, 0, bytesRead)
                    }
                }
                val calculated = digest.digest().joinToString("") { "%02x".format(it) }
                calculated.equals(expectedSha256.trim(), ignoreCase = true)
            } catch (e: Exception) {
                false
            }
        }
    }
}
