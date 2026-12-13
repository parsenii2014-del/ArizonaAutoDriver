package com.memostore.arizonaautodriver

import android.app.Activity
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*

class MainActivity : Activity() {
    private val bg = Color.rgb(12, 9, 21)
    private val panel = Color.rgb(27, 21, 42)
    private val panel2 = Color.rgb(39, 30, 58)
    private val purple = Color.rgb(145, 87, 255)
    private val muted = Color.rgb(164, 155, 184)
    private lateinit var body: LinearLayout
    private lateinit var accessStatus: TextView
    private var selectedTab = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = 0

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
        }
        val scroll = ScrollView(this).apply { isFillViewport = true }
        body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(28))
        }
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(bottomNavigation())
        setContentView(root)
        showTab(0)
    }

    override fun onResume() {
        super.onResume()
        if (::accessStatus.isInitialized && selectedTab == 2) refreshAccessStatus()
    }

    private fun showTab(tab: Int) {
        selectedTab = tab
        body.removeAllViews()
        when (tab) {
            0 -> buildHome()
            1 -> buildRoutes()
            else -> buildSettings()
        }
    }

    private fun buildHome() {
        body.addView(header())
        space(body, 24)
        body.addView(text("ПАНЕЛЬ УПРАВЛЕНИЯ", 11f, muted, true))
        space(body, 10)

        val hero = card(22).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(67, 39, 111), Color.rgb(35, 24, 56), Color.rgb(27, 21, 42))
            ).apply { cornerRadius = dp(22).toFloat() }
        }
        hero.addView(text("ТВОИ ДЕЙСТВИЯ —\nПО ОДНОМУ НАЖАТИЮ", 22f, Color.WHITE, true))
        space(hero, 8)
        hero.addView(text("Создавай игровые маршруты и управляй их запуском из одного места.", 14f, Color.rgb(220, 211, 239), false))
        space(hero, 18)
        val badge = text("●  ПРИЛОЖЕНИЕ ЗАПУЩЕНО", 11f, Color.rgb(157, 244, 194), true)
        hero.addView(badge)
        body.addView(hero)

        space(body, 18)
        sectionTitle(body, "ЗАПИСЬ ДЕМО", "01")
        val recordCard = card()
        recordCard.addView(text("СОЗДАНИЕ МАРШРУТА", 15f, Color.WHITE, true))
        space(recordCard, 5)
        recordCard.addView(text("Запись игровых действий будет подключена следующим этапом.", 13f, muted, false))
        space(recordCard, 14)
        val record = actionButton("●   НАЧАТЬ ЗАПИСЬ", purple, 54)
        record.setOnClickListener { infoDialog("Запись демо", "Экран и кнопка уже подготовлены. Механизм захвата действий будет добавлен следующим этапом.") }
        recordCard.addView(record, fullWidth())
        space(recordCard, 8)
        val stop = actionButton("■   ОСТАНОВИТЬ", panel2, 48)
        stop.setOnClickListener { toast("Сейчас нет активной записи") }
        recordCard.addView(stop, fullWidth())
        body.addView(recordCard)

        space(body, 18)
        sectionTitle(body, "ВОСПРОИЗВЕДЕНИЕ", "02")
        val playCard = card()
        playCard.addView(text("УПРАВЛЕНИЕ МАРШРУТОМ", 15f, Color.WHITE, true))
        space(playCard, 13)
        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val play = actionButton("▶  ПОВТОР", purple, 52)
        play.setOnClickListener { toast("Сначала создай и сохрани маршрут") }
        val pause = actionButton("Ⅱ  ПАУЗА", panel2, 52)
        pause.setOnClickListener { toast("Нет активного воспроизведения") }
        controls.addView(play, LinearLayout.LayoutParams(0, dp(52), 1f).apply { marginEnd = dp(6) })
        controls.addView(pause, LinearLayout.LayoutParams(0, dp(52), 1f).apply { marginStart = dp(6) })
        playCard.addView(controls)
        space(playCard, 8)
        val loop = CheckBox(this).apply {
            text = "Повторять маршрут по кругу"
            textSize = 13f
            setTextColor(Color.WHITE)
            buttonTintList = android.content.res.ColorStateList.valueOf(purple)
            isEnabled = false
            alpha = .75f
        }
        playCard.addView(loop)
        body.addView(playCard)

        space(body, 18)
        sectionTitle(body, "БЫСТРЫЙ ДОСТУП", "03")
        val quick = card()
        val routes = actionButton("▤   МОИ МАРШРУТЫ", panel2, 50)
        routes.setOnClickListener { showTab(1) }
        quick.addView(routes, fullWidth())
        space(quick, 9)
        val settings = actionButton("⚙   НАСТРОЙКИ ПРИЛОЖЕНИЯ", panel2, 50)
        settings.setOnClickListener { showTab(2) }
        quick.addView(settings, fullWidth())
        body.addView(quick)
        space(body, 14)
        body.addView(text("Версия 0.2.0 • Arizona AutoDriver", 11f, muted, false).apply { gravity = Gravity.CENTER })
    }

    private fun buildRoutes() {
        body.addView(header())
        space(body, 26)
        body.addView(text("БИБЛИОТЕКА", 11f, muted, true))
        space(body, 5)
        body.addView(text("Мои маршруты", 27f, Color.WHITE, true))
        space(body, 7)
        body.addView(text("Здесь будут храниться созданные демо, чтобы ты мог быстро запускать их снова.", 14f, muted, false))
        space(body, 20)

        val count = card()
        val line = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        line.addView(text("СОХРАНЁННЫЕ МАРШРУТЫ", 12f, muted, true), LinearLayout.LayoutParams(0, -2, 1f))
        line.addView(text("0 / 0", 13f, Color.WHITE, true))
        count.addView(line)
        space(count, 18)
        val empty = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(26), dp(10), dp(26))
        }
        val symbol = text("◎", 48f, purple, true).apply { gravity = Gravity.CENTER }
        empty.addView(symbol)
        space(empty, 8)
        empty.addView(text("Пока здесь пусто", 17f, Color.WHITE, true).apply { gravity = Gravity.CENTER })
        space(empty, 6)
        empty.addView(text("Записанные маршруты появятся в этом списке.", 13f, muted, false).apply { gravity = Gravity.CENTER })
        count.addView(empty)
        body.addView(count)
        space(body, 16)
        val create = actionButton("+   СОЗДАТЬ ДЕМО", purple, 54)
        create.setOnClickListener { showTab(0) }
        body.addView(create, fullWidth())
    }

    private fun buildSettings() {
        body.addView(header())
        space(body, 26)
        body.addView(text("ПРИЛОЖЕНИЕ", 11f, muted, true))
        space(body, 5)
        body.addView(text("Настройки", 27f, Color.WHITE, true))
        space(body, 18)

        val access = card()
        access.addView(text("СПЕЦИАЛЬНЫЙ ДОСТУП", 12f, muted, true))
        space(access, 10)
        accessStatus = text("", 14f, Color.WHITE, false)
        access.addView(accessStatus)
        space(access, 13)
        val accessButton = actionButton("ОТКРЫТЬ НАСТРОЙККИ ДОСТУПА", purple, 52)
        accessButton.setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        access.addView(accessButton, fullWidth())
        body.addView(access)
        refreshAccessStatus()

        space(body, 14)
        val about = card()
        about.addView(text("О ПРОЕКТЕ", 12f, muted, true))
        space(about, 10)
        about.addView(text("Arizona AutoDriver", 18f, Color.WHITE, true))
        space(about, 5)
        about.addView(text("Версия 0.2.0 (Beta)\nПриложение для создания и повторения игровых маршрутов.\n\nСейчас готовится интерфейс. Функции записи и воспроизведения будут добавлены отдельно.", 13f, muted, false))
        body.addView(about)
        space(body, 14)
        val safety = card()
        safety.addView(text("ВАЖНО", 12f, Color.rgb(255, 199, 110), true))
        space(safety, 7)
        safety.addView(text("Используй автоматизацию с учётом правил игры. Приложение не обходит защиту и античит.", 13f, Color.WHITE, false))
        body.addView(safety)
    }

    private fun refreshAccessStatus() {
        val enabled = try {
            val expected = ComponentName(this, DriverAccessibilityService::class.java).flattenToString()
            Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
                ?.contains(expected, ignoreCase = true) == true
        } catch (_: Exception) { false }
        accessStatus.text = if (enabled) "●  Сервис доступен" else "○  Сервис пока выключен"
        accessStatus.setTextColor(if (enabled) Color.rgb(118, 231, 170) else Color.rgb(255, 196, 115))
    }

    private fun header(): View {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val name = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        name.addView(text("ARIZONA", 22f, Color.WHITE, true))
        name.addView(text("AUTO DRIVER", 12f, muted, true))
        row.addView(name, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(text("BETA 0.2", 11f, Color.WHITE, true).apply {
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = shape(purple, 30)
        })
        return row
    }

    private fun bottomNavigation(): View {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = shape(Color.rgb(22, 17, 34), 18)
        }
        val labels = listOf("⌂\nГлавная", "▤\nМаршруты", "⚙\nНастройки")
        labels.forEachIndexed { index, label ->
            val item = TextView(this).apply {
                text = label
                gravity = Gravity.CENTER
                textSize = 11f
                setLineSpacing(dp(2).toFloat(), 1f)
                setPadding(dp(4), dp(8), dp(4), dp(8))
                setTextColor(if (selectedTab == index) Color.WHITE else muted)
                background = if (selectedTab == index) shape(Color.rgb(64, 43, 96), 14) else null
                setOnClickListener { showTab(index); updateNavigation(bar, labels) }
            }
            bar.addView(item, LinearLayout.LayoutParams(0, dp(54), 1f).apply {
                marginStart = dp(4); marginEnd = dp(4)
            })
        }
        return bar
    }

    private fun updateNavigation(bar: LinearLayout, labels: List<String>) {
        bar.removeAllViews()
        labels.forEachIndexed { index, label ->
            val item = TextView(this).apply {
                text = label; gravity = Gravity.CENTER; textSize = 11f
                setLineSpacing(dp(2).toFloat(), 1f)
                setPadding(dp(4), dp(8), dp(4), dp(8))
                setTextColor(if (selectedTab == index) Color.WHITE else muted)
                background = if (selectedTab == index) shape(Color.rgb(64, 43, 96), 14) else null
                setOnClickListener { showTab(index); updateNavigation(bar, labels) }
            }
            bar.addView(item, LinearLayout.LayoutParams(0, dp(54), 1f).apply {
                marginStart = dp(4); marginEnd = dp(4)
            })
        }
    }

    private fun sectionTitle(parent: LinearLayout, title: String, number: String) {
        val row = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        row.addView(text(title, 11f, muted, true), LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(text(number, 11f, purple, true))
        parent.addView(row)
        space(parent, 9)
    }

    private fun card(radius: Int = 20) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(16), dp(16), dp(16))
        background = shape(panel, radius)
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
    }

    private fun actionButton(value: String, color: Int, height: Int) = Button(this).apply {
        text = value
        textSize = 12f
        isAllCaps = false
        setTextColor(Color.WHITE)
        background = shape(color, 15)
        stateListAnimator = null
        minHeight = dp(height)
        setPadding(dp(12), 0, dp(12), 0)
    }

    private fun shape(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun space(parent: LinearLayout, height: Int) {
        parent.addView(View(this), LinearLayout.LayoutParams(1, dp(height)))
    }

    private fun fullWidth() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52))
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun toast(value: String) = Toast.makeText(this, value, Toast.LENGTH_SHORT).show()

    private fun infoDialog(title: String, message: String) {
        AlertDialog.Builder(this).setTitle(title).setMessage(message)
            .setPositiveButton("Понятно", null).show()
    }
}
