package com.tvbox.bongdatv

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.http.SslError
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.SslErrorHandler
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.Coil
import coil.ImageLoader
import coil.decode.SvgDecoder
import coil.load
import coil.transform.CircleCropTransformation
import org.json.JSONArray
import org.json.JSONTokener

data class MatchCardData(
    val leagueName: String,
    val leagueLogo: String,
    val statusText: String,
    val kickoffTime: String,
    val homeName: String,
    val homeLogo: String,
    val awayName: String,
    val awayLogo: String,
    val homeScore: String,
    val awayScore: String,
    val hasScore: Boolean,
    val htScore: String,
    val corners: String,
    val yellowCards: String,
    val blvName: String,
    val blvAvatar: String,
    val blvExtra: String,
    val odds1: String,
    val odds2: String,
    val odds3: String,
    val isLive: Boolean,
    val category: String,
    val url: String
)

class MainActivity : AppCompatActivity() {

    private val prefsName = "bongda_tv_prefs"
    private val keyBaseUrl = "base_url"
    private val defaultBaseUrl = "https://xoilaczsz.cc/"

    private val allMatches = mutableListOf<MatchCardData>()
    private val displayedMatches = mutableListOf<MatchCardData>()

    private lateinit var adapter: MatchCardAdapter
    private lateinit var statusText: TextView
    private lateinit var hiddenWebView: WebView
    private lateinit var extractScript: String

    private var currentTab = "LIVE"
    private val tabButtons = mutableMapOf<String, Button>()

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        NetworkClient.currentReferer = getBaseUrl()
        initCoilImageLoader()
        extractScript = assets.open("extract_matches.js").bufferedReader().use { it.readText() }

        val rootStack = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#121316"))
        }

        hiddenWebView = WebView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            isFocusable = false
            isFocusableInTouchMode = false
            descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                loadsImagesAutomatically = true
                useWideViewPort = true
                loadWithOverviewMode = true
                allowFileAccess = false
                allowContentAccess = false
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                userAgentString = NetworkClient.DESKTOP_USER_AGENT
            }

            webViewClient = object : WebViewClient() {
                @SuppressLint("WebViewClientOnReceivedSslError")
                override fun onReceivedSslError(
                    view: WebView?,
                    handler: SslErrorHandler?,
                    error: SslError?
                ) {
                    handler?.proceed()
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    view?.evaluateJavascript(
                        "window.scrollTo(0, 900); setTimeout(function(){ window.scrollTo(0, 2000); }, 700); setTimeout(function(){ window.scrollTo(0, 0); }, 1400);",
                        null
                    )
                    view?.postDelayed({ extractMatchesFromDom() }, 2400)
                    view?.postDelayed({
                        if (allMatches.isEmpty()) extractMatchesFromDom()
                    }, 5200)
                }
            }
        }

        val mainForeground = LinearLayout(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#121316"))
            setPadding(24, 20, 24, 16)
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(8, 0, 8, 4)
        }

        val appTitle = TextView(this).apply {
            text = "XOILAC TV"
            setTextColor(Color.parseColor("#25AE2C"))
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            setPadding(0, 0, 24, 0)
        }
        headerRow.addView(appTitle)

        val btnLive = createNavButton("Đang diễn ra") { selectTab("LIVE") }
        val btnUpcoming = createNavButton("Sắp diễn ra") { selectTab("UPCOMING") }
        val btnSchedule = createNavButton("Lịch trình") { selectTab("SCHEDULE") }
        val btnReload = createNavButton("Tải lại") { loadMatchesFromWeb() }
        val btnDomain = createNavButton("Đổi tên miền") { showChangeDomainDialog() }

        tabButtons["LIVE"] = btnLive
        tabButtons["UPCOMING"] = btnUpcoming
        tabButtons["SCHEDULE"] = btnSchedule

        headerRow.addView(btnLive)
        headerRow.addView(btnUpcoming)
        headerRow.addView(btnSchedule)
        headerRow.addView(btnReload)
        headerRow.addView(btnDomain)

        statusText = TextView(this).apply {
            text = "Đang đồng bộ danh sách trận đấu trực tiếp..."
            setTextColor(Color.parseColor("#9AA0A6"))
            textSize = 13.5f
            setPadding(10, 8, 10, 8)
        }

        val recyclerView = RecyclerView(this).apply {
            layoutManager = GridLayoutManager(this@MainActivity, 2)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            clipToPadding = false
            itemAnimator = null
        }

        adapter = MatchCardAdapter(displayedMatches) { match ->
            val intent = Intent(this, PlayerActivity::class.java).apply {
                putExtra("MATCH_URL", match.url)
                putExtra("BASE_URL", getBaseUrl())
            }
            startActivity(intent)
        }
        recyclerView.adapter = adapter

        mainForeground.addView(headerRow)
        mainForeground.addView(statusText)
        mainForeground.addView(recyclerView)

        rootStack.addView(hiddenWebView)
        rootStack.addView(mainForeground)
        setContentView(rootStack)

        updateNavButtonsStyle()
        btnLive.requestFocus()
        loadMatchesFromWeb()
    }

    private fun initCoilImageLoader() {
        val loader = ImageLoader.Builder(this)
            .okHttpClient(NetworkClient.okHttpClient)
            .components {
                add(SvgDecoder.Factory())
            }
            .crossfade(true)
            .build()
        Coil.setImageLoader(loader)
    }

    private fun dp(value: Float): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun getBaseUrl(): String {
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        return prefs.getString(keyBaseUrl, defaultBaseUrl) ?: defaultBaseUrl
    }

    private fun saveBaseUrl(newUrl: String) {
        var formatted = newUrl.trim()
        if (!formatted.startsWith("http://") && !formatted.startsWith("https://")) {
            formatted = "https://$formatted"
        }
        if (!formatted.endsWith("/")) {
            formatted += "/"
        }
        NetworkClient.currentReferer = formatted
        getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            .edit()
            .putString(keyBaseUrl, formatted)
            .apply()
    }

    private fun showChangeDomainDialog() {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            setText(getBaseUrl())
            setSelection(text.length)
            setPadding(dp(16f), dp(14f), dp(16f), dp(14f))
        }
        AlertDialog.Builder(this)
            .setTitle("Đổi địa chỉ trang web bóng đá")
            .setView(input)
            .setPositiveButton("Lưu & Tải lại") { _, _ ->
                val entered = input.text.toString()
                if (entered.isNotBlank()) {
                    saveBaseUrl(entered)
                    loadMatchesFromWeb()
                }
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun createNavButton(label: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            setAllCaps(false)
            textSize = 13.5f
            isFocusable = true
            isFocusableInTouchMode = false
            setTextColor(Color.WHITE)
            minimumHeight = 0
            minHeight = 0
            setPadding(dp(16f), dp(8f), dp(16f), dp(8f))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                marginEnd = dp(10f)
            }
            setOnFocusChangeListener { _, _ -> updateNavButtonsStyle() }
            setOnClickListener { onClick() }
        }
    }

    private fun updateNavButtonsStyle() {
        val header = (statusText.parent as? LinearLayout)?.getChildAt(0) as? LinearLayout ?: return
        for (i in 0 until header.childCount) {
            val child = header.getChildAt(i) as? Button ?: continue
            val matchingKey = tabButtons.entries.firstOrNull { it.value == child }?.key
            val isFocused = child.hasFocus()
            val isSelected = matchingKey != null && matchingKey == currentTab

            child.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(18f).toFloat()
                when {
                    isFocused -> {
                        setColor(Color.parseColor("#C62828"))
                        setStroke(dp(2f), Color.WHITE)
                    }
                    isSelected -> {
                        setColor(Color.parseColor("#1E9E25"))
                        setStroke(dp(1.5f), Color.parseColor("#66BB6A"))
                    }
                    else -> {
                        setColor(Color.parseColor("#1C1E24"))
                        setStroke(dp(1f), Color.parseColor("#2E323B"))
                    }
                }
            }
        }
    }

    private fun loadMatchesFromWeb() {
        val url = getBaseUrl()
        NetworkClient.currentReferer = url
        statusText.text = "Đang tải dữ liệu trận đấu từ $url ..."
        allMatches.clear()
        displayedMatches.clear()
        adapter.notifyDataSetChanged()
        hiddenWebView.loadUrl(url)
    }

    private fun extractMatchesFromDom() {
        hiddenWebView.evaluateJavascript(extractScript) { rawResult ->
            if (rawResult.isNullOrBlank() || rawResult == "null") return@evaluateJavascript
            try {
                val jsonStr = JSONTokener(rawResult).nextValue() as? String ?: return@evaluateJavascript
                val arr = JSONArray(jsonStr)
                val parsed = mutableListOf<MatchCardData>()

                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    parsed.add(
                        MatchCardData(
                            leagueName = o.optString("leagueName", "BÓNG ĐÁ"),
                            leagueLogo = o.optString("leagueLogo", ""),
                            statusText = o.optString("statusText", ""),
                            kickoffTime = o.optString("kickoffTime", ""),
                            homeName = o.optString("homeName", ""),
                            homeLogo = o.optString("homeLogo", ""),
                            awayName = o.optString("awayName", ""),
                            awayLogo = o.optString("awayLogo", ""),
                            homeScore = o.optString("homeScore", ""),
                            awayScore = o.optString("awayScore", ""),
                            hasScore = o.optBoolean("hasScore", false),
                            htScore = o.optString("htScore", ""),
                            corners = o.optString("corners", ""),
                            yellowCards = o.optString("yellowCards", ""),
                            blvName = o.optString("blvName", ""),
                            blvAvatar = o.optString("blvAvatar", ""),
                            blvExtra = o.optString("blvExtra", ""),
                            odds1 = o.optString("odds1", ""),
                            odds2 = o.optString("odds2", ""),
                            odds3 = o.optString("odds3", ""),
                            isLive = o.optBoolean("isLive", false),
                            category = o.optString("category", "UPCOMING"),
                            url = o.optString("url", "")
                        )
                    )
                }

                if (parsed.isNotEmpty()) {
                    allMatches.clear()
                    allMatches.addAll(parsed)

                    val liveCount = allMatches.count { it.isLive }
                    val upcomingCount = allMatches.count { !it.isLive }
                    tabButtons["LIVE"]?.text = "Đang diễn ra ($liveCount)"
                    tabButtons["UPCOMING"]?.text = "Sắp diễn ra ($upcomingCount)"
                    tabButtons["SCHEDULE"]?.text = "Lịch trình (${allMatches.size})"

                    selectTab(currentTab)
                } else {
                    statusText.text = "Chưa lấy được danh sách trận đấu từ ${getBaseUrl()} — hãy bấm Tải lại hoặc Đổi tên miền nếu nhà mạng chặn."
                }
            } catch (e: Exception) {
                statusText.text = "Lỗi phân tích dữ liệu trận đấu: ${e.message}"
            }
        }
    }

    private fun selectTab(tab: String) {
        currentTab = tab
        updateNavButtonsStyle()
        displayedMatches.clear()

        when (tab) {
            "LIVE" -> {
                val liveList = allMatches.filter { it.isLive }
                if (liveList.isNotEmpty()) {
                    displayedMatches.addAll(liveList)
                    statusText.text = "Đang trực tiếp: ${liveList.size} trận đấu"
                } else if (allMatches.isNotEmpty()) {
                    displayedMatches.addAll(allMatches)
                    statusText.text = "Hiện chưa có trận đang đá trực tiếp — hiển thị ${allMatches.size} trận trong lịch"
                }
            }
            "UPCOMING" -> {
                val upcomingList = allMatches.filter { !it.isLive }
                displayedMatches.addAll(if (upcomingList.isNotEmpty()) upcomingList else allMatches)
                statusText.text = "Sắp diễn ra: ${displayedMatches.size} trận đấu"
            }
            else -> {
                displayedMatches.addAll(allMatches)
                statusText.text = "Lịch trình tổng hợp: ${displayedMatches.size} trận đấu"
            }
        }
        adapter.notifyDataSetChanged()
    }

    inner class MatchCardAdapter(
        private val items: List<MatchCardData>,
        private val onSelect: (MatchCardData) -> Unit
    ) : RecyclerView.Adapter<MatchCardAdapter.CardVH>() {

        inner class CardVH(view: View) : RecyclerView.ViewHolder(view) {
            val cardRoot: FrameLayout = view.findViewById(R.id.cardRoot)
            val tvStatusRibbon: TrapezoidRibbonView = view.findViewById(R.id.tvStatusRibbon)
            val ivLeagueLogo: ImageView = view.findViewById(R.id.ivLeagueLogo)
            val tvLeagueName: TextView = view.findViewById(R.id.tvLeagueName)
            val tvKickoffTime: TextView = view.findViewById(R.id.tvKickoffTime)

            val tvHomeName: TextView = view.findViewById(R.id.tvHomeName)
            val ivHomeLogo: ImageView = view.findViewById(R.id.ivHomeLogo)
            val scoreCapsule: LinearLayout = view.findViewById(R.id.scoreCapsule)
            val tvHomeScore: TextView = view.findViewById(R.id.tvHomeScore)
            val tvScoreSep: TextView = view.findViewById(R.id.tvScoreSep)
            val tvAwayScore: TextView = view.findViewById(R.id.tvAwayScore)
            val ivAwayLogo: ImageView = view.findViewById(R.id.ivAwayLogo)
            val tvAwayName: TextView = view.findViewById(R.id.tvAwayName)

            val layoutStats: LinearLayout = view.findViewById(R.id.layoutStats)
            val tvHtLabel: TextView = view.findViewById(R.id.tvHtLabel)
            val tvHtScore: TextView = view.findViewById(R.id.tvHtScore)
            val sepStat1: View = view.findViewById(R.id.sepStat1)
            val ivCornerIcon: ImageView = view.findViewById(R.id.ivCornerIcon)
            val tvCorners: TextView = view.findViewById(R.id.tvCorners)
            val sepStat2: View = view.findViewById(R.id.sepStat2)
            val ivYellowIcon: ImageView = view.findViewById(R.id.ivYellowIcon)
            val tvYellowCards: TextView = view.findViewById(R.id.tvYellowCards)

            val blvAvatarRing: FrameLayout = view.findViewById(R.id.blvAvatarRing)
            val ivBlvAvatar: ImageView = view.findViewById(R.id.ivBlvAvatar)
            val tvBlvName: TextView = view.findViewById(R.id.tvBlvName)
            val sepBlvExtra: View = view.findViewById(R.id.sepBlvExtra)
            val ivBlvHeadphone: ImageView = view.findViewById(R.id.ivBlvHeadphone)
            val tvBlvExtra: TextView = view.findViewById(R.id.tvBlvExtra)

            val layoutOdds: LinearLayout = view.findViewById(R.id.layoutOdds)
            val tvOdds1: TextView = view.findViewById(R.id.tvOdds1)
            val tvOdds2: TextView = view.findViewById(R.id.tvOdds2)
            val tvOdds3: TextView = view.findViewById(R.id.tvOdds3)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CardVH {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_match_card, parent, false)
            val holder = CardVH(view)

            holder.tvKickoffTime.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(12f).toFloat()
                setColor(Color.parseColor("#141916"))
                setStroke(dp(1f), Color.parseColor("#1E7E34"))
            }

            holder.scoreCapsule.background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#1C57E3"), Color.parseColor("#0D2F8B"))
            ).apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(16f).toFloat()
                setStroke(dp(1f), Color.parseColor("#2F6BFF"))
            }

            holder.blvAvatarRing.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#252830"))
                setStroke(dp(1.5f), Color.parseColor("#FF6D00"))
            }

            applyCardBorder(holder.cardRoot, false)

            holder.cardRoot.setOnFocusChangeListener { v, hasFocus ->
                (v as? FrameLayout)?.let { applyCardBorder(it, hasFocus) }
                v.scaleX = if (hasFocus) 1.018f else 1.0f
                v.scaleY = if (hasFocus) 1.018f else 1.0f
                v.elevation = if (hasFocus) dp(8f).toFloat() else 0f
            }

            return holder
        }

        private fun applyCardBorder(card: FrameLayout, focused: Boolean) {
            card.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(12f).toFloat()
                if (focused) {
                    setColor(Color.parseColor("#1D1F24"))
                    setStroke(dp(2f), Color.parseColor("#E53935"))
                } else {
                    setColor(Color.parseColor("#18191C"))
                    setStroke(dp(1f), Color.parseColor("#24262C"))
                }
            }
        }

        private fun buildWinningScoreCircle(): GradientDrawable {
            return GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#D500F9"), Color.parseColor("#651FFF"))
            ).apply {
                shape = GradientDrawable.OVAL
            }
        }

        override fun onBindViewHolder(holder: CardVH, position: Int) {
            val item = items[position]

            holder.tvLeagueName.text = item.leagueName
            if (item.leagueLogo.isNotBlank()) {
                holder.ivLeagueLogo.load(item.leagueLogo) {
                    placeholder(R.drawable.ic_league_placeholder)
                    error(R.drawable.ic_league_placeholder)
                }
            } else {
                holder.ivLeagueLogo.setImageResource(R.drawable.ic_league_placeholder)
            }

            holder.tvStatusRibbon.setLiveRibbon(item.isLive, item.statusText)

            if (item.kickoffTime.isNotBlank()) {
                holder.tvKickoffTime.visibility = View.VISIBLE
                holder.tvKickoffTime.text = item.kickoffTime
            } else {
                holder.tvKickoffTime.visibility = View.INVISIBLE
            }

            holder.tvHomeName.text = item.homeName
            holder.tvAwayName.text = item.awayName

            if (item.homeLogo.isNotBlank()) {
                holder.ivHomeLogo.load(item.homeLogo) {
                    placeholder(R.drawable.ic_club_placeholder)
                    error(R.drawable.ic_club_placeholder)
                }
            } else {
                holder.ivHomeLogo.setImageResource(R.drawable.ic_club_placeholder)
            }

            if (item.awayLogo.isNotBlank()) {
                holder.ivAwayLogo.load(item.awayLogo) {
                    placeholder(R.drawable.ic_club_placeholder)
                    error(R.drawable.ic_club_placeholder)
                }
            } else {
                holder.ivAwayLogo.setImageResource(R.drawable.ic_club_placeholder)
            }

            if (item.hasScore || item.isLive) {
                val hs = item.homeScore.ifBlank { "0" }
                val ascore = item.awayScore.ifBlank { "0" }
                holder.tvHomeScore.visibility = View.VISIBLE
                holder.tvAwayScore.visibility = View.VISIBLE
                holder.tvHomeScore.text = hs
                holder.tvAwayScore.text = ascore
                holder.tvScoreSep.text = ":"

                val hInt = hs.toIntOrNull() ?: 0
                val aInt = ascore.toIntOrNull() ?: 0
                holder.tvHomeScore.background = if (hInt > aInt) buildWinningScoreCircle() else null
                holder.tvAwayScore.background = if (aInt > hInt) buildWinningScoreCircle() else null
            } else {
                holder.tvHomeScore.visibility = View.GONE
                holder.tvAwayScore.visibility = View.GONE
                holder.tvScoreSep.text = "VS"
            }

            val hasAnyStats = item.htScore.isNotBlank() || item.corners.isNotBlank() || item.yellowCards.isNotBlank()
            if (hasAnyStats) {
                holder.layoutStats.visibility = View.VISIBLE

                val showHt = item.htScore.isNotBlank()
                holder.tvHtLabel.visibility = if (showHt) View.VISIBLE else View.GONE
                holder.tvHtScore.visibility = if (showHt) View.VISIBLE else View.GONE
                holder.tvHtScore.text = item.htScore

                val showCorners = item.corners.isNotBlank()
                holder.sepStat1.visibility = if (showHt && showCorners) View.VISIBLE else View.GONE
                holder.ivCornerIcon.visibility = if (showCorners) View.VISIBLE else View.GONE
                holder.tvCorners.visibility = if (showCorners) View.VISIBLE else View.GONE
                holder.tvCorners.text = item.corners

                val showYellow = item.yellowCards.isNotBlank()
                holder.sepStat2.visibility = if ((showHt || showCorners) && showYellow) View.VISIBLE else View.GONE
                holder.ivYellowIcon.visibility = if (showYellow) View.VISIBLE else View.GONE
                holder.tvYellowCards.visibility = if (showYellow) View.VISIBLE else View.GONE
                holder.tvYellowCards.text = item.yellowCards
            } else {
                holder.layoutStats.visibility = View.INVISIBLE
            }

            holder.tvBlvName.text = item.blvName.ifBlank { "BLV XOILAC" }
            if (item.blvAvatar.isNotBlank()) {
                holder.ivBlvAvatar.load(item.blvAvatar) {
                    transformations(CircleCropTransformation())
                    placeholder(R.drawable.ic_avatar_placeholder)
                    error(R.drawable.ic_avatar_placeholder)
                }
            } else {
                holder.ivBlvAvatar.setImageResource(R.drawable.ic_avatar_placeholder)
            }

            if (item.blvExtra.isNotBlank()) {
                holder.sepBlvExtra.visibility = View.VISIBLE
                holder.ivBlvHeadphone.visibility = View.VISIBLE
                holder.tvBlvExtra.visibility = View.VISIBLE
                holder.tvBlvExtra.text = "${item.blvExtra} ▸"
            } else {
                holder.sepBlvExtra.visibility = View.GONE
                holder.ivBlvHeadphone.visibility = View.GONE
                holder.tvBlvExtra.visibility = View.GONE
            }

            if (item.odds1.isNotBlank() && item.odds2.isNotBlank() && item.odds3.isNotBlank()) {
                holder.layoutOdds.visibility = View.VISIBLE
                holder.tvOdds1.text = item.odds1
                holder.tvOdds2.text = item.odds2
                holder.tvOdds3.text = item.odds3
            } else {
                holder.layoutOdds.visibility = View.GONE
            }

            holder.cardRoot.setOnClickListener { onSelect(item) }
        }

        override fun getItemCount(): Int = items.size
    }

    override fun onDestroy() {
        hiddenWebView.destroy()
        super.onDestroy()
    }
}
