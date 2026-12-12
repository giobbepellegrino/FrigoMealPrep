package com.giobbe.frigomealprep

import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebView
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private val ioExecutor = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        webView = WebView(this)
        setContentView(webView)

        val settings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.databaseEnabled = true
        settings.allowFileAccess = true

        webView.addJavascriptInterface(Bridge(), "AndroidBridge")
        webView.loadUrl("file:///android_asset/index.html")
    }

    override fun onDestroy() {
        ioExecutor.shutdownNow()
        super.onDestroy()
    }

    /**
     * Ponte JavaScript: il metodo JS `AndroidBridge.fetchRecipeFromUrl(url)`
     * avvia il download in background; il risultato torna in JS via
     * `window.onRecipeResult(jsonString)` come `{"ok":bool,"title":...,"ingredients":[...]}`.
     */
    private inner class Bridge {
        @JavascriptInterface
        fun fetchRecipeFromUrl(urlString: String) {
            ioExecutor.execute {
                val result = fetchAndParseRecipe(urlString)
                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    val js = "window.onRecipeResult && window.onRecipeResult('${jsStringEscape(result.toString())}');"
                    webView.evaluateJavascript(js, null)
                }
            }
        }
    }

    private fun fetchAndParseRecipe(urlString: String): JSONObject {
        return try {
            val url = URL(urlString)
            if (url.protocol != "http" && url.protocol != "https") {
                return JSONObject().put("ok", false).put("error", "Solo URL http/https sono ammessi")
            }
            val connection = url.openConnection() as? HttpURLConnection
                ?: return JSONObject().put("ok", false).put("error", "Protocollo non supportato")
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) FrigoMealPrep/1.0")
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                val code = connection.responseCode
                connection.disconnect()
                return JSONObject().put("ok", false).put("error", "Il sito ha risposto con codice HTTP $code")
            }
            val html = InputStreamReader(connection.inputStream, Charsets.UTF_8).use { it.readText() }
            connection.disconnect()
            val parsed = RecipeParser.parse(html)
            if (parsed == null) {
                JSONObject().put("ok", false).put("error", "Nessuna ricetta trovata in quella pagina")
            } else {
                JSONObject()
                    .put("ok", true)
                    .put("title", parsed.title)
                    .put("ingredients", JSONArray(parsed.ingredients))
            }
        } catch (e: Exception) {
            JSONObject().put("ok", false).put("error", e.message ?: "Errore di rete")
        }
    }

    /** Escapa una stringa per l'embedding in un literal JS a virgoletta singola. */
    private fun jsStringEscape(s: String): String = s
        .replace("\\", "\\\\")
        .replace("'", "\\'")
        .replace("\n", "\\n")
        .replace("\r", "\\r")
        .replace(" ", "\\u2028")
        .replace(" ", "\\u2029")
}
