package com.example.a456

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.Button
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.android.material.textfield.TextInputEditText
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var tvYearMonth: TextView
    private lateinit var tvWeekDay: TextView
    private lateinit var tvDate: TextView
    private lateinit var glCalendar: GridLayout
    private lateinit var calendarContainer: FrameLayout
    private lateinit var rvEvents: RecyclerView
    private lateinit var ivBackground: ImageView
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var btnPrevMonth: ImageButton
    private lateinit var btnNextMonth: ImageButton

    private var currentCalendar = Calendar.getInstance()
    private var selectedDate = Calendar.getInstance()
    private lateinit var eventAdapter: EventAdapter
    private var events = mutableListOf<CalendarEvent>()
    private var selectedEventColor = "#007AFF"
    private var currentBackgroundUri: String? = null
    private var isAnimating = false

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            val data: Intent? = result.data
            val imageUri = data?.data
            imageUri?.let {
                currentBackgroundUri = it.toString()
                sharedPreferences.edit().putString("background_uri", currentBackgroundUri).apply()
                Glide.with(this).load(it).into(ivBackground)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        sharedPreferences = getSharedPreferences("calendar_prefs", Context.MODE_PRIVATE)
        currentBackgroundUri = sharedPreferences.getString("background_uri", null)

        initViews()
        setupCalendar()
        loadEvents()
        loadBackground()
        setupMonthNavigation()
    }

    private fun initViews() {
        tvYearMonth = findViewById(R.id.tvYearMonth)
        tvWeekDay = findViewById(R.id.tvWeekDay)
        tvDate = findViewById(R.id.tvDate)
        glCalendar = findViewById(R.id.glCalendar)
        calendarContainer = findViewById(R.id.calendarContainer)
        rvEvents = findViewById(R.id.rvEvents)
        ivBackground = findViewById(R.id.ivBackground)
        btnPrevMonth = findViewById(R.id.btnPrevMonth)
        btnNextMonth = findViewById(R.id.btnNextMonth)

        val fabSettings = findViewById<FloatingActionButton>(R.id.fabSettings)
        val ivAddEvent = findViewById<ImageView>(R.id.ivAddEvent)

        fabSettings.setOnClickListener { showSettingsDialog() }
        ivAddEvent.setOnClickListener { showAddEventDialog() }

        eventAdapter = EventAdapter(events) { event ->
            deleteEvent(event)
        }
        rvEvents.layoutManager = LinearLayoutManager(this)
        rvEvents.adapter = eventAdapter
    }

    private fun setupMonthNavigation() {
        btnPrevMonth.setOnClickListener {
            if (!isAnimating) {
                changeMonth(-1)
            }
        }

        btnNextMonth.setOnClickListener {
            if (!isAnimating) {
                changeMonth(1)
            }
        }
    }

    private fun changeMonth(delta: Int) {
        isAnimating = true
        // 创建动画 - 淡出
        val fadeOut = ObjectAnimator.ofFloat(glCalendar, "alpha", 1f, 0f).apply {
            duration = 150
            interpolator = AccelerateDecelerateInterpolator()
        }

        fadeOut.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                // 更新日历数据
                currentCalendar.add(Calendar.MONTH, delta)
                updateCalendarDisplay()

                // 淡入动画
                val fadeIn = ObjectAnimator.ofFloat(glCalendar, "alpha", 0f, 1f).apply {
                    duration = 150
                    interpolator = AccelerateDecelerateInterpolator()
                }

                fadeIn.addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        isAnimating = false
                    }
                })
                fadeIn.start()
            }
        })
        fadeOut.start()
    }

    private fun setupCalendar() {
        updateCalendarDisplay()

        val llTopBar = findViewById<LinearLayout>(R.id.llTopBar)
        llTopBar.setOnClickListener {
            val year = currentCalendar.get(Calendar.YEAR)
            val month = currentCalendar.get(Calendar.MONTH)

            DatePickerDialog(this, { _, selectedYear, selectedMonth, _ ->
                val newCalendar = Calendar.getInstance().apply {
                    set(selectedYear, selectedMonth, 1)
                }
                if (newCalendar.timeInMillis != currentCalendar.timeInMillis) {
                    currentCalendar = newCalendar
                    updateCalendarDisplay()
                }
            }, year, month, 1).show()
        }
    }

    private fun updateCalendarDisplay() {
        val dateFormat = SimpleDateFormat("yyyy年M月", Locale.CHINA)
        tvYearMonth.text = dateFormat.format(currentCalendar.time)
        updateCalendarGrid()
        updateDateInfo()
    }

    private fun updateCalendarGrid() {
        glCalendar.removeAllViews()

        val firstDayOfMonth = Calendar.getInstance().apply {
            time = currentCalendar.time
            set(Calendar.DAY_OF_MONTH, 1)
        }

        val daysInMonth = currentCalendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstDayWeek = firstDayOfMonth.get(Calendar.DAY_OF_WEEK) - 1
        val totalCells = 42
        val showLunar = sharedPreferences.getBoolean("show_lunar", false)
        val highlightWeekends = sharedPreferences.getBoolean("highlight_weekends", true)

        for (i in 0 until totalCells) {
            val dayNumber = i - firstDayWeek + 1
            val isCurrentMonth = dayNumber in 1..daysInMonth
            val dayView = createDayView(dayNumber, isCurrentMonth, showLunar, highlightWeekends)
            glCalendar.addView(dayView)
        }
    }

    private fun createDayView(dayNumber: Int, isCurrentMonth: Boolean, showLunar: Boolean, highlightWeekends: Boolean): View {
        val dayCard = CardView(this).apply {
            layoutParams = GridLayout.LayoutParams().apply {
                width = 0
                height = ViewGroup.LayoutParams.WRAP_CONTENT
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(4, 4, 4, 4)
            }
            radius = 12f
            cardElevation = 2f
            setCardBackgroundColor(Color.WHITE)
        }

        val linearLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(8, 12, 8, 12)
        }

        val dayText = TextView(this).apply {
            text = if (isCurrentMonth) dayNumber.toString() else ""
            textSize = 18f
            setTextColor(ContextCompat.getColor(context, android.R.color.black))
            gravity = Gravity.CENTER
        }
        linearLayout.addView(dayText)

        if (showLunar && isCurrentMonth) {
            val lunarText = TextView(this).apply {
                text = getLunarDate(dayNumber)
                textSize = 10f
                setTextColor(ContextCompat.getColor(context, R.color.ios_gray))
                gravity = Gravity.CENTER
            }
            linearLayout.addView(lunarText)
        }

        dayCard.addView(linearLayout)

        // 高亮选中日期
        if (isCurrentMonth &&
            dayNumber == selectedDate.get(Calendar.DAY_OF_MONTH) &&
            currentCalendar.get(Calendar.YEAR) == selectedDate.get(Calendar.YEAR) &&
            currentCalendar.get(Calendar.MONTH) == selectedDate.get(Calendar.MONTH)) {
            dayCard.setCardBackgroundColor(ContextCompat.getColor(this, R.color.ios_blue))
            dayText.setTextColor(Color.WHITE)
        }

        // 高亮周末
        if (highlightWeekends && isCurrentMonth) {
            val dayOfWeek = getDayOfWeekForDate(dayNumber)
            if (dayOfWeek == 0 || dayOfWeek == 6) {
                if (dayCard.cardBackgroundColor.defaultColor != ContextCompat.getColor(this, R.color.ios_blue)) {
                    dayCard.setCardBackgroundColor(Color.parseColor("#FFF0F0F0"))
                }
            }
        }

        if (isCurrentMonth) {
            dayCard.setOnClickListener {
                selectedDate = Calendar.getInstance().apply {
                    time = currentCalendar.time
                    set(Calendar.DAY_OF_MONTH, dayNumber)
                }
                updateCalendarGrid()
                updateDateInfo()
                loadEvents()
                // 添加点击动画
                dayCard.animate()
                    .scaleX(0.95f)
                    .scaleY(0.95f)
                    .setDuration(100)
                    .withEndAction {
                        dayCard.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(100)
                            .start()
                    }
                    .start()
            }
        }
        return dayCard
    }

    private fun getDayOfWeekForDate(day: Int): Int {
        val calendar = Calendar.getInstance().apply {
            time = currentCalendar.time
            set(Calendar.DAY_OF_MONTH, day)
        }
        return calendar.get(Calendar.DAY_OF_WEEK) - 1
    }

    private fun getLunarDate(day: Int): String {
        val lunarDays = arrayOf("初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十",
            "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十",
            "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十")
        return if (day <= lunarDays.size) lunarDays[day - 1] else ""
    }

    private fun loadEvents() {
        val eventsJson = sharedPreferences.getString("events_${getDateKey()}", "[]")
        events.clear()
        try {
            val jsonArray = JSONArray(eventsJson)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val event = CalendarEvent(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    title = obj.getString("title"),
                    startTime = obj.getString("startTime"),
                    endTime = obj.getString("endTime"),
                    location = obj.optString("location", ""),
                    color = obj.getString("color"),
                    year = obj.getInt("year"),
                    month = obj.getInt("month"),
                    day = obj.getInt("day")
                )
                events.add(event)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        eventAdapter = EventAdapter(events) { event ->
            deleteEvent(event)
        }
        rvEvents.adapter = eventAdapter
    }

    private fun saveEvents() {
        val jsonArray = JSONArray()
        events.forEach { event ->
            val obj = JSONObject().apply {
                put("id", event.id)
                put("title", event.title)
                put("startTime", event.startTime)
                put("endTime", event.endTime)
                put("location", event.location)
                put("color", event.color)
                put("year", event.year)
                put("month", event.month)
                put("day", event.day)
            }
            jsonArray.put(obj)
        }
        sharedPreferences.edit().putString("events_${getDateKey()}", jsonArray.toString()).apply()
    }

    private fun getDateKey(): String {
        return "${selectedDate.get(Calendar.YEAR)}_${selectedDate.get(Calendar.MONTH)}_${selectedDate.get(Calendar.DAY_OF_MONTH)}"
    }

    private fun showAddEventDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_event, null)
        val etTitle = dialogView.findViewById<TextInputEditText>(R.id.etTitle)
        val etStartTime = dialogView.findViewById<TextInputEditText>(R.id.etStartTime)
        val etEndTime = dialogView.findViewById<TextInputEditText>(R.id.etEndTime)
        val etLocation = dialogView.findViewById<TextInputEditText>(R.id.etLocation)

        val chipRed = dialogView.findViewById<View>(R.id.chipRed)
        val chipBlue = dialogView.findViewById<View>(R.id.chipBlue)
        val chipGreen = dialogView.findViewById<View>(R.id.chipGreen)
        val chipYellow = dialogView.findViewById<View>(R.id.chipYellow)
        val chipPurple = dialogView.findViewById<View>(R.id.chipPurple)

        chipRed.setOnClickListener {
            selectedEventColor = "#FF3B30"
            highlightSelectedChip(chipRed, chipBlue, chipGreen, chipYellow, chipPurple)
        }
        chipBlue.setOnClickListener {
            selectedEventColor = "#007AFF"
            highlightSelectedChip(chipBlue, chipRed, chipGreen, chipYellow, chipPurple)
        }
        chipGreen.setOnClickListener {
            selectedEventColor = "#34C759"
            highlightSelectedChip(chipGreen, chipRed, chipBlue, chipYellow, chipPurple)
        }
        chipYellow.setOnClickListener {
            selectedEventColor = "#FFCC00"
            highlightSelectedChip(chipYellow, chipRed, chipBlue, chipGreen, chipPurple)
        }
        chipPurple.setOnClickListener {
            selectedEventColor = "#AF52DE"
            highlightSelectedChip(chipPurple, chipRed, chipBlue, chipGreen, chipYellow)
        }

        etStartTime.setOnClickListener { showTimePickerDialog(etStartTime) }
        etEndTime.setOnClickListener { showTimePickerDialog(etEndTime) }

        val dialog = AlertDialog.Builder(this).setView(dialogView).create()

        dialogView.findViewById<Button>(R.id.btnCancel).setOnClickListener { dialog.dismiss() }
        dialogView.findViewById<Button>(R.id.btnSave).setOnClickListener {
            val title = etTitle.text.toString()
            val startTime = etStartTime.text.toString()
            val endTime = etEndTime.text.toString()
            val location = etLocation.text.toString()

            if (title.isNotEmpty() && startTime.isNotEmpty() && endTime.isNotEmpty()) {
                val event = CalendarEvent(
                    title = title,
                    startTime = startTime,
                    endTime = endTime,
                    location = location,
                    color = selectedEventColor,
                    year = selectedDate.get(Calendar.YEAR),
                    month = selectedDate.get(Calendar.MONTH),
                    day = selectedDate.get(Calendar.DAY_OF_MONTH)
                )
                events.add(event)
                saveEvents()
                loadEvents()
                dialog.dismiss()
                Toast.makeText(this, "日程已添加", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "请填写完整信息", Toast.LENGTH_SHORT).show()
            }
        }

        highlightSelectedChip(chipBlue, chipRed, chipGreen, chipYellow, chipPurple)
        dialog.show()
    }

    private fun highlightSelectedChip(selected: View, vararg others: View) {
        others.forEach { chip ->
            when (chip.id) {
                R.id.chipRed -> chip.setBackgroundColor(Color.parseColor("#FF3B30"))
                R.id.chipBlue -> chip.setBackgroundColor(Color.parseColor("#007AFF"))
                R.id.chipGreen -> chip.setBackgroundColor(Color.parseColor("#34C759"))
                R.id.chipYellow -> chip.setBackgroundColor(Color.parseColor("#FFCC00"))
                R.id.chipPurple -> chip.setBackgroundColor(Color.parseColor("#AF52DE"))
            }
        }
        val bg = GradientDrawable()
        bg.shape = GradientDrawable.RECTANGLE
        bg.cornerRadius = 20f
        bg.setStroke(8, Color.WHITE)
        when (selected.id) {
            R.id.chipRed -> bg.setColor(Color.parseColor("#FF3B30"))
            R.id.chipBlue -> bg.setColor(Color.parseColor("#007AFF"))
            R.id.chipGreen -> bg.setColor(Color.parseColor("#34C759"))
            R.id.chipYellow -> bg.setColor(Color.parseColor("#FFCC00"))
            R.id.chipPurple -> bg.setColor(Color.parseColor("#AF52DE"))
        }
        selected.background = bg
    }

    private fun showTimePickerDialog(editText: TextInputEditText) {
        val calendar = Calendar.getInstance()
        TimePickerDialog(this, { _, hour, minute ->
            editText.setText(String.format("%02d:%02d", hour, minute))
        }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true).show()
    }

    private fun deleteEvent(event: CalendarEvent) {
        events.remove(event)
        saveEvents()
        loadEvents()
        Toast.makeText(this, "日程已删除", Toast.LENGTH_SHORT).show()
    }

    private fun updateDateInfo() {
        val sdf = SimpleDateFormat("EEEE", Locale.CHINA)
        tvWeekDay.text = sdf.format(selectedDate.time)
        val dateSdf = SimpleDateFormat("yyyy年M月d日", Locale.CHINA)
        tvDate.text = dateSdf.format(selectedDate.time)
    }

    private fun showSettingsDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_settings, null)
        val switchShowWeekends = dialogView.findViewById<SwitchMaterial>(R.id.switchShowWeekends)
        val switchShowLunar = dialogView.findViewById<SwitchMaterial>(R.id.switchShowLunar)
        val btnChooseColor = dialogView.findViewById<Button>(R.id.btnChooseColor)
        val btnChooseImage = dialogView.findViewById<Button>(R.id.btnChooseImage)

        switchShowWeekends.isChecked = sharedPreferences.getBoolean("highlight_weekends", true)
        switchShowLunar.isChecked = sharedPreferences.getBoolean("show_lunar", false)

        switchShowWeekends.setOnCheckedChangeListener { _, isChecked ->
            sharedPreferences.edit().putBoolean("highlight_weekends", isChecked).apply()
            updateCalendarGrid()
        }
        switchShowLunar.setOnCheckedChangeListener { _, isChecked ->
            sharedPreferences.edit().putBoolean("show_lunar", isChecked).apply()
            updateCalendarGrid()
        }
        btnChooseColor.setOnClickListener { showColorPickerDialog() }
        btnChooseImage.setOnClickListener {
            val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
            pickImageLauncher.launch(intent)
        }

        AlertDialog.Builder(this).setView(dialogView).setPositiveButton("关闭") { dialog, _ -> dialog.dismiss() }.show()
    }

    private fun showColorPickerDialog() {
        val colors = arrayOf("白色", "浅灰色", "淡蓝色", "淡绿色", "淡粉色")
        val colorValues = arrayOf("#FFFFFF", "#F2F2F7", "#E3F2FD", "#E8F5E9", "#FCE4EC")
        AlertDialog.Builder(this)
            .setTitle("选择背景颜色")
            .setItems(colors) { _, which ->
                val color = colorValues[which]
                ivBackground.setBackgroundColor(Color.parseColor(color))
                ivBackground.setImageDrawable(null)
                currentBackgroundUri = null
                sharedPreferences.edit().remove("background_uri").apply()
                sharedPreferences.edit().putString("background_color", color).apply()
            }.show()
    }

    private fun loadBackground() {
        val bgColor = sharedPreferences.getString("background_color", null)
        if (currentBackgroundUri != null) {
            try {
                Glide.with(this).load(Uri.parse(currentBackgroundUri)).into(ivBackground)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        } else if (bgColor != null) {
            ivBackground.setBackgroundColor(Color.parseColor(bgColor))
            ivBackground.setImageDrawable(null)
        }
    }
}