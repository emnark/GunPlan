package com.gunplan.app.sync

import android.content.Context
import com.gunplan.app.data.AppData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class SyncConfig(
    val token: String = "",
    val gistId: String = "",
    val autoSync: Boolean = true,
    val lastSyncMillis: Long = 0L,
    val lastSyncMessage: String = ""
) {
    val isConfigured: Boolean get() = token.isNotBlank()
}

enum class SyncDirection {
    SMART,
    FORCE_PULL,
    FORCE_PUSH
}

data class SyncResult(
    val success: Boolean,
    val message: String,
    val updatedData: AppData? = null,
    val resolvedGistId: String = ""
)

class GitHubGistSync(private val context: Context) {

    companion object {
        private const val PREFS_NAME = "gunplan_cloud_sync"
        private const val KEY_TOKEN = "gh_token"
        private const val KEY_GIST_ID = "gh_gist_id"
        private const val KEY_AUTO_SYNC = "auto_sync"
        private const val KEY_LAST_SYNC = "last_sync_ms"
        private const val KEY_LAST_MSG = "last_sync_msg"

        const val GIST_FILENAME = "gunplan_data.json"
        const val GIST_DESCRIPTION = "GünPlan Sync Data (Otomatik Eşitleme - Silmeyin)"
    }

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val prefs get() = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadConfig(): SyncConfig = SyncConfig(
        token = prefs.getString(KEY_TOKEN, "") ?: "",
        gistId = prefs.getString(KEY_GIST_ID, "") ?: "",
        autoSync = prefs.getBoolean(KEY_AUTO_SYNC, true),
        lastSyncMillis = prefs.getLong(KEY_LAST_SYNC, 0L),
        lastSyncMessage = prefs.getString(KEY_LAST_MSG, "") ?: ""
    )

    fun saveConfig(token: String, gistId: String, autoSync: Boolean) {
        prefs.edit()
            .putString(KEY_TOKEN, token.trim())
            .putString(KEY_GIST_ID, gistId.trim())
            .putBoolean(KEY_AUTO_SYNC, autoSync)
            .apply()
    }

    fun clearConfig() {
        prefs.edit().clear().apply()
    }

    private fun recordSyncStatus(gistId: String, message: String) {
        prefs.edit()
            .putString(KEY_GIST_ID, gistId)
            .putLong(KEY_LAST_SYNC, System.currentTimeMillis())
            .putString(KEY_LAST_MSG, message)
            .apply()
    }

    suspend fun sync(
        localData: AppData,
        direction: SyncDirection = SyncDirection.SMART
    ): SyncResult = withContext(Dispatchers.IO) {
        val cfg = loadConfig()
        val token = cfg.token.trim()
        if (token.isBlank()) {
            return@withContext SyncResult(false, "Önce GitHub Token girmen gerekiyor.")
        }

        try {
            var gistId = cfg.gistId.trim()
            var remoteJsonContent: String? = null

            // 1. Try existing Gist ID if saved
            if (gistId.isNotBlank()) {
                val fetched = fetchGistContent(token, gistId)
                if (fetched != null) {
                    remoteJsonContent = fetched
                } else {
                    // Saved Gist ID may have been deleted; try rediscovery
                    gistId = ""
                }
            }

            // 2. Discover existing secret Gist automatically
            if (gistId.isBlank()) {
                val foundId = findExistingGunPlanGist(token)
                if (foundId != null) {
                    gistId = foundId
                    remoteJsonContent = fetchGistContent(token, gistId)
                }
            }

            // 3. Create new secret Gist if none exists
            if (gistId.isBlank()) {
                val payloadToPush = if (localData.lastUpdatedMillis == 0L) {
                    localData.copy(lastUpdatedMillis = System.currentTimeMillis())
                } else {
                    localData
                }
                val newId = createSecretGist(token, json.encodeToString(payloadToPush))
                val msg = "Gizli bulut yedeği oluşturuldu ve gönderildi"
                recordSyncStatus(newId, msg)
                return@withContext SyncResult(
                    success = true,
                    message = msg,
                    updatedData = payloadToPush,
                    resolvedGistId = newId
                )
            }

            val remoteData = remoteJsonContent?.let { raw ->
                runCatching { json.decodeFromString<AppData>(raw) }.getOrNull()
            }

            val localHasItems = localData.hourlyTasks.isNotEmpty() ||
                localData.importantEvents.isNotEmpty() ||
                localData.studyBlocks.isNotEmpty()
            val remoteHasItems = remoteData != null && (
                remoteData.hourlyTasks.isNotEmpty() ||
                    remoteData.importantEvents.isNotEmpty() ||
                    remoteData.studyBlocks.isNotEmpty()
                )

            when (direction) {
                SyncDirection.FORCE_PULL -> {
                    if (remoteData == null) {
                        return@withContext SyncResult(false, "Bulutta geçerli veri bulunamadı.", resolvedGistId = gistId)
                    }
                    val msg = "Buluttaki veriler telefona indirildi"
                    recordSyncStatus(gistId, msg)
                    SyncResult(true, msg, updatedData = remoteData, resolvedGistId = gistId)
                }

                SyncDirection.FORCE_PUSH -> {
                    val stamped = localData.copy(lastUpdatedMillis = System.currentTimeMillis())
                    updateSecretGist(token, gistId, json.encodeToString(stamped))
                    val msg = "Telefondaki veriler buluta gönderildi"
                    recordSyncStatus(gistId, msg)
                    SyncResult(true, msg, updatedData = stamped, resolvedGistId = gistId)
                }

                SyncDirection.SMART -> {
                    when {
                        remoteData == null -> {
                            val stamped = localData.copy(lastUpdatedMillis = System.currentTimeMillis())
                            updateSecretGist(token, gistId, json.encodeToString(stamped))
                            val msg = "Veriler buluta gönderildi"
                            recordSyncStatus(gistId, msg)
                            SyncResult(true, msg, updatedData = stamped, resolvedGistId = gistId)
                        }
                        !localHasItems && remoteHasItems -> {
                            val msg = "Buluttaki veriler indirildi"
                            recordSyncStatus(gistId, msg)
                            SyncResult(true, msg, updatedData = remoteData, resolvedGistId = gistId)
                        }
                        remoteData.lastUpdatedMillis > localData.lastUpdatedMillis -> {
                            val msg = "Güncel veriler buluttan indirildi"
                            recordSyncStatus(gistId, msg)
                            SyncResult(true, msg, updatedData = remoteData, resolvedGistId = gistId)
                        }
                        localData.lastUpdatedMillis > remoteData.lastUpdatedMillis -> {
                            updateSecretGist(token, gistId, json.encodeToString(localData))
                            val msg = "Değişiklikler buluta gönderildi"
                            recordSyncStatus(gistId, msg)
                            SyncResult(true, msg, updatedData = null, resolvedGistId = gistId)
                        }
                        else -> {
                            val msg = "Her şey güncel"
                            recordSyncStatus(gistId, msg)
                            SyncResult(true, msg, updatedData = null, resolvedGistId = gistId)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            SyncResult(false, "Eşitleme hatası: ${e.message ?: "Bağlantı başarısız"}")
        }
    }

    private fun findExistingGunPlanGist(token: String): String? {
        val (code, body) = request("GET", "https://api.github.com/gists?per_page=100", token, null)
        if (code == 401 || code == 403) {
            throw IllegalStateException("Token geçersiz veya 'gist' yetkisi eksik (HTTP $code)")
        }
        if (code !in 200..299) {
            throw IllegalStateException("GitHub API hatası (HTTP $code)")
        }
        val arr = json.parseToJsonElement(body).jsonArray
        for (el in arr) {
            val obj = el.jsonObject
            val files = obj["files"]?.jsonObject
            val hasFile = files?.containsKey(GIST_FILENAME) == true
            val desc = obj["description"]?.jsonPrimitive?.contentOrNull ?: ""
            if (hasFile || desc.startsWith("GünPlan Sync Data")) {
                return obj["id"]?.jsonPrimitive?.contentOrNull
            }
        }
        return null
    }

    private fun fetchGistContent(token: String, gistId: String): String? {
        val (code, body) = request("GET", "https://api.github.com/gists/$gistId", token, null)
        if (code == 404) return null
        if (code == 401 || code == 403) {
            throw IllegalStateException("Token geçersiz veya 'gist' yetkisi eksik (HTTP $code)")
        }
        if (code !in 200..299) {
            throw IllegalStateException("Gist okunamadı (HTTP $code)")
        }
        val root = json.parseToJsonElement(body).jsonObject
        val files = root["files"]?.jsonObject ?: return null
        val fileObj = files[GIST_FILENAME]?.jsonObject ?: return null
        val truncated = fileObj["truncated"]?.jsonPrimitive?.contentOrNull == "true"
        val rawUrl = fileObj["raw_url"]?.jsonPrimitive?.contentOrNull
        if (truncated && !rawUrl.isNullOrBlank()) {
            val (rawCode, rawBody) = request("GET", rawUrl, token, null)
            if (rawCode in 200..299) return rawBody
        }
        return fileObj["content"]?.jsonPrimitive?.contentOrNull
    }

    @Serializable
    private data class GistFilePayload(val content: String)

    @Serializable
    private data class CreateGistPayload(
        val description: String,
        val public: Boolean,
        val files: Map<String, GistFilePayload>
    )

    @Serializable
    private data class UpdateGistPayload(
        val description: String,
        val files: Map<String, GistFilePayload>
    )

    private fun createSecretGist(token: String, content: String): String {
        val payload = CreateGistPayload(
            description = GIST_DESCRIPTION,
            public = false,
            files = mapOf(GIST_FILENAME to GistFilePayload(content))
        )
        val (code, body) = request("POST", "https://api.github.com/gists", token, json.encodeToString(payload))
        if (code !in 200..299) {
            throw IllegalStateException("Gizli Gist oluşturulamadı (HTTP $code)")
        }
        val obj: JsonObject = json.parseToJsonElement(body).jsonObject
        return obj["id"]?.jsonPrimitive?.contentOrNull
            ?: throw IllegalStateException("Gist ID alınamadı")
    }

    private fun updateSecretGist(token: String, gistId: String, content: String) {
        val payload = UpdateGistPayload(
            description = GIST_DESCRIPTION,
            files = mapOf(GIST_FILENAME to GistFilePayload(content))
        )
        val (code, _) = request("PATCH", "https://api.github.com/gists/$gistId", token, json.encodeToString(payload))
        if (code !in 200..299) {
            throw IllegalStateException("Bulut güncellenemedi (HTTP $code)")
        }
    }

    private fun request(method: String, urlStr: String, token: String, body: String?): Pair<Int, String> {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            setRequestProperty("User-Agent", "GunPlan-Android/1.1.0")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }

        return try {
            if (body != null) {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(body)
                }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            code to text
        } finally {
            conn.disconnect()
        }
    }
}
