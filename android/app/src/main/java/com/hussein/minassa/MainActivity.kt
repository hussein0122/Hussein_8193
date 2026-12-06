package com.hussein.minassa

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

private const val DEFAULT_API = "https://YOUR-DEPLOYED-API-URL"
private val Brand = Color(0xFF1D4ED8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("minassa", MODE_PRIVATE)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Brand)) {
                MinassaScreen(
                    prefs.getString("token", null),
                    { prefs.edit().putString("token", it).apply() },
                    { prefs.edit().remove("token").apply() }
                )
            }
        }
    }
}

private class Api(private val base: String, private val token: String?) {
    private val client = OkHttpClient()
    suspend fun get(path: String): String = withContext(Dispatchers.IO) {
        val req = Request.Builder().url(base.trimEnd('/') + path).apply {
            if (token != null) header("Authorization", "Bearer $token")
        }.build()
        client.newCall(req).execute().use {
            val text = it.body?.string().orEmpty()
            if (!it.isSuccessful) throw IllegalStateException("تعذر الاتصال بالخادم: " + it.code)
            text
        }
    }
    suspend fun post(path: String, json: JSONObject): String = withContext(Dispatchers.IO) {
        val body = json.toString().toRequestBody("application/json".toMediaType())
        val req = Request.Builder().url(base.trimEnd('/') + path).post(body).build()
        client.newCall(req).execute().use {
            val text = it.body?.string().orEmpty()
            if (!it.isSuccessful) throw IllegalStateException(runCatching { JSONObject(text).optString("message") }.getOrNull().orEmpty().ifBlank { "فشل تسجيل الدخول" })
            text
        }
    }
}

@Composable
private fun MinassaScreen(initial: String?, save: (String) -> Unit, logout: () -> Unit) {
    var token by remember { mutableStateOf(initial) }
    var apiUrl by remember { mutableStateOf(DEFAULT_API) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("مِنصّة") }
    var data by remember { mutableStateOf(listOf<String>()) }
    var tab by remember { mutableStateOf("quizzes") }
    val scope = rememberCoroutineScope()

    LaunchedEffect(token, tab) {
        val t = token ?: return@LaunchedEffect
        loading = true
        try {
            val api = Api(apiUrl, t)
            val profile = JSONObject(api.get("/api/me"))
            title = "أهلاً، " + profile.optString("fullName", "بك")
            val path = when (tab) { "results" -> "/api/results"; "subjects" -> "/api/subjects"; else -> "/api/quizzes" }
            val arr = JSONArray(api.get(path))
            data = (0 until arr.length()).map { i ->
                val item = arr.getJSONObject(i)
                item.optString("title", item.optString("name", "عنصر مِنصّة"))
            }
            error = ""
        } catch (e: Exception) { error = e.message ?: "حدث خطأ" }
        finally { loading = false }
    }

    if (token == null) {
        Column(Modifier.fillMaxSize().background(Color(0xFFF4F7FC)).padding(24.dp), verticalArrangement = Arrangement.Center) {
            Text("مِنصّة", color = Brand, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            Text("منصة التعليم والاختبارات", modifier = Modifier.padding(bottom = 24.dp))
            OutlinedTextField(apiUrl, { apiUrl = it }, label = { Text("رابط الخادم") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(email, { email = it }, label = { Text("البريد الإلكتروني") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(password, { password = it }, label = { Text("كلمة المرور") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
            if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            Button(
                onClick = {
                    scope.launch {
                        loading = true
                        try {
                            val result = JSONObject(Api(apiUrl, null).post("/api/auth/login", JSONObject().put("email", email.trim()).put("password", password)))
                            val value = result.getString("token")
                            save(value)
                            token = value
                        } catch (e: Exception) { error = e.message ?: "فشل الدخول" }
                        finally { loading = false }
                    }
                },
                enabled = !loading && email.isNotBlank() && password.isNotBlank(),
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
            ) { Text(if (loading) "جارٍ الدخول..." else "تسجيل الدخول") }
        }
    } else {
        Column(Modifier.fillMaxSize().background(Color(0xFFF4F7FC)).padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                TextButton(onClick = { token = null; logout() }) { Text("خروج") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("quizzes" to "الامتحانات", "results" to "النتائج", "subjects" to "المواد").forEach { (key, label) ->
                    FilterChip(selected = tab == key, onClick = { tab = key }, label = { Text(label) })
                }
            }
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            LazyColumn { items(data) { Text(it, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) } }
        }
    }
}
