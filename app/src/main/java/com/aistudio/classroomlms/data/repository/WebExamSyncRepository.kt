package com.aistudio.classroomlms.data.repository

import com.aistudio.classroomlms.data.dao.WebSubmissionDao
import com.aistudio.classroomlms.data.entity.StudentEntity
import com.aistudio.classroomlms.data.entity.WebSubmissionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WebExamSyncRepository @Inject constructor(
    private val webSubmissionDao: WebSubmissionDao
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(false)
        .addNetworkInterceptor { chain ->
            val request = chain.request()
            val response = chain.proceed(request)
            // Block 307/308 cross-host redirects so token-bearing POST bodies are never forwarded elsewhere
            if (response.code == 307 || response.code == 308) {
                val location = response.header("Location")
                val targetUrl = location?.let { request.url.resolve(it) }
                if (targetUrl != null && !targetUrl.host.equals(request.url.host, ignoreCase = true)) {
                    response.close()
                    throw IOException("Blocked cross-host redirect (${response.code}) for token-bearing request")
                }
            }
            response
        }
        .build()

    private val jsonMediaType = "text/plain; charset=utf-8".toMediaType()

    suspend fun syncRosterToWeb(
        scheduledUrl: String,
        token: String,
        studentClass: String,
        section: String,
        students: List<StudentEntity>
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            require(scheduledUrl.isNotBlank()) { "Scheduled Tests Web App URL is not configured." }
            require(token.isNotBlank()) { "Scheduled Tests API token is not configured." }
            val compositeRegex = Regex("^(\\d+)\\s*([A-Za-z]+)\\s*-\\s*(\\d+)$")
            val fallbackClass = Regex("\\d+").find(studentClass)?.value ?: studentClass.trim()
            val array = JSONArray()
            var resolvedClass = fallbackClass
            var resolvedSection = section.trim()

            students.forEachIndexed { index, student ->
                val rawNum = student.studentNumber.trim()
                val match = compositeRegex.matchEntire(rawNum)
                val sClass = match?.groupValues?.get(1) ?: fallbackClass
                val sSection = match?.groupValues?.get(2)?.uppercase() ?: section.trim()
                val sRoll = match?.groupValues?.get(3)?.trimStart('0')?.ifEmpty { "0" }
                    ?: rawNum.trimStart('0').ifEmpty { rawNum }

                if (index == 0 && match != null) {
                    resolvedClass = sClass
                    resolvedSection = sSection
                }

                val obj = JSONObject().apply {
                    put("class", sClass)
                    put("section", sSection)
                    put("roll_no", sRoll)
                    put("student_name", student.name.trim())
                    put("active", true)
                }
                array.put(obj)
            }

            val payload = JSONObject().apply {
                put("action", "sync_roster")
                put("token", token.trim())
                put("class", resolvedClass)
                put("section", resolvedSection)
                put("students", array)
            }

            val json = executePost(scheduledUrl, payload.toString())
            if (!json.optBoolean("ok", false)) {
                error(json.optString("error", "Failed to sync roster"))
            }
            json.optInt("count", students.size)
        }
    }

    suspend fun fetchPracticeSubmissions(practiceUrl: String, token: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            require(practiceUrl.isNotBlank()) { "Practice Web App URL is not configured." }
            require(token.isNotBlank()) { "Practice API token is not configured." }
            val payload = JSONObject().apply {
                put("action", "list")
                put("token", token.trim())
            }
            val json = executePost(practiceUrl, payload.toString())
            if (!json.optBoolean("ok", false)) {
                error(json.optString("error", "Failed to fetch practice submissions"))
            }

            val rowsArray = json.optJSONArray("rows") ?: JSONArray()
            val entities = ArrayList<WebSubmissionEntity>(rowsArray.length())
            for (i in 0 until rowsArray.length()) {
                val obj = rowsArray.getJSONObject(i)
                val setId = obj.optString("practice_set_id", "practice")
                val rowNum = obj.optInt("row_number", i + 2)
                val answersObj = obj.optJSONObject("answers") ?: JSONObject()
                entities.add(
                    WebSubmissionEntity(
                        id = "practice:$setId:row:$rowNum",
                        sourceType = "PRACTICE",
                        setOrTestId = setId,
                        rowNumber = rowNum,
                        studentName = obj.optString("student_name", ""),
                        studentClass = obj.optString("class", ""),
                        section = obj.optString("section", ""),
                        rollNo = obj.optString("roll_no", ""),
                        numericalScore = if (obj.isNull("numerical_score")) null else obj.optDouble("numerical_score"),
                        numericalTotal = if (obj.isNull("numerical_total")) null else obj.optDouble("numerical_total"),
                        answersJson = answersObj.toString(),
                        teacherGrade = obj.optString("teacher_grade", ""),
                        teacherRemarks = obj.optString("teacher_remarks", ""),
                        submittedAt = obj.optString("submitted_at", "")
                    )
                )
            }
            webSubmissionDao.replaceBySourceType("PRACTICE", entities)
            entities.size
        }
    }

    suspend fun fetchScheduledSubmissions(scheduledUrl: String, token: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            require(scheduledUrl.isNotBlank()) { "Scheduled Tests Web App URL is not configured." }
            require(token.isNotBlank()) { "Scheduled Tests API token is not configured." }
            val payload = JSONObject().apply {
                put("action", "list_submissions")
                put("token", token.trim())
            }
            val json = executePost(scheduledUrl, payload.toString())
            if (!json.optBoolean("ok", false)) {
                error(json.optString("error", "Failed to fetch scheduled test submissions"))
            }

            val rowsArray = json.optJSONArray("rows") ?: JSONArray()
            val entities = ArrayList<WebSubmissionEntity>(rowsArray.length())
            for (i in 0 until rowsArray.length()) {
                val obj = rowsArray.getJSONObject(i)
                val testId = obj.optString("scheduled_test_id", "test")
                val rowNum = obj.optInt("row_number", i + 2)
                val answersObj = obj.optJSONObject("answers") ?: JSONObject()
                entities.add(
                    WebSubmissionEntity(
                        id = "scheduled:$testId:row:$rowNum",
                        sourceType = "SCHEDULED",
                        setOrTestId = testId,
                        rowNumber = rowNum,
                        studentName = obj.optString("student_name", ""),
                        studentClass = obj.optString("class", ""),
                        section = obj.optString("section", ""),
                        rollNo = obj.optString("roll_no", ""),
                        numericalScore = if (obj.isNull("numerical_score")) null else obj.optDouble("numerical_score"),
                        numericalTotal = if (obj.isNull("numerical_total")) null else obj.optDouble("numerical_total"),
                        answersJson = answersObj.toString(),
                        teacherGrade = obj.optString("teacher_grade", ""),
                        teacherRemarks = obj.optString("teacher_remarks", ""),
                        submittedAt = obj.optString("submitted_at", "")
                    )
                )
            }
            webSubmissionDao.replaceBySourceType("SCHEDULED", entities)
            entities.size
        }
    }

    suspend fun saveGradeToSheet(
        scriptUrl: String,
        token: String,
        submission: WebSubmissionEntity,
        grade: String,
        remarks: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(scriptUrl.isNotBlank()) { "Web App URL is not configured." }
            require(token.isNotBlank()) { "API token is not configured for this endpoint." }
            val payload = JSONObject().apply {
                put("action", if (submission.sourceType == "PRACTICE") "grade_practice" else "grade_test")
                put("token", token.trim())
                put("practice_set_id", submission.setOrTestId)
                put("row_number", submission.rowNumber)
                put("teacher_grade", grade.trim())
                put("teacher_remarks", remarks.trim())
            }
            val json = executePost(scriptUrl, payload.toString())
            if (!json.optBoolean("ok", false)) {
                error(json.optString("error", "Failed to save grade to Google Sheet"))
            }
            webSubmissionDao.updateGrade(submission.id, grade.trim(), remarks.trim())
        }
    }

    suspend fun publishResults(
        scheduledUrl: String,
        token: String,
        testId: String,
        published: Boolean = true
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(scheduledUrl.isNotBlank()) { "Scheduled Tests Web App URL is not configured." }
            require(token.isNotBlank()) { "Scheduled Tests API token is not configured." }
            val payload = JSONObject().apply {
                put("action", "publish_results")
                put("token", token.trim())
                put("test_id", testId.trim())
                put("published", published)
            }
            val json = executePost(scheduledUrl, payload.toString())
            if (!json.optBoolean("ok", false)) {
                error(json.optString("error", "Failed to publish results"))
            }
        }
    }

    private fun executePost(url: String, jsonBody: String): JSONObject {
        val parsedUrl = url.trim().toHttpUrlOrNull()
            ?: throw IllegalArgumentException("Invalid Web App URL.")
        require(parsedUrl.scheme.equals("https", ignoreCase = true)) {
            "Web App URL must use HTTPS."
        }
        val request = Request.Builder()
            .url(parsedUrl)
            .post(jsonBody.toRequestBody(jsonMediaType))
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                error("HTTP ${response.code}: Request failed.")
            }
            return JSONObject(body)
        }
    }
}
