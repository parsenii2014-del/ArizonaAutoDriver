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
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {
    data class SavedRoute(val id: Long, var name: String, var steps: List<DriverAccessibilityService.Step>)

    private val bg = Color.rgb(12, 9, 21)
    private val panel = Color.rgb(28, 22, 43)
    private val purple = Color.rgb(145, 87, 255)
    private val muted = Color.rgb(164, 155, 184)
    private val prefs by lazy { getSharedPreferences("routes_store", MODE_PRIVATE) }
    private lateinit var body: LinearLayout
    private lateinit var nav: LinearLayout
    private var tab = 0
    private var routes = mutableListOf<SavedRoute>()
    private var loopEnabled = false
    private var recording = false
    private var selectedRoute: Long? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        loadRoutes()

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bg) }
        val scroll = ScrollView(this).apply { isFillViewport = true }
        body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(22), dp(20), dp(24)) }
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        nav = buildNavigation()
        root.addView(nav)
        setContentView(root)
        showTab(0)
    }

    override fun onResume() {
        super.onResume()
        if (::body.isInitialized) {
            recording = DriverAccessibilityService.instance?.isRecording() == true
            loadRoutes()
            showTab(tab)
        }
    }

    @Deprecated("Deprecated in Android API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 701 && resultCode == RESULT_OK && data?.data != null) importRoute(data.data!!)
    }

    private fun showTab(value: Int) {
        tab = value
        body.removeAllViews()
        when (tab) { 0 -> home(); 1 -> routeLibrary(); else -> settings() }
        refreshNavigation()
    }

    private fun home() {
        body.addView(header())
        space(body, 22)
        body.addView(text("ПАНЕЛЬ УПРАВЛЕНИЯ", 11f, muted, true))
        space(body, 9)
        val hero = card().apply {
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(75, 42, 123), Color.rgb(35, 24, 56), Color.rgb(28, 22, 43)))
                .apply { cornerRadius = dp(22).toFloat() }
        }
        hero.addView(text("ARIZONA\nAUTO DRIVER", 25f, Color.WHITE, true))
        space(hero, 8)
        hero.addView(text("Записывай касания и движения пальца, сохраняй и повторяй их в маршрутах.", 14f, Color.rgb(224, 216, 240), false))
        space(hero, 14)
        hero.addView(text(if (recording) "●  ИДЁТ ЗАПИСЬ СОБЫТИЙ" else "●  ГОТОВО К РАБОТЕ", 11f,
            if (recording) Color.rgb(255, 190, 100) else Color.rgb(153, 240, 190), true))
        body.addView(hero)

        space(body, 18)
        section(body, "ЗАПИСЬ ДЕМО", "01")
        val recordCard = card()
        recordCard.addView(text("СОЗДАТЬ НОВЫЙ МАРШРУТ", 14f, Color.WHITE, true))
        space(recordCard, 6)
        recordCard.addView(text("Запись захватывает касания и свайпы через системный контроллер Android. Жесты передаются обратно в игру после захвата; во время записи управление может ощущаться с небольшой задержкой.", 13f, muted, false))
        space(recordCard, 13)
        val start = action(if (recording) "●  ЗАПИСЬ УЖЕ ИДЁТ" else "●  НАЧАТЬ ЗАПИСЬ", purple, 54)
        start.isEnabled = !recording
        start.setOnClickListener { beginRecording() }
        recordCard.addView(start, full())
        space(recordCard, 8)
        val stop = action("■  ОСТАНОВИТЬ И СОХРАНИТЬ", Color.rgb(73, 55, 91), 50)
        stop.isEnabled = recording
        stop.alpha = if (recording) 1f else .55f
        stop.setOnClickListener { finishRecording() }
        recordCard.addView(stop, full())
        body.addView(recordCard)

        space(body, 18)
        section(body, "ВОСПРОИЗВЕДЕНИЕ", "02")
        val playback = card()
        playback.addView(text("ВЫБРАННЫЙ МАРШРУТ", 12f, muted, true))
        space(playback, 7)
        val chosen = routes.firstOrNull { it.id == selectedRoute } ?: routes.firstOrNull()
        playback.addView(text(chosen?.name ?: "Маршрут не выбран", 17f, Color.WHITE, true))
        space(playback, 12)
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val play = action("▶  ПОВТОР", purple, 50)
        play.setOnClickListener { playSelected() }
        val pause = action("Ⅱ  ПАУЗА", Color.rgb(73, 55, 91), 50)
        pause.setOnClickListener { pausePlayback() }
        row.addView(play, LinearLayout.LayoutParams(0, dp(50), 1f).apply { marginEnd = dp(5) })
        row.addView(pause, LinearLayout.LayoutParams(0, dp(50), 1f).apply { marginStart = dp(5) })
        playback.addView(row)
        space(playback, 8)
        val loop = CheckBox(this).apply {
            text = "Повторять маршрут по кругу"
            textSize = 13f
            setTextColor(Color.WHITE)
            buttonTintList = android.content.res.ColorStateList.valueOf(purple)
            isChecked = loopEnabled
            setOnCheckedChangeListener { _, checked ->
                loopEnabled = checked
                DriverAccessibilityService.instance?.setLoop(checked)
            }
        }
        playback.addView(loop)
        val stopPlay = action("■  ОСТАНОВИТЬ ВОСПРОИЗВЕДЕНИЕ", Color.rgb(55, 43, 69), 46)
        stopPlay.setOnClickListener { DriverAccessibilityService.instance?.stopPlayback(); toast("Воспроизведение остановлено") }
        space(playback, 8)
        playback.addView(stopPlay, full())
        body.addView(playback)

        space(body, 18)
        section(body, "МОИ МАРШРУТЫ", "03")
        val routesCard = card()
        routesCard.addView(text("${routes.size} сохранено", 14f, Color.WHITE, true))
        space(routesCard, 5)
        routesCard.addView(text(if (routes.isEmpty()) "Пока нет маршрутов. После записи они появятся здесь." else "Последний маршрут: ${routes.first().name}", 13f, muted, false))
        space(routesCard, 12)
        val open = action("ОТКРЫТЬ БИБЛИОТЕКУ", Color.rgb(62, 47, 81), 48)
        open.setOnClickListener { showTab(1) }
        routesCard.addView(open, full())
        body.addView(routesCard)
    }

    private fun beginRecording() {
        val service = DriverAccessibilityService.instance
        if (service == null) {
            AlertDialog.Builder(this).setTitle("Нужен специальный доступ")
                .setMessage("Сначала включи Arizona AutoDriver в настройках специальных возможностей. Затем вернись сюда и нажми «Начать запись».")
                .setPositiveButton("Открыть настройки") { _, _ -> startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                .setNegativeButton("Отмена", null).show()
            return
        }
        service.startRecording()
        recording = true
        toast("Запись событий началась. Вернись в игру, затем открой приложение и нажми «Остановить».")
        showTab(0)
    }

    private fun finishRecording() {
        val service = DriverAccessibilityService.instance
        if (service == null) { recording = false; showTab(0); return }
        val steps = service.stopRecording()
        recording = false
        if (steps.isEmpty()) {
            AlertDialog.Builder(this).setTitle("События не обнаружены")
                .setMessage("Android не передал приложению клики для записи. Игровые касания на поверхности игры могут быть недоступны через Accessibility. Маршрут не сохранён.")
                .setPositiveButton("Понятно", null).show()
            showTab(0)
            return
        }
        val route = SavedRoute(System.currentTimeMillis(), "Маршрут ${routes.size + 1}", steps)
        routes.add(0, route)
        selectedRoute = route.id
        saveRoutes()
        AlertDialog.Builder(this).setTitle("Маршрут сохранён")
            .setMessage("Записано событий: ${steps.size}. Маршрут добавлен в библиотеку.")
            .setPositiveButton("Отлично", null).show()
        showTab(0)
    }

    private fun playSelected() {
        val route = routes.firstOrNull { it.id == selectedRoute } ?: routes.firstOrNull()
        if (route == null) { toast("Сначала запиши маршрут"); return }
        val service = DriverAccessibilityService.instance
        if (service == null) {
            AlertDialog.Builder(this).setMessage("Включи специальный доступ Arizona AutoDriver в настройках.")
                .setPositiveButton("Настройки") { _, _ -> startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                .setNegativeButton("Отмена", null).show()
            return
        }
        service.play(route.steps, loopEnabled)
        toast("Запуск маршрута: ${route.name}")
    }

    private fun pausePlayback() {
        val service = DriverAccessibilityService.instance
        if (service == null || !service.isPlaying()) { toast("Нет активного воспроизведения"); return }
        if (service.isPaused()) { service.resumePlayback(); toast("Продолжено") }
        else { service.pausePlayback(); toast("Пауза") }
    }

    private fun routeLibrary() {
        body.addView(header())
        space(body, 24)
        body.addView(text("БИБЛИОТЕКА", 11f, muted, true))
        space(body, 5)
        body.addView(text("Мои маршруты", 27f, Color.WHITE, true))
        space(body, 7)
        body.addView(text("Сохранённые демо хранятся на этом устройстве.", 14f, muted, false))
        space(body, 12)
        val fileActions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val importButton = action("↓  ИМПОРТ", Color.rgb(65, 51, 84), 46)
        importButton.setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "application/json"
            }
            startActivityForResult(intent, 701)
        }
        val exportAll = action("↑  ЭКСПОРТ ВСЕХ", Color.rgb(65, 51, 84), 46)
        exportAll.setOnClickListener { exportAllRoutes() }
        fileActions.addView(importButton, LinearLayout.LayoutParams(0, dp(46), 1f).apply { marginEnd = dp(5) })
        fileActions.addView(exportAll, LinearLayout.LayoutParams(0, dp(46), 1f).apply { marginStart = dp(5) })
        body.addView(fileActions)
        space(body, 18)
        if (routes.isEmpty()) {
            val empty = card()
            empty.gravity = Gravity.CENTER
            empty.addView(text("◎", 44f, purple, true).apply { gravity = Gravity.CENTER })
            space(empty, 7)
            empty.addView(text("Пока здесь пусто", 17f, Color.WHITE, true).apply { gravity = Gravity.CENTER })
            space(empty, 5)
            empty.addView(text("Запиши демо на главной странице.", 13f, muted, false).apply { gravity = Gravity.CENTER })
            body.addView(empty)
        } else {
            routes.toList().forEach { route ->
                val item = card()
                val titleRow = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
                titleRow.addView(text(route.name, 16f, Color.WHITE, true), LinearLayout.LayoutParams(0, -2, 1f))
                titleRow.addView(text("${route.steps.size} событий", 11f, muted, false))
                item.addView(titleRow)
                space(item, 6)
                item.addView(text("Создан: ${java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date(route.id))}", 12f, muted, false))
                space(item, 12)
                val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                val select = action(if (selectedRoute == route.id) "ВЫБРАН" else "ВЫБРАТЬ", purple, 43)
                select.setOnClickListener { selectedRoute = route.id; showTab(1) }
                val rename = action("ИМЯ", Color.rgb(65, 51, 84), 43)
                rename.setOnClickListener { renameRoute(route) }
                val edit = action("ШАГИ", Color.rgb(65, 51, 84), 43)
                edit.setOnClickListener { editRouteSteps(route) }
                val export = action("ЭКСПОРТ", Color.rgb(65, 51, 84), 43)
                export.setOnClickListener { exportRoute(route) }
                val delete = action("УДАЛИТЬ", Color.rgb(91, 43, 57), 43)
                delete.setOnClickListener { deleteRoute(route) }
                actions.addView(select, LinearLayout.LayoutParams(0, dp(43), 1f).apply { marginEnd = dp(3) })
                actions.addView(rename, LinearLayout.LayoutParams(0, dp(43), .7f).apply { marginStart = dp(2); marginEnd = dp(2) })
                actions.addView(edit, LinearLayout.LayoutParams(0, dp(43), .7f).apply { marginStart = dp(2); marginEnd = dp(2) })
                actions.addView(export, LinearLayout.LayoutParams(0, dp(43), .85f).apply { marginStart = dp(2); marginEnd = dp(2) })
                actions.addView(delete, LinearLayout.LayoutParams(0, dp(43), .8f).apply { marginStart = dp(3) })
                item.addView(actions)
                space(body, 10)
                body.addView(item)
            }
        }
        space(body, 12)
        val back = action("+  НОВАЯ ЗАПИСЬ", purple, 52)
        back.setOnClickListener { showTab(0) }
        body.addView(back, full())
    }

    private fun editRouteSteps(route: SavedRoute) {
        data class EditorRow(val fields: List< EditText >)
        val current = route.steps.toMutableList()
        val editor = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(8), dp(14), dp(8)) }
        val rows = mutableListOf<EditorRow>()
        fun input(value: String, hintText: String): EditText = EditText(this).apply {
            setText(value); hint = hintText; textSize = 12f; setTextColor(Color.WHITE)
            setHintTextColor(muted)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_SIGNED
            setSingleLine(true)
        }
        fun capture() {
            val updated = rows.mapIndexed { index, row ->
                val old = current[index]
                val f = row.fields
                DriverAccessibilityService.Step(
                    f[0].text.toString().toIntOrNull() ?: old.x,
                    f[1].text.toString().toIntOrNull() ?: old.y,
                    (f[4].text.toString().toLongOrNull() ?: old.holdMs).coerceIn(40L, 10000L),
                    (f[5].text.toString().toLongOrNull() ?: old.delayMs).coerceIn(0L, 30000L),
                    f[2].text.toString().toIntOrNull(),
                    f[3].text.toString().toIntOrNull(),
                    old.points
                )
            }
            current.clear()
            current.addAll(updated)
        }
        fun render() {
            editor.removeAllViews()
            rows.clear()
            current.forEachIndexed { index, step ->
                val card = card()
                card.addView(text("ШАГ ${index + 1}  •  ${if (step.endX != null && step.endY != null) "СВАЙП" else "КАСАНИЕ"}", 12f, purple, true))
                space(card, 4)
                val f = listOf(
                    input(step.x.toString(), "X"),
                    input(step.y.toString(), "Y"),
                    input(step.endX?.toString() ?: "", "КОНЕЦ X"),
                    input(step.endY?.toString() ?: "", "КОНЕЦ Y"),
                    input(step.holdMs.toString(), "ДЛИТ. мс"),
                    input(step.delayMs.toString(), "ПАУЗА мс")
                )
                val first = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                val second = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                val third = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                first.addView(f[0], LinearLayout.LayoutParams(0, dp(46), 1f))
                first.addView(f[1], LinearLayout.LayoutParams(0, dp(46), 1f))
                second.addView(f[2], LinearLayout.LayoutParams(0, dp(46), 1f))
                second.addView(f[3], LinearLayout.LayoutParams(0, dp(46), 1f))
                third.addView(f[4], LinearLayout.LayoutParams(0, dp(46), 1f))
                third.addView(f[5], LinearLayout.LayoutParams(0, dp(46), 1f))
                card.addView(first); card.addView(second); card.addView(third)
                val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                val up = action("↑", Color.rgb(65, 51, 84), 36).apply { isEnabled = index > 0 }
                up.setOnClickListener { capture(); current.add(index - 1, current.removeAt(index)); render() }
                val down = action("↓", Color.rgb(65, 51, 84), 36).apply { isEnabled = index < current.lastIndex }
                down.setOnClickListener { capture(); current.add(index + 1, current.removeAt(index)); render() }
                val remove = action("УДАЛИТЬ ШАГ", Color.rgb(91, 43, 57), 36)
                remove.setOnClickListener { capture(); current.removeAt(index); render() }
                controls.addView(up, LinearLayout.LayoutParams(0, dp(36), .6f).apply { marginEnd = dp(4) })
                controls.addView(down, LinearLayout.LayoutParams(0, dp(36), .6f).apply { marginStart = dp(4); marginEnd = dp(4) })
                controls.addView(remove, LinearLayout.LayoutParams(0, dp(36), 1.8f).apply { marginStart = dp(4) })
                card.addView(controls)
                space(editor, 8)
                editor.addView(card)
                rows.add(EditorRow(f))
            }
        }
        render()
        val addTap = action("+  КАСАНИЕ", Color.rgb(65, 51, 84), 44)
        addTap.setOnClickListener { capture(); current.add(DriverAccessibilityService.Step(500, 500)); render() }
        val addSwipe = action("+  СВАЙП", Color.rgb(65, 51, 84), 44)
        addSwipe.setOnClickListener { capture(); current.add(DriverAccessibilityService.Step(500, 500, 350, 350, 700, 500)); render() }
        editor.addView(addTap, full())
        space(editor, 6)
        editor.addView(addSwipe, full())
        val scroll = ScrollView(this).apply { addView(editor) }
        AlertDialog.Builder(this).setTitle("Редактор шагов")
            .setView(scroll)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Сохранить") { _, _ ->
                capture()
                if (current.isNotEmpty()) {
                    route.steps = current.toList()
                    saveRoutes()
                    showTab(1)
                } else toast("Добавь хотя бы один шаг")
            }.show()
    }

    private fun exportRoute(route: SavedRoute) {
        val steps = JSONArray()
        route.steps.forEach { steps.put(it.json()) }
        val json = JSONObject().put("format", "ArizonaAutoDriverRoute").put("version", 1)
            .put("name", route.name).put("steps", steps).toString(2)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_SUBJECT, route.name)
            putExtra(Intent.EXTRA_TEXT, json)
        }
        startActivity(Intent.createChooser(send, "Экспорт маршрута"))
    }

    private fun exportAllRoutes() {
        if (routes.isEmpty()) { toast("Нет маршрутов для экспорта"); return }
        val all = JSONArray()
        routes.forEach { route ->
            val steps = JSONArray()
            route.steps.forEach { steps.put(it.json()) }
            all.put(JSONObject().put("name", route.name).put("steps", steps))
        }
        val json = JSONObject().put("format", "ArizonaAutoDriverBackup").put("version", 1).put("routes", all).toString(2)
        val send = Intent(Intent.ACTION_SEND).apply { type = "application/json"; putExtra(Intent.EXTRA_TEXT, json) }
        startActivity(Intent.createChooser(send, "Экспорт библиотеки"))
    }

    private fun importRoute(uri: android.net.Uri) {
        try {
            val raw = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: error("Файл пуст")
            val obj = JSONObject(raw)
            val imported = mutableListOf<SavedRoute>()
            val multi = obj.optJSONArray("routes")
            if (multi != null) {
                for (i in 0 until multi.length()) parseImportedRoute(multi.optJSONObject(i) ?: continue)?.let { imported.add(it) }
            } else parseImportedRoute(obj)?.let { imported.add(it) }
            if (imported.isEmpty()) { toast("В файле не найдено маршрутов"); return }
            imported.forEach { routes.add(0, it) }
            selectedRoute = imported.first().id
            saveRoutes(); showTab(1)
            toast("Импортировано маршрутов: ${imported.size}")
        } catch (e: Exception) { toast("Не удалось импортировать: ${e.message ?: "ошибка файла"}") }
    }

    private fun parseImportedRoute(obj: JSONObject): SavedRoute? {
        val array = obj.optJSONArray("steps") ?: return null
        val steps = mutableListOf<DriverAccessibilityService.Step>()
        for (i in 0 until array.length()) {
            val s = array.optJSONObject(i) ?: continue
            steps.add(DriverAccessibilityService.Step(
                s.optInt("x"), s.optInt("y"),
                s.optLong("hold", 90L).coerceIn(40L, 10000L),
                s.optLong("delay", 350L).coerceIn(0L, 30000L),
                if (s.has("endX")) s.optInt("endX") else null,
                if (s.has("endY")) s.optInt("endY") else null,
                s.optJSONArray("points")?.let { pts ->
                    (0 until pts.length()).mapNotNull { i ->
                        val pair = pts.optJSONArray(i) ?: return@mapNotNull null
                        if (pair.length() < 2) null else pair.optInt(0) to pair.optInt(1)
                    }
                } ?: emptyList()
            ))
        }
        if (steps.isEmpty()) return null
        return SavedRoute(System.currentTimeMillis() + routes.size, obj.optString("name", "Импортированный маршрут"), steps)
    }

    private fun renameRoute(route: SavedRoute) {
        val input = EditText(this).apply { setText(route.name); setSelection(text.length); setTextColor(Color.WHITE) }
        val wrap = LinearLayout(this).apply { setPadding(dp(20), dp(8), dp(20), 0); addView(input) }
        AlertDialog.Builder(this).setTitle("Переименовать маршрут").setView(wrap)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Сохранить") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty()) { route.name = name; saveRoutes(); showTab(1) }
            }.show()
    }

    private fun deleteRoute(route: SavedRoute) {
        AlertDialog.Builder(this).setTitle("Удалить маршрут?")
            .setMessage("Маршрут «${route.name}» будет удалён с устройства.")
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Удалить") { _, _ ->
                routes.removeAll { it.id == route.id }
                if (selectedRoute == route.id) selectedRoute = routes.firstOrNull()?.id
                saveRoutes()
                showTab(1)
            }.show()
    }

    private fun settings() {
        body.addView(header())
        space(body, 24)
        body.addView(text("ПРИЛОЖЕНИЕ", 11f, muted, true))
        space(body, 5)
        body.addView(text("Настройки", 27f, Color.WHITE, true))
        space(body, 18)
        val access = card()
        access.addView(text("СПЕЦИАЛЬНЫЙ ДОСТУП", 12f, muted, true))
        space(access, 10)
        val enabled = accessibilityEnabled()
        access.addView(text(if (enabled) "●  Сервис включён" else "○  Сервис выключен", 14f,
            if (enabled) Color.rgb(118, 231, 170) else Color.rgb(255, 190, 110), true))
        space(access, 12)
        val open = action("ОТКРЫТЬ НАСТРОЙКИ ДОСТУПА", purple, 50)
        open.setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        access.addView(open, full())
        body.addView(access)
        space(body, 12)
        val about = card()
        about.addView(text("О ПРОЕКТЕ", 12f, muted, true))
        space(about, 8)
        about.addView(text("Arizona AutoDriver 0.5.0", 18f, Color.WHITE, true))
        space(about, 6)
        about.addView(text("Маршруты сохраняются локально. Запись зависит от того, какие события Android предоставляет службе специальных возможностей. Некоторые игры не передают игровые касания как события доступности.", 13f, muted, false))
        body.addView(about)
        space(body, 12)
        val clear = action("УДАЛИТЬ ВСЕ МАРШРУТЫ", Color.rgb(91, 43, 57), 48)
        clear.setOnClickListener {
            AlertDialog.Builder(this).setTitle("Очистить библиотеку?")
                .setMessage("Все сохранённые маршруты будут удалены.")
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Удалить") { _, _ -> routes.clear(); selectedRoute = null; saveRoutes(); showTab(1) }.show()
        }
        body.addView(clear, full())
    }

    private fun accessibilityEnabled(): Boolean {
        val expected = ComponentName(this, DriverAccessibilityService::class.java).flattenToString()
        return Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?.contains(expected, ignoreCase = true) == true
    }

    private fun loadRoutes() {
        routes.clear()
        val array = try { JSONArray(prefs.getString("routes", "[]")) } catch (_: Exception) { JSONArray() }
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val stepsJson = obj.optJSONArray("steps") ?: JSONArray()
            val steps = mutableListOf<DriverAccessibilityService.Step>()
            for (j in 0 until stepsJson.length()) {
                val s = stepsJson.optJSONObject(j) ?: continue
                steps.add(DriverAccessibilityService.Step(
                    s.optInt("x"), s.optInt("y"), s.optLong("hold", 90), s.optLong("delay", 350),
                    if (s.has("endX")) s.optInt("endX") else null,
                    if (s.has("endY")) s.optInt("endY") else null,
                    s.optJSONArray("points")?.let { pts ->
                        (0 until pts.length()).mapNotNull { i ->
                            val pair = pts.optJSONArray(i) ?: return@mapNotNull null
                            if (pair.length() < 2) null else pair.optInt(0) to pair.optInt(1)
                        }
                    } ?: emptyList()
                ))
            }
            if (steps.isNotEmpty()) routes.add(SavedRoute(obj.optLong("id"), obj.optString("name", "Маршрут"), steps))
        }
        selectedRoute = prefs.getLong("selected", routes.firstOrNull()?.id ?: -1L).takeIf { id -> routes.any { it.id == id } }
    }

    private fun saveRoutes() {
        val array = JSONArray()
        routes.forEach { route ->
            val steps = JSONArray()
            route.steps.forEach { steps.put(it.json()) }
            array.put(JSONObject().put("id", route.id).put("name", route.name).put("steps", steps))
        }
        prefs.edit().putString("routes", array.toString()).putLong("selected", selectedRoute ?: -1L).apply()
    }

    private fun buildNavigation(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
        setPadding(dp(8), dp(7), dp(8), dp(7))
        setBackgroundColor(Color.rgb(22, 17, 34))
    }

    private fun refreshNavigation() {
        if (!::nav.isInitialized) return
        nav.removeAllViews()
        listOf("⌂\nГлавная", "▤\nМаршруты", "⚙\nНастройки").forEachIndexed { index, label ->
            val item = TextView(this).apply {
                text = label; gravity = Gravity.CENTER; textSize = 11f
                setTextColor(if (tab == index) Color.WHITE else muted)
                setPadding(dp(4), dp(7), dp(4), dp(7))
                background = if (tab == index) shape(Color.rgb(65, 44, 98), 13) else null
                setOnClickListener { showTab(index) }
            }
            nav.addView(item, LinearLayout.LayoutParams(0, dp(52), 1f).apply { marginStart = dp(4); marginEnd = dp(4) })
        }
    }

    private fun header(): View {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        brand.addView(text("ARIZONA", 22f, Color.WHITE, true))
        brand.addView(text("AUTO DRIVER", 12f, muted, true))
        row.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(text("BETA 0.3", 11f, Color.WHITE, true).apply {
            setPadding(dp(12), dp(8), dp(12), dp(8)); background = shape(purple, 30)
        })
        return row
    }

    private fun section(parent: LinearLayout, title: String, number: String) {
        val row = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        row.addView(text(title, 11f, muted, true), LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(text(number, 11f, purple, true))
        parent.addView(row); space(parent, 8)
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(16), dp(16), dp(16))
        background = shape(panel, 20)
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean) = TextView(this).apply {
        text = value; textSize = size; setTextColor(color)
        if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
    }

    private fun action(value: String, color: Int, height: Int) = Button(this).apply {
        text = value; textSize = 12f; isAllCaps = false; setTextColor(Color.WHITE)
        background = shape(color, 14); stateListAnimator = null
        minHeight = dp(height); setPadding(dp(8), 0, dp(8), 0)
    }

    private fun shape(color: Int, radius: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }
    private fun space(parent: LinearLayout, height: Int) { parent.addView(View(this), LinearLayout.LayoutParams(1, dp(height))) }
    private fun full() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(50))
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun toast(value: String) = Toast.makeText(this, value, Toast.LENGTH_LONG).show()
}
