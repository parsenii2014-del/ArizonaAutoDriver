package com.memostore.arizonaautodriver

import android.app.Activity
import android.app.AlertDialog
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
    private val bg = Color.rgb(13, 10, 23)
    private val panel = Color.rgb(28, 22, 43)
    private val purple = Color.rgb(145, 87, 255)
    private val muted = Color.rgb(169, 160, 190)
    private lateinit var status: TextView
    private lateinit var routeInfo: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(28))
        }
        scroll.addView(content)
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val brand = TextView(this).apply {
            text = "ARIZONA\nAUTO DRIVER"; textSize = 23f; setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD); letterSpacing = .04f
        }
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        val version = TextView(this).apply {
            text = "BETA  0.2"; textSize = 11f; setTextColor(Color.WHITE)
            setPadding(dp(12), dp(7), dp(12), dp(7)); background = shape(purple, 30)
        }
        header.addView(version)
        content.addView(header)
        addSpace(content, 8)
        content.addView(text("АВТОМАТИЗАЦИЯ МАРШРУТОВ", 11f, muted, true))
        addSpace(content, 22)

        val statusCard = card()
        status = text("●  ГОТОВО К РАБОТЕ", 13f, Color.rgb(118, 231, 170), true)
        statusCard.addView(status)
        addSpace(statusCard, 7)
        statusCard.addView(text("Создай демо маршрута и запускай повторение.", 14f, Color.WHITE, false))
        content.addView(statusCard)
        addSpace(content, 16)

        val recordCard = card()
        recordCard.addView(text("ЗАПИСЬ ДЕМО", 12f, muted, true))
        addSpace(recordCard, 12)
        val record = actionButton("●   НАЧАТЬ ЗАПИСЬ", purple)
        record.setOnClickListener {
            AlertDialog.Builder(this).setTitle("Запись демо")
                .setMessage("Интерфейс записи готовится. На следующем этапе подключим реальный захват действий в Arizona. Сейчас запись ещё не работает.")
                .setPositiveButton("Понятно", null).show()
        }
        recordCard.addView(record, match())
        addSpace(recordCard, 9)
        val stop = actionButton("■   ОСТАНОВИТЬ", Color.rgb(65, 54, 78))
        stop.setOnClickListener { toast("Сейчас нет активной записи или воспроизведения") }
        recordCard.addView(stop, match())
        content.addView(recordCard)
        addSpace(content, 16)

        val playback = card()
        playback.addView(text("ВОСПРОИЗВЕДЕНИЕ", 12f, muted, true))
        addSpace(playback, 12)
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val play = actionButton("▶  ПОВТОР", purple)
        play.setOnClickListener { toast("Сначала нужно добавить работающую запись маршрута") }
        val pause = actionButton("Ⅱ  ПАУЗА", Color.rgb(65, 54, 78))
        pause.setOnClickListener { toast("Нет активного маршрута") }
        row.addView(play, LinearLayout.LayoutParams(0, dp(52), 1f).apply { marginEnd = dp(7) })
        row.addView(pause, LinearLayout.LayoutParams(0, dp(52), 1f).apply { marginStart = dp(7) })
        playback.addView(row)
        addSpace(playback, 10)
        val loop = CheckBox(this).apply {
            text = "Повторять маршрут по кругу"
            setTextColor(Color.WHITE); buttonTintList = android.content.res.ColorStateList.valueOf(purple)
            textSize = 14f
        }
        playback.addView(loop)
        content.addView(playback)
        addSpace(content, 16)

        val routes = card()
        val routesHeader = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        routesHeader.addView(text("МОИ МАРШРУТЫ", 12f, muted, true), LinearLayout.LayoutParams(0, -2, 1f))
        routesHeader.addView(text("0 сохранено", 12f, muted, false))
        routes.addView(routesHeader)
        addSpace(routes, 13)
        routeInfo = text("Пока нет сохранённых демо\nЗаписанные маршруты появятся здесь.", 14f, Color.WHITE, false)
        routeInfo.gravity = Gravity.CENTER
        routeInfo.setPadding(0, dp(22), 0, dp(22))
        routes.addView(routeInfo)
        content.addView(routes)
        addSpace(content, 16)

        val settings = actionButton("⚙   НАСТРОЙКА ДОСТУПА", Color.rgb(45, 35, 62))
        settings.setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        content.addView(settings, match())
        addSpace(content, 12)
        val note = text("ЭТАП 1 · Интерфейс приложения\nЭТАП 2 · Реальная запись и сохранение действий\nЭТАП 3 · Повторение, пауза и циклы", 11f, muted, false)
        note.setLineSpacing(dp(4).toFloat(), 1f)
        content.addView(note)

        setContentView(page)
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(16), dp(16), dp(16))
        background = shape(panel, 22)
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean) = TextView(this).apply {
        text = value; textSize = size; setTextColor(color)
        if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
    }

    private fun actionButton(value: String, color: Int) = Button(this).apply {
        text = value; textSize = 13f; isAllCaps = false
        setTextColor(Color.WHITE); background = shape(color, 15)
        stateListAnimator = null
    }

    private fun shape(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
    }

    private fun addSpace(parent: LinearLayout, height: Int) {
        parent.addView(View(this), LinearLayout.LayoutParams(1, dp(height)))
    }

    private fun match() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52))
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun toast(value: String) = Toast.makeText(this, value, Toast.LENGTH_SHORT).show()
}