package module1.casestudy2.informationdisplay

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.text.Editable
import android.text.TextWatcher
import android.text.method.LinkMovementMethod
import android.text.util.Linkify
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.cardview.widget.CardView
import java.util.Calendar
import java.util.Locale

/**
 * Case Study 2: Simple Information Display App — "WorldLens"
 * Static information about India, the world, historical figures and oceans,
 * presented with TextViews, ImageViews, CardViews, scrolling and Linkify links,
 * extended with search, favourites, history, an AI guide, 12 languages,
 * a translator tab, voice input (mic) and read-aloud (text-to-speech).
 */
class MainActivity : Activity(), TextToSpeech.OnInitListener {

 private lateinit var container: LinearLayout
 private lateinit var scroll: ScrollView
 private lateinit var bottomBar: LinearLayout
 private var tts: TextToSpeech? = null
 private var ttsReady = false

 private val prefs by lazy { getSharedPreferences("worldlens", Context.MODE_PRIVATE) }
 private var userName: String
 get() = prefs.getString("name", "") ?: ""
 set(v) = prefs.edit().putString("name", v).apply()
 private var langCode: String
 get() = prefs.getString("lang", "en") ?: "en"
 set(v) = prefs.edit().putString("lang", v).apply()

 private var screen = "home"
 private var mapMode = "world"
 private var category = "All"
 private var query = ""
 private var continueChecked = false
 private var micTarget = "search" // search | ai
 private val realImageCache = mutableMapOf<String, Bitmap>()
 private var aiInputRef: EditText? = null
 private var searchInputRef: EditText? = null
 private val chat = mutableListOf<Pair<Boolean, String>>() // true = user

 // ---------- lifecycle ----------
 override fun onCreate(savedInstanceState: Bundle?) {
 super.onCreate(savedInstanceState)
 setContentView(R.layout.activity_main)
 container = findViewById(R.id.container)
 scroll = findViewById(R.id.scroll)
 bottomBar = findViewById(R.id.bottomBar)
 tts = TextToSpeech(this, this)
 showHome(checkContinue = true)
 }

 override fun onInit(status: Int) { ttsReady = status == TextToSpeech.SUCCESS }
 override fun onDestroy() { tts?.stop(); tts?.shutdown(); super.onDestroy() }

 // ---------- small helpers ----------
 private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
 private fun t(key: String): String = Languages.t(langCode, key)
 private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

 // Professional design system: solid surfaces, hairline borders,
 // one primary colour. No decorative gradients or AI-style artwork.
 private fun gradient(c1: String, c2: String, radius: Int = 28): GradientDrawable =
 GradientDrawable().apply {
 setColor(Color.parseColor("#16233A"))
 cornerRadius = dp(minOf(radius, 16)).toFloat()
 setStroke(dp(1), Color.parseColor("#22314D"))
 }

 private fun glass(radius: Int = 24): GradientDrawable = GradientDrawable().apply {
 setColor(Color.parseColor("#111C2E"))
 cornerRadius = dp(minOf(radius, 16)).toFloat()
 setStroke(dp(1), Color.parseColor("#22314D"))
 }

 private fun primary(radius: Int = 14): GradientDrawable = GradientDrawable().apply {
 setColor(Color.parseColor("#2563EB"))
 cornerRadius = dp(radius).toFloat()
 }

 private fun label(text: String, size: Float, color: String, bold: Boolean = false): TextView =
 TextView(this).apply {
 this.text = text; textSize = size; setTextColor(Color.parseColor(color))
 if (bold) setTypeface(typeface, Typeface.BOLD)
 setLineSpacing(0f, 1.25f)
 }

 private fun pillButton(text: String, c1: String, c2: String,
        primary: Boolean = false, onClick: () -> Unit): Button =
 Button(this).apply {
 this.text = text; isAllCaps = false; textSize = 15f
 setTypeface(typeface, Typeface.BOLD)
 if (primary) { setTextColor(Color.WHITE); background = primary(14) }
 else { setTextColor(Color.parseColor("#E2E8F0")); background = glass(14) }
 setPadding(dp(18), dp(10), dp(18), dp(10))
 layoutParams = LinearLayout.LayoutParams(
 LinearLayout.LayoutParams.WRAP_CONTENT, dp(52)).apply { setMargins(0, dp(6), dp(10), dp(6)) }
 setOnClickListener { onClick() }
 }

 private fun chip(text: String, selected: Boolean, onClick: () -> Unit): Button =
 Button(this).apply {
 this.text = text; isAllCaps = false; textSize = 14f
 setTypeface(typeface, Typeface.BOLD)
 if (selected) { setTextColor(Color.WHITE); background = primary(14) }
 else { setTextColor(Color.parseColor("#CBD5E1")); background = glass(14) }
 setPadding(dp(16), dp(8), dp(16), dp(8))
 layoutParams = LinearLayout.LayoutParams(
 LinearLayout.LayoutParams.WRAP_CONTENT, dp(46)).apply { setMargins(0, dp(4), dp(8), dp(4)) }
 setOnClickListener { onClick() }
 }

 private fun card(): CardView = CardView(this).apply {
 radius = dp(18).toFloat(); cardElevation = dp(2).toFloat()
 setCardBackgroundColor(Color.parseColor("#111C2E")); useCompatPadding = true
 layoutParams = LinearLayout.LayoutParams(
 LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
 .apply { setMargins(0, dp(8), 0, dp(8)) }
 }


 private fun greetingWord(): String {
 val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
 return when { h < 12 -> t("morning"); h < 17 -> t("afternoon"); else -> t("evening") }
 }

 private fun setScreen(name: String) {
 screen = name
 container.setPadding(dp(18), dp(18), dp(18), dp(24))
 container.removeAllViews()
 buildBottomBar()
 scroll.post { scroll.scrollTo(0, 0) }
 }

 private fun buildBottomBar() {
 bottomBar.removeAllViews()
 bottomBar.visibility = View.GONE
 }

 // ---------- favourites & history ----------
 private fun favourites(): MutableSet<String> =
 (prefs.getStringSet("favs", emptySet()) ?: emptySet()).toMutableSet()
 private fun toggleFav(id: String) {
 val f = favourites()
 if (f.contains(id)) f.remove(id) else f.add(id)
 prefs.edit().putStringSet("favs", f).apply()
 }
 private fun addHistory(id: String) {
 val old = (prefs.getString("history", "") ?: "").split(",").filter { it.isNotBlank() }
 val now = System.currentTimeMillis()
 val updated = (listOf("$id|$now") + old.filter { !it.startsWith("$id|") }).take(30)
 prefs.edit().putString("history", updated.joinToString(",")).apply()
 prefs.edit().putString("lastPlace", id).apply()
 }
 private fun historyEntries(): List<Pair<Place, Long>> =
 (prefs.getString("history", "") ?: "").split(",").filter { it.contains("|") }
 .mapNotNull { e ->
 val p = Data.byId(e.substringBefore("|")) ?: return@mapNotNull null
 p to (e.substringAfter("|").toLongOrNull() ?: 0L)
 }

 // ---------- welcome ----------
 private fun showWelcome() {
 setScreen("welcome")
 val hero = ImageView(this).apply {
 setImageResource(R.drawable.real_taj)
 scaleType = ImageView.ScaleType.CENTER_CROP
 layoutParams = LinearLayout.LayoutParams(
 LinearLayout.LayoutParams.MATCH_PARENT, dp(240))
 background = gradient("#0F766E", "#D97706", 32)
 clipToOutline = true
 }
 container.addView(hero)
 container.addView(label(t("welcome") + " ", 30f, "#F8FAFC", true).apply {
 setPadding(0, dp(20), 0, dp(6))
 })
 container.addView(label(
 "${greetingWord()}! India, the world, great personalities and the oceans — " +
 "all in one beautiful app. Tell me your name and choose your language.",
 16f, "#CBD5E1"))
 val nameInput = EditText(this).apply {
 hint = "Your name"; textSize = 18f; background = glass(20)
 setPadding(dp(20), dp(16), dp(20), dp(16))
 layoutParams = LinearLayout.LayoutParams(
 LinearLayout.LayoutParams.MATCH_PARENT, dp(64)).apply { setMargins(0, dp(18), 0, dp(8)) }
 }
 container.addView(nameInput)
 container.addView(label("Choose your language / మీ భాష ఎంచుకోండి", 15f, "#F8FAFC", true)
 .apply { setPadding(0, dp(10), 0, dp(4)) })
 val langRow = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
 var row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
 Languages.all.forEachIndexed { i, lang ->
 if (i % 3 == 0 && i > 0) { langRow.addView(row); row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL } }
 row.addView(chip(lang.nativeName, lang.code == langCode) {
 langCode = lang.code; showWelcome()
 nameInput.setText(nameInput.text.toString())
 })
 }
 langRow.addView(row)
 container.addView(langRow)
 container.addView(pillButton("Start Exploring", "#0F766E", "#D97706", primary = true) {
 val n = nameInput.text.toString().trim()
 userName = if (n.isBlank()) "Friend" else n
 toast("${greetingWord()}, $userName!")
 showHome()
 }.apply {
 layoutParams = LinearLayout.LayoutParams(
 LinearLayout.LayoutParams.MATCH_PARENT, dp(60)).apply { setMargins(0, dp(16), 0, dp(8)) }
 })
 }

 // ---------- home: full map first page ----------
 private val coords: Map<String, Pair<Double, Double>> = mapOf(
 "taj" to (27.17 to 78.04), "hampi" to (15.33 to 76.46), "jaipur" to (26.91 to 75.79),
 "varanasi" to (25.32 to 82.99), "kerala" to (9.50 to 76.30), "ladakh" to (34.15 to 77.58),
 "charminar" to (17.36 to 78.47), "ongole" to (15.50 to 80.05), "tirupati" to (13.63 to 79.42),
 "goa" to (15.30 to 74.12), "mysore" to (12.30 to 76.65), "ajanta" to (20.55 to 75.70),
 "eiffel" to (48.85 to 2.35), "greatwall" to (40.43 to 116.57), "pyramids" to (29.98 to 31.13),
 "machu" to (-13.16 to -72.54), "colosseum" to (41.89 to 12.49), "liberty" to (40.69 to -74.04),
 "sydney" to (-33.86 to 151.21), "petra" to (30.33 to 35.44), "fuji" to (35.36 to 138.73),
 "santorini" to (36.46 to 25.38),
 "gandhi" to (21.64 to 69.61), "kalam" to (9.28 to 79.31), "vivekananda" to (22.57 to 88.36),
 "lakshmibai" to (25.45 to 78.57), "ashoka" to (25.61 to 85.14), "shivaji" to (19.20 to 73.85),
 "curie" to (52.23 to 21.01), "einstein" to (48.40 to 9.99), "mandela" to (-31.80 to 28.80),
 "pacific" to (0.0 to -150.0), "atlantic" to (0.0 to -30.0), "indian" to (-20.0 to 80.0),
 "southern" to (-58.0 to 90.0), "arctic" to (72.0 to 0.0)
 )

 private fun showMenu() {
 val items = arrayOf(
 " " + t("favourites"),
 " " + t("history"),
 " " + t("ai"),
 " " + t("translate"),
 "Language (" + Languages.byCode(langCode).nativeName + ")"
 )
 AlertDialog.Builder(this)
 .setTitle("WorldLens ⋮")
 .setItems(items) { _, which ->
 when (which) {
 0 -> showFavourites()
 1 -> showHistory()
 2 -> showAi()
 3 -> showTranslate()
 else -> showLanguagePicker { refreshCurrent(); if (screen == "home") showHome() }
 }
 }
 .setNegativeButton("Close", null)
 .show()
 }

 private fun topBar(): LinearLayout {
 val row = LinearLayout(this).apply {
 orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
 layoutParams = LinearLayout.LayoutParams(
 LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
 }
 row.addView(pillButton("← Map", "#0B2239", "#155E75") { showHome() })
 val spacer = View(this).apply {
 layoutParams = LinearLayout.LayoutParams(0, dp(10), 1f)
 }
 row.addView(spacer)
 row.addView(Button(this).apply {
 text = "⋮"; textSize = 24f; setTextColor(Color.WHITE)
 setTypeface(typeface, Typeface.BOLD)
 background = gradient("#0F766E", "#D97706", 26)
 layoutParams = LinearLayout.LayoutParams(dp(56), dp(56))
 setOnClickListener { showMenu() }
 })
 return row
 }

 private fun showHome(checkContinue: Boolean = false) {
 setScreen("home")
 container.setPadding(0, 0, 0, 0)
 val screenH = resources.displayMetrics.heightPixels

 val frame = android.widget.FrameLayout(this).apply {
 layoutParams = LinearLayout.LayoutParams(
 LinearLayout.LayoutParams.MATCH_PARENT, screenH - dp(28))
 }

 // real, zoomable world map (OpenStreetMap) filling the whole page
 val markers = StringBuilder()
 val favs = favourites()
 for (p in Data.places) {
 val (lat, lon) = coords[p.id] ?: continue
 val icon = if (favs.contains(p.id)) "" else p.emoji
 markers.append(
 "L.marker([$lat,$lon],{icon:L.divIcon({className:'pin'," +
 "html:'<div class=\"pinbox\" style=\"background:linear-gradient(135deg,${p.c1},${p.c2})\">$icon</div>'," +
 "iconSize:[42,42],iconAnchor:[21,21]})}).addTo(cluster)" +
 ".on('click',function(){Android.showPlace('${p.id}');});\n")
 }
 val html = """
 <!DOCTYPE html><html><head>
 <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=5.0">
 <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"/>
 <link rel="stylesheet" href="https://unpkg.com/leaflet.markercluster@1.5.3/dist/MarkerCluster.css"/>
 <link rel="stylesheet" href="https://unpkg.com/leaflet.markercluster@1.5.3/dist/MarkerCluster.Default.css"/>
 <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
 <script src="https://unpkg.com/leaflet.markercluster@1.5.3/dist/leaflet.markercluster.js"></script>
 <style>
 html,body,#map{height:100%;margin:0;padding:0;background:#aad3df;}
 .pin{background:transparent;border:none;}
 .pinbox{width:42px;height:42px;border-radius:50%;border:3px solid #fff;
 display:flex;align-items:center;justify-content:center;font-size:20px;
 box-shadow:0 3px 10px rgba(0,0,0,.45);}
 .leaflet-control-attribution{font-size:9px;}
 </style></head><body>
 <div id="map"></div>
 <script>
 var map = L.map('map',{zoomControl:false,minZoom:3,worldCopyJump:true}).setView([21,78],4);
 var cluster = L.markerClusterGroup({maxClusterRadius:55});
 L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',
 {maxZoom:18, attribution:'© OpenStreetMap'}).addTo(map);
 $markers
 map.addLayer(cluster);
 map.on('click', function(e){
 fetch('https://nominatim.openstreetmap.org/reverse?format=jsonv2&zoom=12&lat='+e.latlng.lat+'&lon='+e.latlng.lng)
 .then(function(r){return r.json();})
 .then(function(j){
 var a=j.address||{};
 var name=j.name||a.city||a.town||a.village||a.county||a.state||a.country||'Unknown place';
 Android.showMapPlace(name, j.display_name||name, e.latlng.lat, e.latlng.lng);
 }).catch(function(){
 Android.showMapPlace('Selected place', e.latlng.lat.toFixed(3)+', '+e.latlng.lng.toFixed(3), e.latlng.lat, e.latlng.lng);
 });
 });
 function flyToPlace(lat,lon){ map.flyTo([lat,lon],7); }
 function searchAnyPlace(q){
 fetch('https://nominatim.openstreetmap.org/search?format=jsonv2&limit=1&q='+encodeURIComponent(q))
 .then(function(r){return r.json();})
 .then(function(j){
 if(j.length){ var r0=j[0]; map.flyTo([r0.lat,r0.lon],9);
 Android.showMapPlace(r0.name||q, r0.display_name||q, parseFloat(r0.lat), parseFloat(r0.lon)); }
 else Android.showMapPlace(q, 'No place found for '+q, 21, 78);
 }).catch(function(){ Android.showMapPlace(q, 'Search needs internet', 21, 78); });
 }
 </script></body></html>
 """.trimIndent()

 val web = android.webkit.WebView(this).apply {
 layoutParams = android.widget.FrameLayout.LayoutParams(
 android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
 android.widget.FrameLayout.LayoutParams.MATCH_PARENT)
 settings.javaScriptEnabled = true
 settings.domStorageEnabled = true
 setOnTouchListener { v, _ ->
 v.parent.requestDisallowInterceptTouchEvent(true); false
 }
 addJavascriptInterface(object {
 @android.webkit.JavascriptInterface
 fun showPlace(id: String) {
 runOnUiThread { Data.byId(id)?.let { showDetail(it) } }
 }
 @android.webkit.JavascriptInterface
 fun showMapPlace(name: String, display: String, lat: Double, lon: Double) {
 runOnUiThread { showDynamicDetail(name, display, lat, lon) }
 }
 }, "Android")
 loadDataWithBaseURL("https://worldlens.local/", html, "text/html", "UTF-8", null)
 }
 frame.addView(web)

 // search bar on top of the map (like Google Maps) — live suggestions
 val searchRow = LinearLayout(this).apply {
 orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
 layoutParams = android.widget.FrameLayout.LayoutParams(
 android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
 android.widget.FrameLayout.LayoutParams.WRAP_CONTENT)
 .apply { setMargins(dp(14), dp(14), dp(78), 0) }
 }
 val suggestions = LinearLayout(this).apply {
 orientation = LinearLayout.VERTICAL; visibility = android.view.View.GONE
 background = GradientDrawable().apply {
 setColor(Color.WHITE); cornerRadius = dp(20).toFloat() }
 elevation = dp(10).toFloat()
 setPadding(dp(8), dp(8), dp(8), dp(8))
 layoutParams = android.widget.FrameLayout.LayoutParams(
 android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
 android.widget.FrameLayout.LayoutParams.WRAP_CONTENT)
 .apply { setMargins(dp(14), dp(82), dp(78), 0) }
 }
 fun hideSuggestions() { suggestions.visibility = android.view.View.GONE }
 fun goToPlace(name: String, display: String, lat: Double, lon: Double) {
 hideSuggestions()
 web.evaluateJavascript("flyToPlace($lat,$lon)", null)
 showDynamicDetail(name, display, lat, lon)
 }
 fun runSearch(qRaw: String) {
 val q = qRaw.trim(); if (q.isBlank()) return
 val hit = Data.places.firstOrNull {
 it.title.contains(q, true) || it.location.contains(q, true)
 }
 if (hit != null) {
 val (lat, lon) = coords[hit.id] ?: (20.0 to 78.0)
 goToPlace(hit.title, hit.location, lat, lon)
 } else {
 hideSuggestions(); toast("Searching $q… ")
 web.evaluateJavascript("searchAnyPlace(" + org.json.JSONObject.quote(q) + ")", null)
 }
 }
 fun suggestionRow(label: String, onTap: () -> Unit) {
 suggestions.addView(TextView(this).apply {
 text = label; textSize = 16f
 setTextColor(Color.parseColor("#0F172A"))
 setPadding(dp(16), dp(13), dp(16), dp(13))
 setOnClickListener { onTap() }
 })
 }
 var searchSeq = 0
 fun showSuggestions(q: String) {
 suggestions.removeAllViews()
 if (q.length < 2) { hideSuggestions(); return }
 val local = Data.places.filter {
 it.title.contains(q, true) || it.location.contains(q, true) ||
 it.category.contains(q, true)
 }.take(5)
 local.forEach { place ->
 suggestionRow("${place.title} · ${place.location}") {
 val (lat, lon) = coords[place.id] ?: (20.0 to 78.0)
 goToPlace(place.title, place.location, lat, lon)
 }
 }
 suggestions.visibility =
 if (local.isEmpty()) android.view.View.GONE else android.view.View.VISIBLE
 // live any-place suggestions from OpenStreetMap (debounced by sequence)
 val seq = ++searchSeq
 Thread {
 try {
 Thread.sleep(450)
 if (seq != searchSeq) return@Thread
 val url = "https://nominatim.openstreetmap.org/search?format=jsonv2&limit=5&q=" +
 java.net.URLEncoder.encode(q, "UTF-8")
 val conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
 conn.setRequestProperty("User-Agent", "WorldLens-Android/1.0")
 conn.connectTimeout = 6000; conn.readTimeout = 6000
 val arr = org.json.JSONArray(conn.inputStream.bufferedReader().readText())
 runOnUiThread {
 if (seq != searchSeq) return@runOnUiThread
 for (i in 0 until arr.length()) {
 val o = arr.getJSONObject(i)
 val name = o.optString("name").ifBlank { q }
 val display = o.optString("display_name", name)
 val lat = o.optDouble("lat", 21.0); val lon = o.optDouble("lon", 78.0)
 suggestionRow(" $display") { goToPlace(name, display, lat, lon) }
 }
 if (arr.length() > 0) suggestions.visibility = android.view.View.VISIBLE
 }
 } catch (_: Exception) { /* local suggestions still work offline */ }
 }.start()
 }
 val search = EditText(this).apply {
 hint = "Search places, cities, countries"; textSize = 16f
 setTextColor(Color.parseColor("#0F172A"))
 setHintTextColor(Color.parseColor("#64748B"))
 background = GradientDrawable().apply {
 setColor(Color.WHITE); cornerRadius = dp(30).toFloat() }
 elevation = dp(8).toFloat()
 setPadding(dp(22), dp(14), dp(22), dp(14)); setText(query)
 isSingleLine = true
 inputType = android.text.InputType.TYPE_CLASS_TEXT
 imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
 layoutParams = LinearLayout.LayoutParams(0, dp(60), 1f)
 setOnEditorActionListener { _, _, _ -> runSearch(text.toString()); true }
 addTextChangedListener(object : android.text.TextWatcher {
 override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
 override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {
 showSuggestions(s?.toString()?.trim() ?: "")
 }
 override fun afterTextChanged(s: android.text.Editable?) {}
 })
 }
 searchInputRef = search
 searchRow.addView(search)
 frame.addView(searchRow)
 frame.addView(suggestions)

 // floating 3 dots
 frame.addView(Button(this).apply {
 text = "⋮"; textSize = 26f; setTextColor(Color.parseColor("#0F172A"))
 setTypeface(typeface, Typeface.BOLD)
 background = GradientDrawable().apply {
 setColor(Color.WHITE); cornerRadius = dp(30).toFloat() }
 elevation = dp(10).toFloat()
 layoutParams = android.widget.FrameLayout.LayoutParams(dp(60), dp(60),
 Gravity.TOP or Gravity.END).apply { setMargins(0, dp(14), dp(14), 0) }
 setOnClickListener { showMenu() }
 })


 // attractive first-page sheet: greeting, real-photo featured places,
 // categories and the Voice Agent, over the real map
 val sheet = LinearLayout(this).apply {
 orientation = LinearLayout.VERTICAL
 background = GradientDrawable().apply {
 setColor(Color.WHITE)
 cornerRadii = floatArrayOf(dp(28).toFloat(), dp(28).toFloat(),
 dp(28).toFloat(), dp(28).toFloat(), 0f, 0f, 0f, 0f) }
 elevation = dp(16).toFloat()
 setPadding(dp(20), dp(10), dp(20), dp(18))
 layoutParams = android.widget.FrameLayout.LayoutParams(
 android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
 android.widget.FrameLayout.LayoutParams.WRAP_CONTENT,
 Gravity.BOTTOM)
 }
 sheet.addView(View(this).apply {
 background = GradientDrawable().apply {
 setColor(Color.parseColor("#CBD5E1")); cornerRadius = dp(3).toFloat() }
 layoutParams = LinearLayout.LayoutParams(dp(44), dp(5)).apply {
 gravity = Gravity.CENTER_HORIZONTAL; setMargins(0, dp(2), 0, dp(12)) }
 })
 sheet.addView(label("Where to next" +
 (if (userName.isNotBlank()) ", $userName" else "") + "?",
 24f, "#0F172A", true))
 sheet.addView(label(Data.places.size.toString() +
 " famous places · real photos · 12 languages",
 13f, "#64748B").apply { setPadding(0, dp(3), 0, dp(12)) })
 // featured places: horizontal strip of real photos
 val featuredRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
 for (fid in listOf("taj", "eiffel", "liberty", "charminar", "goldentemple", "colosseum")) {
 val fp = Data.byId(fid) ?: continue
 val fc = LinearLayout(this).apply {
 orientation = LinearLayout.VERTICAL
 layoutParams = LinearLayout.LayoutParams(dp(148),
 LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, dp(12), 0) }
 setOnClickListener { showDetail(fp) }
 }
 fc.addView(ImageView(this).apply {
 loadRealImage(this, fp); scaleType = ImageView.ScaleType.CENTER_CROP
 background = glass(16); clipToOutline = true
 layoutParams = LinearLayout.LayoutParams(dp(148), dp(104))
 })
 fc.addView(label(fp.title, 14f, "#0F172A", true)
 .apply { setPadding(0, dp(7), 0, 0) })
 fc.addView(label(fp.location, 12f, "#64748B"))
 featuredRow.addView(fc)
 }
 sheet.addView(android.widget.HorizontalScrollView(this).apply {
 isHorizontalScrollBarEnabled = false; addView(featuredRow)
 layoutParams = LinearLayout.LayoutParams(
 LinearLayout.LayoutParams.MATCH_PARENT,
 LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, dp(12)) }
 })
 val sheetCats = listOf("India", "World", "Figures", "Oceans")
 val sheetRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
 for (key in sheetCats) {
 sheetRow.addView(Button(this).apply {
 text = key; isAllCaps = false; textSize = 14f
 setTypeface(typeface, Typeface.BOLD)
 setTextColor(Color.parseColor("#0F172A"))
 background = GradientDrawable().apply {
 setColor(Color.parseColor("#F1F5F9")); cornerRadius = dp(22).toFloat()
 setStroke(dp(1), Color.parseColor("#E2E8F0")) }
 layoutParams = LinearLayout.LayoutParams(0, dp(46), 1f)
 .apply { setMargins(dp(3), 0, dp(3), 0) }
 setOnClickListener { showExplore(key) }
 })
 }
 sheet.addView(sheetRow)
 sheet.addView(pillButton("Voice Agent — say a country or city name",
 "#7C3AED", "#2563EB", primary = true) { startMic("search") }.apply {
 layoutParams = LinearLayout.LayoutParams(
 LinearLayout.LayoutParams.MATCH_PARENT, dp(56))
 .apply { setMargins(0, dp(12), 0, 0) }
 })
 frame.addView(sheet)

 container.addView(frame)

 if (checkContinue && !continueChecked) {
 continueChecked = true
 val lastId = prefs.getString("lastPlace", "") ?: ""
 val last = Data.byId(lastId)
 if (last != null) {
 AlertDialog.Builder(this)
 .setTitle("Welcome back ")
 .setMessage("Last time you were exploring ${last.emoji} ${last.title}. Continue from there?")
 .setPositiveButton("Continue") { _, _ -> showDetail(last) }
 .setNegativeButton("Start fresh") { _, _ ->
 prefs.edit().remove("lastPlace").apply()
 }
 .show()
 }
 }
 }


 // ---------- explore by category ----------
 private fun showExplore(cat: String, keepQuery: Boolean = false) {
 category = cat; if (!keepQuery) query = ""
 setScreen("explore")
 container.addView(topBar())
 container.addView(label("Explore", 30f, "#F8FAFC", true).apply {
 setPadding(0, dp(14), 0, dp(2))
 })
 container.addView(label(
 "36 places, figures and oceans — tap a card to open its story, facts and links.",
 15f, "#CBD5E1"))
 val cats = listOf("All" to "All", "India" to "India", "World" to "World",
 "Figures" to "Figures", "Oceans" to "Oceans")
 var row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
 cats.forEachIndexed { i, (key, text) ->
 if (i == 3) { container.addView(row); row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL } }
 row.addView(chip(text, category == key) { showExplore(key) })
 }
 container.addView(row)
 renderPlaceList()
 }

 private var listContainer: LinearLayout? = null
 private fun renderPlaceList() {
 // remember position so search re-renders stay in place
 var insertIndex = -1
 listContainer?.let {
 insertIndex = container.indexOfChild(it)
 container.removeView(it)
 }
 val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
 listContainer = list
 val favs = favourites()
 val filtered = Data.places.filter { p ->
 val catOk = when (category) {
 "All" -> true
 "Favourites" -> favs.contains(p.id)
 else -> p.category == category
 }
 val qOk = query.isBlank() ||
 p.title.contains(query, true) || p.location.contains(query, true) ||
 p.category.contains(query, true) || p.short.contains(query, true)
 catOk && qOk
 }
 if (filtered.isEmpty()) {
 list.addView(label("No results for \"$query\"Try another name.", 16f, "#CBD5E1")
 .apply { setPadding(0, dp(16), 0, dp(16)) })
 }
 for (p in filtered) list.addView(placeCard(p))
 if (insertIndex >= 0) container.addView(list, insertIndex)
 else container.addView(list)
 }

 private fun placeCard(p: Place): CardView {
 val c = card()
 val row = LinearLayout(this).apply {
 orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
 setPadding(dp(14), dp(14), dp(14), dp(14))
 }
 row.addView(ImageView(this).apply {
 loadRealImage(this, p)
 scaleType = ImageView.ScaleType.CENTER_CROP
 layoutParams = LinearLayout.LayoutParams(dp(92), dp(92))
 background = gradient(p.c1, p.c2, 22); clipToOutline = true
 })
 val texts = LinearLayout(this).apply {
 orientation = LinearLayout.VERTICAL
 layoutParams = LinearLayout.LayoutParams(0,
 LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(dp(16), 0, dp(6), 0) }
 }
 texts.addView(label(p.title, 18f, "#F8FAFC", true))
 texts.addView(label(" ${p.location} · ${p.category}", 13f, "#94A3B8", true))
 texts.addView(label(p.short, 14f, "#CBD5E1"))
 row.addView(texts)
 val fav = favourites().contains(p.id)
 row.addView(Button(this).apply {
 text = if (fav) "Saved" else "Save"; textSize = 13f; background = glass(18)
 layoutParams = LinearLayout.LayoutParams(dp(52), dp(52))
 setOnClickListener { toggleFav(p.id); toast(if (fav) "Removed from favourites" else "Added to favourites"); refreshCurrent() }
 })
 c.addView(row)
 c.setOnClickListener { showDetail(p) }
 return c
 }

 private fun refreshCurrent() {
 when (screen) {
 "home" -> showHome()
 "explore" -> showExplore(category)
 "favourites" -> showFavourites()
 "history" -> showHistory()
 }
 }

 // ---------- detail ----------
 private fun showDetail(p: Place) {
 setScreen("detail")
 addHistory(p.id)
 container.addView(topBar())
 val heroCard = card()
 val inner = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
 inner.addView(ImageView(this).apply {
 loadRealImage(this, p)
 scaleType = ImageView.ScaleType.CENTER_CROP // image scaling explored
 layoutParams = LinearLayout.LayoutParams(
 LinearLayout.LayoutParams.MATCH_PARENT, dp(260))
 })
 val body = LinearLayout(this).apply {
 orientation = LinearLayout.VERTICAL; setPadding(dp(22), dp(18), dp(22), dp(22))
 }
 body.addView(label("Real photo", 12f, "#94A3B8", true))
 body.addView(label(p.title, 28f, "#F8FAFC", true))
 body.addView(label(" ${p.location} · ${p.category}", 15f, "#94A3B8", true)
 .apply { setPadding(0, dp(4), 0, dp(10)) })
 body.addView(label(p.detail, 16f, "#CBD5E1"))
 inner.addView(body)
 heroCard.addView(inner)
 container.addView(heroCard)

 // quick facts card
 val factsCard = card()
 val factsInner = LinearLayout(this).apply {
 orientation = LinearLayout.VERTICAL; setPadding(dp(22), dp(18), dp(22), dp(18))
 background = glass(16)
 }
 factsInner.addView(label("Quick Facts", 19f, "#FFFFFF", true))
 for (f in p.facts) factsInner.addView(label("• $f", 15f, "#CBD5E1")
 .apply { setPadding(0, dp(6), 0, 0) })
 factsCard.addView(factsInner)
 container.addView(factsCard)

 // image scaling demo card (Case Study 2 concept)
 val scaleCard = card()
 val scaleInner = LinearLayout(this).apply {
 orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(16), dp(18), dp(16))
 }
 scaleInner.addView(label("Image Scaling", 18f, "#F8FAFC", true))
 scaleInner.addView(label("Same image, two scale types:", 14f, "#CBD5E1"))
 val scaleRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
 for ((name, type) in listOf("centerCrop" to ImageView.ScaleType.CENTER_CROP,
 "fitCenter" to ImageView.ScaleType.FIT_CENTER)) {
 val col = LinearLayout(this).apply {
 orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
 layoutParams = LinearLayout.LayoutParams(0,
 LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
 }
 col.addView(ImageView(this).apply {
 loadRealImage(this, p); scaleType = type
 layoutParams = LinearLayout.LayoutParams(dp(140), dp(100))
 background = glass(16); clipToOutline = true
 })
 col.addView(label(name, 13f, "#CBD5E1", true))
 scaleRow.addView(col)
 }
 scaleInner.addView(scaleRow)
 scaleCard.addView(scaleInner)
 container.addView(scaleCard)

 // Linkify clickable link (Case Study 2 concept)
 val linkCard = card()
 val linkInner = LinearLayout(this).apply {
 orientation = LinearLayout.VERTICAL; setPadding(dp(22), dp(18), dp(22), dp(18))
 }
 linkInner.addView(label("Learn more (tap the link)", 18f, "#F8FAFC", true))
 linkInner.addView(TextView(this).apply {
 text = p.link; textSize = 15f
 autoLinkMask = Linkify.WEB_URLS
 movementMethod = LinkMovementMethod.getInstance()
 setLinkTextColor(Color.parseColor("#38BDF8"))
 setPadding(0, dp(8), 0, 0)
 })
 linkCard.addView(linkInner)
 container.addView(linkCard)

 addWikiHistoryCard(p.title)

 // actions
 val fav = favourites().contains(p.id)
 val actions = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
 actions.addView(pillButton(t("read"),
 "#0F766E", "#D97706", primary = true) { speak(p.title + ". " + p.detail) }
 .apply { layoutParams = LinearLayout.LayoutParams(
 LinearLayout.LayoutParams.MATCH_PARENT, dp(56)).apply { setMargins(0, dp(6), 0, dp(6)) } })
 actions.addView(pillButton(if (fav) "Favourited" else "Add to Favourites",
 "#D97706", "#F59E0B") { toggleFav(p.id); showDetail(p) }
 .apply { layoutParams = LinearLayout.LayoutParams(
 LinearLayout.LayoutParams.MATCH_PARENT, dp(56)).apply { setMargins(0, dp(6), 0, dp(6)) } })
 actions.addView(pillButton(" " + t("ask") + " about ${p.title}", "#059669", "#0891B2") {
 showAi("Tell me about ${p.title}")
 }.apply { layoutParams = LinearLayout.LayoutParams(
 LinearLayout.LayoutParams.MATCH_PARENT, dp(56)).apply { setMargins(0, dp(6), 0, dp(6)) } })
 actions.addView(pillButton("Read in " + Languages.byCode(langCode).name + " (Google Translate)",
 "#0891B2", "#0E7490") { openGoogleTranslate(p.title + ". " + p.detail, langCode) }
 .apply { layoutParams = LinearLayout.LayoutParams(
 LinearLayout.LayoutParams.MATCH_PARENT, dp(56)).apply { setMargins(0, dp(6), 0, dp(6)) } })
 container.addView(actions)
 }


 // ---------- any-place details + history (map tap / search) ----------
 private fun fetchUrl(url: String): String? = try {
 val conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
 conn.setRequestProperty("User-Agent", "WorldLens-Android/1.0 (college project)")
 conn.connectTimeout = 8000; conn.readTimeout = 8000
 conn.inputStream.bufferedReader().readText()
 } catch (e: Exception) { null }

 /** RAG retrieval: search Wikipedia, return (title, extract). */
 private fun wikiExtract(query: String): Pair<String, String>? {
 val q = Uri.encode(query)
 val searchJson = fetchUrl(
 "https://en.wikipedia.org/w/api.php?action=query&list=search&srsearch=$q" +
 "&srlimit=1&format=json") ?: return null
 val title = try {
 org.json.JSONObject(searchJson).getJSONObject("query")
 .getJSONArray("search").getJSONObject(0).getString("title")
 } catch (e: Exception) { return null }
 val pageJson = fetchUrl(
 "https://en.wikipedia.org/w/api.php?action=query&prop=extracts&explaintext=1" +
 "&exsectionformat=plain&titles=" + Uri.encode(title) + "&format=json") ?: return null
 return try {
 val pages = org.json.JSONObject(pageJson).getJSONObject("query").getJSONObject("pages")
 val page = pages.getJSONObject(pages.keys().next())
 val extract = page.optString("extract", "").trim()
 if (extract.isBlank()) null else title to extract.take(3500)
 } catch (e: Exception) { null }
 }

 private fun dynFavs(): MutableSet<String> =
 (prefs.getStringSet("dynFavs", emptySet()) ?: emptySet()).toMutableSet()

 private fun showDynamicDetail(name: String, display: String, lat: Double, lon: Double) {
 setScreen("detail")
 addHistory("dyn:" + Uri.encode(name) + ":" + lat + ":" + lon)
 container.addView(topBar())
 val header = LinearLayout(this).apply {
 orientation = LinearLayout.VERTICAL
 background = gradient("#0F766E", "#0E7490", 32)
 setPadding(dp(24), dp(24), dp(24), dp(24))
 }
 header.addView(label(" $name", 30f, "#FFFFFF", true))
 header.addView(label(display, 15f, "#CCFBF1").apply { setPadding(0, dp(6), 0, 0) })
 header.addView(label("Coordinates: %.4f, %.4f".format(lat, lon), 14f, "#CCFBF1", true)
 .apply { setPadding(0, dp(8), 0, 0) })
 container.addView(header)

 val cardView = card()
 val inner = LinearLayout(this).apply {
 orientation = LinearLayout.VERTICAL; setPadding(dp(22), dp(18), dp(22), dp(22))
 }
 inner.addView(label("Details & History", 20f, "#F8FAFC", true))
 val body = label("Loading history of $name… ⏳", 16f, "#CBD5E1")
 .apply { setPadding(0, dp(10), 0, 0) }
 inner.addView(body)
 cardView.addView(inner)
 container.addView(cardView)

 var loadedText = name
 Thread {
 val result = wikiExtract(name)
 runOnUiThread {
 if (screen != "detail") return@runOnUiThread
 if (result != null) {
 loadedText = result.second
 body.text = result.second +
 "\n\n— Source: Wikipedia (" + result.first + ")"
 } else {
 body.text = "No detailed history found online for $name yet. " +
 "Check your internet connection and tap the place again, " +
 "or ask the AI Guide about it below."
 }
 }
 }.start()

 val key = name + "|" + lat + "|" + lon + "|" + display
 val isFav = dynFavs().contains(key)
 val actions = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
 actions.addView(pillButton("Read aloud", "#0F766E", "#D97706", primary = true) {
 speak(name + ". " + loadedText.take(600))
 }.apply { layoutParams = LinearLayout.LayoutParams(
 LinearLayout.LayoutParams.MATCH_PARENT, dp(56)).apply { setMargins(0, dp(6), 0, dp(6)) } })
 actions.addView(pillButton(if (isFav) "Favourited" else "Add to Favourites",
 "#D97706", "#F59E0B") {
 val f = dynFavs()
 if (f.contains(key)) f.remove(key) else f.add(key)
 prefs.edit().putStringSet("dynFavs", f).apply()
 showDynamicDetail(name, display, lat, lon)
 }.apply { layoutParams = LinearLayout.LayoutParams(
 LinearLayout.LayoutParams.MATCH_PARENT, dp(56)).apply { setMargins(0, dp(6), 0, dp(6)) } })
 actions.addView(pillButton("Ask AI about $name", "#059669", "#0891B2") {
 showAi("Tell me about $name")
 }.apply { layoutParams = LinearLayout.LayoutParams(
 LinearLayout.LayoutParams.MATCH_PARENT, dp(56)).apply { setMargins(0, dp(6), 0, dp(6)) } })
 actions.addView(pillButton("Open in Google Maps", "#0891B2", "#0E7490") {
 try {
 startActivity(Intent(Intent.ACTION_VIEW,
 Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$lon")))
 } catch (e: Exception) { toast("No browser found") }
 }.apply { layoutParams = LinearLayout.LayoutParams(
 LinearLayout.LayoutParams.MATCH_PARENT, dp(56)).apply { setMargins(0, dp(6), 0, dp(6)) } })
 container.addView(actions)
 }

 private fun dynCard(name: String, display: String, lat: Double, lon: Double): View {
 val c = card()
 val inner = LinearLayout(this).apply {
 orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(16), dp(20), dp(16))
 }
 inner.addView(label(" $name", 19f, "#F8FAFC", true))
 inner.addView(label(display, 14f, "#94A3B8").apply { setPadding(0, dp(4), 0, 0) })
 c.addView(inner)
 c.setOnClickListener { showDynamicDetail(name, display, lat, lon) }
 return c
 }


 // ---------- full history (Wikipedia RAG) for known places ----------
 private fun addWikiHistoryCard(title: String) {
 val cardView = card()
 val inner = LinearLayout(this).apply {
 orientation = LinearLayout.VERTICAL; setPadding(dp(22), dp(18), dp(22), dp(22))
 }
 inner.addView(label("Full History", 20f, "#F8FAFC", true))
 val body = label("Loading full history… ⏳", 16f, "#CBD5E1")
 .apply { setPadding(0, dp(10), 0, 0) }
 inner.addView(body)
 cardView.addView(inner)
 container.addView(cardView)
 Thread {
 val result = wikiExtract(title)
 runOnUiThread {
 if (screen != "detail") return@runOnUiThread
 body.text = if (result != null)
 result.second + "\n\n— Source: Wikipedia (" + result.first + ")"
 else "Full history could not load. Check internet and open this place again."
 }
 }.start()
 }

 // ---------- favourites / history ----------
 private fun showFavourites() {
 setScreen("favourites")
 container.addView(topBar())
 container.addView(label(" " + t("favourites"), 28f, "#F8FAFC", true)
 .apply { setPadding(0, dp(8), 0, dp(4)) })
 val favs = Data.places.filter { favourites().contains(it.id) }
 val dyn = dynFavs().mapNotNull { e ->
 val parts = e.split("|")
 if (parts.size < 4) null
 else Triple(parts[0], parts[3], (parts[1].toDoubleOrNull() ?: 0.0) to
 (parts[2].toDoubleOrNull() ?: 0.0))
 }
 if (favs.isEmpty() && dyn.isEmpty()) container.addView(label(
 "No favourites yet. Tap star on any place to save it here.", 16f, "#CBD5E1"))
 for (p in favs) container.addView(placeCard(p))
 for ((name, display, ll) in dyn)
 container.addView(dynCard(name, display, ll.first, ll.second))
 }

 private fun showHistory() {
 setScreen("history")
 container.addView(topBar())
 container.addView(label(" " + t("history"), 28f, "#F8FAFC", true)
 .apply { setPadding(0, dp(8), 0, dp(4)) })
 container.addView(label("Places you explored recently. Tap to continue.", 15f, "#CBD5E1"))
 val raw = (prefs.getString("history", "") ?: "").split(",")
 .filter { it.contains("|") }
 if (raw.isEmpty()) container.addView(label(
 "Nothing here yet — start exploring!", 16f, "#CBD5E1").apply { setPadding(0, dp(14), 0, 0) })
 for (e in raw) {
 val id = e.substringBefore("|")
 val time = e.substringAfter("|").toLongOrNull() ?: 0L
 val whenText = java.text.SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH)
 .format(java.util.Date(time))
 container.addView(label(" $whenText", 12f, "#94A3B8", true)
 .apply { setPadding(dp(6), dp(10), 0, 0) })
 if (id.startsWith("dyn:")) {
 val parts = id.split(":")
 if (parts.size >= 4) {
 val name = Uri.decode(parts[1])
 container.addView(dynCard(name, name,
 parts[2].toDoubleOrNull() ?: 0.0,
 parts[3].toDoubleOrNull() ?: 0.0))
 }
 } else {
 Data.byId(id)?.let { container.addView(placeCard(it)) }
 }
 }
 if (raw.isNotEmpty()) container.addView(
 pillButton("Clear history", "#DC2626", "#F97316") {
 prefs.edit().remove("history").remove("lastPlace").apply(); showHistory()
 })
 }

 // ---------- AI guide ----------
 private fun showAi(prefill: String = "") {
 setScreen("ai")
 container.addView(topBar())
 val header = LinearLayout(this).apply {
 orientation = LinearLayout.VERTICAL
 background = gradient("#064E3B", "#0891B2", 32)
 setPadding(dp(24), dp(22), dp(24), dp(22))
 }
 header.addView(label("AI Guide", 26f, "#FFFFFF", true))
 header.addView(label(
 "Hi! Ask me ANYTHING — places, history, cooking, science, general questions. " +
 "Type or tap the mic ", 15f, "#D1FAE5").apply { setPadding(0, dp(6), 0, 0) })
 container.addView(header)

 if (chat.isEmpty()) chat.add(false to
 "${greetingWord()}, $userName! I am your WorldLens guide. " +
 "Try asking: \"Tell me about Taj Mahal\", \"How to make dosa?\" or any general question.")
 for ((isUser, msg) in chat) container.addView(chatBubble(isUser, msg))

 val suggestions = listOf("Largest ocean?", "How to cook chicken biryani?",
 "Who was Abdul Kalam?", "What is photosynthesis?")
 val sugRow = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
 for (s in suggestions) sugRow.addView(chip(" $s", false) { askAi(s) })
 container.addView(sugRow)

 val inputRow = LinearLayout(this).apply {
 orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
 layoutParams = LinearLayout.LayoutParams(
 LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
 .apply { setMargins(0, dp(12), 0, dp(8)) }
 }
 val input = EditText(this).apply {
 hint = "Ask your doubt…"; textSize = 16f; setTextColor(Color.parseColor("#F8FAFC")); setHintTextColor(Color.parseColor("#94A3B8")); background = glass(24)
 setPadding(dp(20), dp(14), dp(20), dp(14))
 layoutParams = LinearLayout.LayoutParams(0, dp(60), 1f)
 }
 aiInputRef = input
 inputRow.addView(input)
 inputRow.addView(pillButton("Voice", "#D97706", "#F59E0B") { startMic("ai") })
 inputRow.addView(pillButton("Send", "#059669", "#0891B2", primary = true) {
 val q = input.text.toString().trim()
 if (q.isNotBlank()) askAi(q)
 })
 container.addView(inputRow)
 if (prefill.isNotBlank()) askAi(prefill)
 }

 private fun chatBubble(isUser: Boolean, msg: String): View {
 val row = LinearLayout(this).apply {
 orientation = LinearLayout.HORIZONTAL
 gravity = if (isUser) Gravity.END else Gravity.START
 layoutParams = LinearLayout.LayoutParams(
 LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
 .apply { setMargins(0, dp(5), 0, dp(5)) }
 }
 val bubble = label(msg, 15f, if (isUser) "#FFFFFF" else "#F1F5F9").apply {
 background = if (isUser) gradient("#0F766E", "#D97706", 22) else glass(22)
 setPadding(dp(18), dp(14), dp(18), dp(14))
 layoutParams = LinearLayout.LayoutParams(dp(290),
 LinearLayout.LayoutParams.WRAP_CONTENT)
 }
 row.addView(bubble)
 return row
 }

 private fun askAi(question: String) {
 chat.add(true to question)
 val local = aiAnswer(question)
 if (local != null) {
 chat.add(false to local)
 showAi()
 scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
 } else {
 chat.add(false to "Thinking… (searching my knowledge)")
 showAi()
 scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
 Thread {
 val result = wikiExtract(question
 .replace(Regex("(?i)how to|what is|who is|tell me about|explain|please"), "")
 .trim().ifBlank { question })
 runOnUiThread {
 chat[chat.lastIndex] = false to if (result != null)
 " " + result.first + "\n\n" + result.second.take(1400) +
 "\n\n— Retrieved from Wikipedia (RAG)"
 else "Sorry, I could not find that. Check internet and ask again, " +
 "or try a place, cooking, science or history question."
 if (screen == "ai") {
 showAi()
 scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
 }
 }
 }.start()
 }
 }

 private fun aiAnswer(qRaw: String): String? {
 val q = qRaw.lowercase()
 // direct place match
 val match = Data.places.firstOrNull { p ->
 q.contains(p.title.lowercase().substringBefore(" —").substringBefore(",")) ||
 q.contains(p.id) || p.title.lowercase().split(" ").any { it.length > 4 && q.contains(it) }
 }
 if (match != null) return "${match.emoji} ${match.title} (${match.location})\n\n${match.detail}\n\n" +
 "Quick facts:\n" + match.facts.joinToString("\n") { "• $it" } +
 "\n\nTap its card in Explore to see photos, links and read-aloud."
 // cooking (general questions, not only maps)
 val cooking = listOf(
 "biryani" to "Chicken Biryani (simple):\n1) Marinate chicken with curd, ginger-garlic, chilli, turmeric, biryani masala, salt (30 min).\n2) Boil basmati rice till 70% cooked with whole spices, drain.\n3) Layer chicken, rice, fried onions, mint, saffron milk in a heavy pot.\n4) Seal and cook on dum: 10 min high, 25 min low. Rest 10 min, then mix gently. Enjoy! ",
 "dosa" to "Dosa: Soak rice + urad dal (3:1) 6 hours, grind, ferment overnight. Spread batter thin on a hot tawa, drizzle oil, cook till golden and crisp. Serve with coconut chutney + sambar.",
 "rice" to "Perfect rice: Wash 1 cup rice, add 1.5 cups water, soak 20 min. Cook covered on low 12 min, rest 10 min, fluff with a fork.",
 "egg" to "Boiled egg: Put eggs in water, bring to boil, switch off, cover 9-10 min. Cool in cold water and peel. For omelette: whisk 2 eggs + salt + chilli + onion, pour on hot oiled pan, fold when set.",
 "tea" to "Masala tea: Boil 1 cup water with crushed ginger + cardamom, add 1 tsp tea leaves, then 1/2 cup milk + sugar. Simmer 2 min, strain and serve hot.",
 "chicken curry" to "Chicken curry: Fry onions golden, add ginger-garlic, tomato, turmeric, chilli, coriander powder. Add chicken + salt, cook 20 min, finish with garam masala + coriander leaves."
 )
 for ((dish, recipe) in cooking)
 if (q.contains(dish) && (q.contains("cook") || q.contains("make") ||
 q.contains("recipe") || q.contains("how"))) return recipe
 // simple maths
 val math = Regex("(\\d+)\\s*([+\\-*/x])\\s*(\\d+)").find(q)
 if (math != null) {
 val a = math.groupValues[1].toDouble(); val b = math.groupValues[3].toDouble()
 val r = when (math.groupValues[2]) {
 "+" -> a + b; "-" -> a - b; "*", "x" -> a * b
 else -> if (b != 0.0) a / b else Double.NaN
 }
 return " $a ${math.groupValues[2]} $b = " +
 if (r % 1.0 == 0.0) r.toInt().toString() else "%.2f".format(r)
 }
 return when {
 q.contains("largest ocean") || q.contains("biggest ocean") ->
 "The Pacific Ocean is the largest — about 165 million sq km, bigger than all land on Earth combined! Its deepest point is the Mariana Trench."
 q.contains("ocean") ->
 "Earth has 5 oceans: Pacific (largest), Atlantic, Indian, Southern and Arctic (smallest). Open the Oceans category to explore each one."
 q.contains("india") && (q.contains("place") || q.contains("famous") || q.contains("visit")) ->
 "Famous places in India in this app: " +
 Data.places.filter { it.category == "India" }.joinToString(", ") { it.title } +
 ". My top pick for you: Taj Mahal and Hampi!"
 q.contains("figure") || q.contains("leader") || q.contains("scientist") ->
 "Historical figures here: " +
 Data.places.filter { it.category == "Figures" }.joinToString(", ") { it.title } + "."
 q.contains("hello") || q.contains("hi") || q.contains("hey") ->
 "${greetingWord()}, $userName! Ask me about any place, figure or ocean — for example \"Tell me about Hampi\"."
 q.contains("language") ->
 "This app supports ${Languages.all.size} languages: " +
 Languages.all.joinToString(", ") { it.name } +
 ". Change language from the button on Home, and use the Translate tab for any text."
 q.contains("favourite") || q.contains("favorite") ->
 "Tap the star on any card to save it. Your favourites are in the ⋮ menu."
 else -> null // general question: retrieve from Wikipedia (RAG)
 }
 }

 // ---------- translator ----------
 private fun showTranslate() {
 setScreen("translate")
 container.addView(topBar())
 val header = LinearLayout(this).apply {
 orientation = LinearLayout.VERTICAL
 background = gradient("#1E3A8A", "#0891B2", 32)
 setPadding(dp(24), dp(22), dp(24), dp(22))
 }
 header.addView(label("Translator", 26f, "#FFFFFF", true))
 header.addView(label("Type anything, pick a language, and translate with Google Translate. " +
 "Or learn quick travel phrases below.", 15f, "#DBEAFE").apply { setPadding(0, dp(6), 0, 0) })
 container.addView(header)

 val input = EditText(this).apply {
 hint = "Type text to translate…"; textSize = 17f; setTextColor(Color.parseColor("#F8FAFC")); setHintTextColor(Color.parseColor("#94A3B8")); background = glass(20)
 setPadding(dp(20), dp(16), dp(20), dp(16)); minLines = 2
 layoutParams = LinearLayout.LayoutParams(
 LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
 .apply { setMargins(0, dp(16), 0, dp(8)) }
 }
 container.addView(input)
 container.addView(label("Translate to: " + Languages.byCode(langCode).name +
 " (" + Languages.byCode(langCode).nativeName + ")", 16f, "#F8FAFC", true))
 val langRow = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
 var row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
 Languages.all.forEachIndexed { i, lang ->
 if (i % 3 == 0 && i > 0) { langRow.addView(row); row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL } }
 row.addView(chip(lang.nativeName, lang.code == langCode) {
 langCode = lang.code; showTranslate()
 })
 }
 langRow.addView(row)
 container.addView(langRow)
 container.addView(pillButton("Translate with Google", "#0E7490", "#0891B2", primary = true) {
 val text = input.text.toString().trim()
 if (text.isBlank()) toast("Type something first ")
 else openGoogleTranslate(text, langCode)
 }.apply { layoutParams = LinearLayout.LayoutParams(
 LinearLayout.LayoutParams.MATCH_PARENT, dp(58)).apply { setMargins(0, dp(10), 0, dp(6)) } })
 container.addView(pillButton(t("read"), "#0F766E", "#D97706", primary = true) {
 val text = input.text.toString().trim()
 if (text.isBlank()) toast("Type something first ") else speak(text)
 }.apply { layoutParams = LinearLayout.LayoutParams(
 LinearLayout.LayoutParams.MATCH_PARENT, dp(58)) })

 container.addView(label("Quick phrases in " + Languages.byCode(langCode).name,
 20f, "#F8FAFC", true).apply { setPadding(0, dp(18), 0, dp(4)) })
 Languages.phrases.forEachIndexed { i, en ->
 val c = card()
 val inner = LinearLayout(this).apply {
 orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
 setPadding(dp(20), dp(14), dp(20), dp(14))
 }
 val texts = LinearLayout(this).apply {
 orientation = LinearLayout.VERTICAL
 layoutParams = LinearLayout.LayoutParams(0,
 LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
 }
 texts.addView(label(Languages.phrase(langCode, i), 18f, "#F8FAFC", true))
 texts.addView(label(en, 14f, "#94A3B8"))
 inner.addView(texts)
 inner.addView(Button(this).apply {
 text = "Play"; textSize = 13f; background = glass(18)
 layoutParams = LinearLayout.LayoutParams(dp(52), dp(52))
 setOnClickListener { speakDirect(Languages.phrase(langCode, i), langCode) }
 })
 c.addView(inner)
 container.addView(c)
 }
 }

 private fun openGoogleTranslate(text: String, target: String) {
 val url = "https://translate.google.com/?sl=auto&tl=" + target +
 "&text=" + Uri.encode(text) + "&op=translate"
 try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
 catch (e: Exception) { toast("No browser found to open Google Translate") }
 }

 // ---------- language picker ----------
 private fun showLanguagePicker(after: () -> Unit) {
 val names = Languages.all.map { "${it.nativeName} · ${it.name}" }.toTypedArray()
 AlertDialog.Builder(this)
 .setTitle("Choose language (${Languages.all.size} languages)")
 .setItems(names) { _, which ->
 langCode = Languages.all[which].code
 toast("Language: " + Languages.all[which].name)
 after()
 }
 .setNegativeButton("Cancel", null)
 .show()
 }

 // ---------- mic (voice input) ----------
 private fun startMic(target: String) {
 micTarget = target
 if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) !=
 PackageManager.PERMISSION_GRANTED) {
 requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 2001)
 return
 }
 launchMic()
 }

 override fun onRequestPermissionsResult(
 requestCode: Int, permissions: Array<out String>, grantResults: IntArray
 ) {
 super.onRequestPermissionsResult(requestCode, permissions, grantResults)
 if (requestCode == 2001) {
 if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) launchMic()
 else toast("Microphone permission is needed for voice command ")
 }
 }

 private fun launchMic() {
 val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
 putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
 RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
 putExtra(RecognizerIntent.EXTRA_LANGUAGE,
 Languages.byCode(langCode).localeTag)
 putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak now ")
 putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
 }
 if (intent.resolveActivity(packageManager) == null) {
 toast("Voice input is not available — enable Google voice typing in Settings ")
 return
 }
 try { startActivityForResult(intent, 1001) }
 catch (e: Exception) {
 // some phones reject the language extra: retry with the default language
 try {
 intent.removeExtra(RecognizerIntent.EXTRA_LANGUAGE)
 startActivityForResult(intent, 1001)
 } catch (e2: Exception) {
 toast("Voice input is not available on this phone ")
 }
 }
 }

 @Deprecated("Deprecated in Java")
 override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
 super.onActivityResult(requestCode, resultCode, data)
 if (requestCode == 1001) {
 if (resultCode != RESULT_OK) {
 toast("Did not catch that — tap and try again")
 return
 }
 val results = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
 val spoken = results?.firstOrNull()?.trim().orEmpty()
 if (spoken.isBlank()) { toast("Did not catch that — tap and try again"); return }
 toast("Heard: $spoken")
 if (micTarget == "ai") {
 aiInputRef?.setText(spoken)
 askAi(spoken)
 } else {
 handleVoicePlace(spoken)
 }
 }
 }


 /** Voice: say a place name to open it, or only a city/country name
 * (e.g. "Hyderabad", "Paris", "India", "France") to see ALL famous
 * places in that city or country. */
 private fun handleVoicePlace(spokenRaw: String) {
 val spoken = spokenRaw.lowercase()
 .replace(Regex("[^a-z ]"), " ")
 .replace(Regex("\\b(famous|places|place|in|of|the|show|me|tourist|spots|visit)\\b"), " ")
 .replace(Regex("\\s+"), " ").trim()
 if (spoken.isBlank()) { toast("Say a city, country or place name "); return }
 val exact = Data.places.firstOrNull { it.title.lowercase() == spoken }
 if (exact != null) { showDetail(exact); return }
 val word = Regex("\\b" + Regex.escape(spoken) + "\\b")
 val matches = Data.places.filter { p ->
 (p.category == "India" || p.category == "World") &&
 (word.containsMatchIn(p.keywords) ||
 word.containsMatchIn(p.location.lowercase()) ||
 word.containsMatchIn(p.title.lowercase()))
 }
 when {
 matches.size == 1 && matches[0].title.lowercase().contains(spoken) ->
 showDetail(matches[0])
 matches.isNotEmpty() -> showVoiceResults(spoken, matches)
 else -> { query = spokenRaw; showExplore("All", keepQuery = true) }
 }
 }

 private fun showVoiceResults(place: String, matches: List<Place>) {
 setScreen("explore")
 container.addView(topBar())
 container.addView(label("Famous places in " +
 place.replaceFirstChar { it.uppercase() }, 26f, "#F8FAFC", true))
 container.addView(label(matches.size.toString() +
 " famous places found — tap any place to see its real photo and details.",
 15f, "#CBD5E1").apply { setPadding(0, dp(6), 0, dp(14)) })
 if (ttsReady) speakDirect(
 "Here are " + matches.size + " famous places in " + place + ".", "en")
 for (p in matches) container.addView(placeCard(p))
 }

 /** Loads the REAL original photo of the place from Wikipedia.
 * The drawn scene stays only while loading / if offline. */
 private fun loadRealImage(iv: ImageView, p: Place) {
 // real photo is embedded in the app: shows instantly, even offline
 val embedded = resources.getIdentifier(
 "real_" + p.id, "drawable", packageName)
 if (embedded != 0) { iv.setImageResource(embedded); return }
 realImageCache[p.id]?.let { iv.setImageBitmap(it); return }
 iv.tag = p.id
 Thread {
 try {
 val slug = p.link.substringAfterLast("/")
 val json = fetchUrl(
 "https://en.wikipedia.org/api/rest_v1/page/summary/" + slug)
 ?: return@Thread
 val obj = org.json.JSONObject(json)
 val src = obj.optJSONObject("thumbnail")?.optString("source")
 ?.takeIf { it.isNotBlank() } ?: return@Thread
 val big = src.replace(Regex("/\\d+px-"), "/800px-")
 val conn = java.net.URL(big).openConnection()
 as java.net.HttpURLConnection
 conn.setRequestProperty("User-Agent",
 "WorldLens-Android/1.0 (college project)")
 conn.connectTimeout = 8000; conn.readTimeout = 8000
 val bmp = BitmapFactory.decodeStream(conn.inputStream)
 ?: return@Thread
 realImageCache[p.id] = bmp
 runOnUiThread { if (iv.tag == p.id) iv.setImageBitmap(bmp) }
 } catch (e: Exception) { /* keep fallback scene */ }
 }.start()
 }

 // ---------- read aloud (TTS): choose Telugu / Hindi / English ----------
 private fun speak(text: String) {
 if (text.isBlank()) { toast("Nothing to read "); return }
 val options = arrayOf("తెలుగు · Telugu", "हिन्दी · Hindi", "English")
 val codes = arrayOf("te", "hi", "en")
 val saved = prefs.getString("readLang", "en") ?: "en"
 val checked = codes.indexOf(saved).coerceAtLeast(0)
 AlertDialog.Builder(this)
 .setTitle("Read aloud in…")
 .setSingleChoiceItems(options, checked) { dialog, which ->
 val code = codes[which]
 prefs.edit().putString("readLang", code).apply()
 dialog.dismiss()
 readInLanguage(text, code)
 }
 .setNegativeButton("Cancel", null)
 .show()
 }

 /** Reads only in the chosen language: Telugu/Hindi text is translated first. */
 private fun readInLanguage(text: String, code: String) {
 if (!ttsReady) { toast("Voice is getting ready, try again in a second "); return }
 if (code == "en") { speakDirect(text, "en"); return }
 val name = if (code == "te") "Telugu" else "Hindi"
 toast("Preparing $name voice… ")
 Thread {
 val translated = translateForSpeech(text, code)
 runOnUiThread {
 if (translated.isNullOrBlank()) {
 toast("Connect to internet to read in $name ")
 } else {
 speakDirect(translated, code)
 }
 }
 }.start()
 }

 private fun translateForSpeech(text: String, target: String): String? {
 // translate in sentence-sized chunks so long details fit the request
 val chunks = mutableListOf<String>()
 var current = ""
 for (sentence in text.split(Regex("(?<=[.!?])\\s+"))) {
 if ((current + " " + sentence).length > 450 && current.isNotBlank()) {
 chunks.add(current); current = sentence
 } else {
 current = if (current.isBlank()) sentence else "$current $sentence"
 }
 }
 if (current.isNotBlank()) chunks.add(current)
 val out = StringBuilder()
 for (chunk in chunks) {
 val url = "https://translate.googleapis.com/translate_a/single" +
 "?client=gtx&sl=auto&tl=" + target + "&dt=t&q=" + Uri.encode(chunk)
 val json = fetchUrl(url) ?: return null
 try {
 val parts = org.json.JSONArray(json).getJSONArray(0)
 for (i in 0 until parts.length()) {
 out.append(parts.getJSONArray(i).optString(0))
 }
 out.append(" ")
 } catch (e: Exception) { return null }
 }
 return out.toString().trim()
 }

 private fun speakDirect(text: String, code: String) {
 if (!ttsReady) { toast("Voice is getting ready, try again in a second "); return }
 val lang = Languages.byCode(code)
 val locale = Locale.forLanguageTag(lang.localeTag)
 val result = tts?.setLanguage(locale)
 if (result == TextToSpeech.LANG_MISSING_DATA ||
 result == TextToSpeech.LANG_NOT_SUPPORTED) {
 toast(lang.name + " voice is not installed on this phone ")
 return
 }
 tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "worldlens")
 }
}
