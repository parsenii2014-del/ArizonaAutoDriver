package com.memostore.arizonaautodriver

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*

class MainActivity : Activity() {
    private val steps = mutableListOf<DriverAccessibilityService.Step>()
    private lateinit var listText: TextView
    private lateinit var xInput: EditText
    private lateinit var yInput: EditText
    private lateinit var holdInput: EditText
    private lateinit var delayInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(18, 12, 31)
        window.navigationBarColor = Color.rgb(18, 12, 31)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 28, 22, 24)
            setBackgroundColor(Color.rgb(18, 12, 31))
        }
        fun label(text: String, size: Float = 16f) = TextView(this).apply {
            this.text = text; textSize = size; setTextColor(Color.WHITE)
            setPadding(0, 8, 0, 8)
        }
        fun field(hint: String, value: String): EditText = EditText(this).apply {
            this.hint = hint; setSingleLine(true); setText(value)
            setHintTextColor(Color.LTGRAY); setTextColor(Color.WHITE)
            setPadding(12, 4, 12, 4)
            setBackgroundColor(Color.rgb(48, 36, 67))
        }
        fun button(text: String, action: () -> Unit) = Button(this).apply {
            this.text = text; setOnClickListener { action() }
        }
        root.addView(label("ARIZONA  /  AUTO DRIVER", 23f))
        root.addView(label("Маршрут из последовательности касаний", 14f))
        root.addView(button("1. Включить службу специальных возможностей") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        root.addView(label("Координаты экрана (в пикселях)"))
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        xInput = field("X", "500"); yInput = field("Y", "900")
        row.addView(xInput, LinearLayout.LayoutParams(0, 56, 1f))
        row.addView(yInput, LinearLayout.LayoutParams(0, 56, 1f))
        root.addView(row)
        val timing = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        holdInput = field("Удержание, мс", "100")
        delayInput = field("Пауза, мс", "500")
        timing.addView(holdInput, LinearLayout.LayoutParams(0, 56, 1f))
        timing.addView(delayInput, LinearLayout.LayoutParams(0, 56, 1f))
        root.addView(timing)
        root.addView(button("＋ Добавить касание") { addStep() })
        root.addView(label("Шаги маршрута"))
        listText = label("Пока нет шагов", 14f)
        root.addView(ScrollView(this).apply { addView(listText) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(button("▶ Запустить маршрут") {
            if (steps.isEmpty()) toast("Сначала добавь хотя бы одно касание")
            else if (DriverAccessibilityService.instance == null) toast("Сначала включи службу выше")
            else DriverAccessibilityService.instance?.play(steps.toList())
        })
        root.addView(button("■ Стоп") { DriverAccessibilityService.instance?.stopPlayback() })
        root.addView(button("Очистить маршрут") { steps.clear(); refresh() })
        root.addView(label("Важно: приложение не записывает касания внутри игры автоматически. Добавляй координаты вручную. Проверь маршрут сначала вне важных игровых действий.", 12f))
        setContentView(root)
    }

    private fun addStep() {
        val x = xInput.text.toString().toIntOrNull()
        val y = yInput.text.toString().toIntOrNull()
        val hold = holdInput.text.toString().toLongOrNull()
        val delay = delayInput.text.toString().toLongOrNull()
        if (x == null || y == null || hold == null || delay == null || x < 0 || y < 0 || hold < 1 || delay < 0) {
            toast("Проверь координаты и время"); return
        }
        steps.add(DriverAccessibilityService.Step(x, y, hold.coerceAtMost(10000), delay.coerceAtMost(60000)))
        refresh()
    }
    private fun refresh() {
        listText.text = if (steps.isEmpty()) "Пока нет шагов" else steps.mapIndexed { i, s ->
            "${i + 1}. X=${s.x}, Y=${s.y} · удержание ${s.holdMs} мс · пауза ${s.delayMs} мс"
        }.joinToString("\n")
    }
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
}
