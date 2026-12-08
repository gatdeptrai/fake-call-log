package com.example.fakecalllog

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.ContentValues
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.CallLog
import android.view.View
import android.widget.Button
import android.widget.CompoundButton
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.textfield.TextInputLayout
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var etNumber: EditText
    private lateinit var tvLastInfo: TextView
    private lateinit var swOutgoingOnly: CompoundButton
    private lateinit var toggleType: MaterialButtonToggleGroup
    private lateinit var etDurMin: EditText
    private lateinit var etDurMax: EditText
    private lateinit var etCount: EditText
    private lateinit var tvClock: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvMode: TextView

    private val calendar: Calendar = Calendar.getInstance()
    private val fmt = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    private val fmtClockSec = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private val fmtClock = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val fmtDate = SimpleDateFormat("EEEE, dd/MM/yyyy", Locale("vi", "VN"))

    // true = thời điểm gọi luôn chạy theo đồng hồ hiện tại
    private var followNow = true
    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            if (followNow) {
                calendar.timeInMillis = System.currentTimeMillis()
                updateDateTimeLabel()
            }
            handler.postDelayed(this, 1000)
        }
    }

    private val permissions = arrayOf(
        Manifest.permission.READ_CALL_LOG,
        Manifest.permission.WRITE_CALL_LOG
    )

    private val permLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            if (result.values.all { it }) loadLastNumber()
            else toast("Cần cấp quyền đọc/ghi nhật ký cuộc gọi để dùng app")
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        setupEdgeToEdge()

        etNumber = findViewById(R.id.etNumber)
        tvLastInfo = findViewById(R.id.tvLastInfo)
        swOutgoingOnly = findViewById(R.id.swOutgoingOnly)
        toggleType = findViewById(R.id.toggleType)
        etDurMin = findViewById(R.id.etDurMin)
        etDurMax = findViewById(R.id.etDurMax)
        etCount = findViewById(R.id.etCount)
        tvClock = findViewById(R.id.tvClock)
        tvDate = findViewById(R.id.tvDate)
        tvMode = findViewById(R.id.tvMode)

        updateDateTimeLabel()
        tvClock.setOnClickListener { pickDateTime() }
        findViewById<Button>(R.id.btnPickTime).setOnClickListener { pickDateTime() }
        findViewById<Button>(R.id.btnNow).setOnClickListener {
            followNow = true
            calendar.timeInMillis = System.currentTimeMillis()
            updateDateTimeLabel()
        }
        findViewById<TextInputLayout>(R.id.tilNumber).setEndIconOnClickListener {
            withPermission { loadLastNumber() }
        }
        swOutgoingOnly.setOnCheckedChangeListener { _, _ -> withPermission { loadLastNumber() } }
        findViewById<Button>(R.id.btnCreate).setOnClickListener { withPermission { createLogs() } }

        withPermission { loadLastNumber() }
    }

    // Phần đầu màu tím tràn lên thanh trạng thái; nút dưới cùng tránh thanh điều hướng
    private fun setupEdgeToEdge() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        @Suppress("DEPRECATION")
        window.statusBarColor = Color.TRANSPARENT
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false

        val header = findViewById<View>(R.id.header)
        val bottomBar = findViewById<View>(R.id.bottomBar)
        val headerTop = header.paddingTop
        val bottomPad = bottomBar.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root)) { _, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
            )
            header.setPadding(header.paddingLeft, headerTop + bars.top, header.paddingRight, header.paddingBottom)
            bottomBar.setPadding(bottomBar.paddingLeft, bottomBar.paddingTop, bottomBar.paddingRight, bottomPad + bars.bottom)
            insets
        }
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(ticker)
    }

    override fun onResume() {
        super.onResume()
        handler.removeCallbacks(ticker)
        handler.post(ticker)
        // Mỗi lần quay lại app, tự lấy lại số mới nhất (nếu ô số đang trống)
        if (hasPermission() && etNumber.text.isNullOrBlank()) loadLastNumber()
    }

    // ---------- Quyền ----------

    private fun hasPermission() = permissions.all {
        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
    }

    private fun withPermission(action: () -> Unit) {
        if (hasPermission()) action() else permLauncher.launch(permissions)
    }

    // ---------- Đọc số cuối cùng trong lịch sử ----------

    private fun loadLastNumber() {
        val selection = if (swOutgoingOnly.isChecked) "${CallLog.Calls.TYPE} = ?" else null
        val args = if (swOutgoingOnly.isChecked) arrayOf(CallLog.Calls.OUTGOING_TYPE.toString()) else null

        try {
            contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                arrayOf(
                    CallLog.Calls.NUMBER,
                    CallLog.Calls.CACHED_NAME,
                    CallLog.Calls.TYPE,
                    CallLog.Calls.DATE
                ),
                selection,
                args,
                "${CallLog.Calls.DATE} DESC" // không dùng LIMIT vì Android 11+ không cho phép trong sortOrder
            )?.use { c ->
                if (c.moveToFirst()) {
                    val number = c.getString(0).orEmpty()
                    val name = c.getString(1)
                    val type = c.getInt(2)
                    val date = c.getLong(3)
                    etNumber.setText(number)
                    tvLastInfo.text = buildString {
                        if (!name.isNullOrBlank()) append("$name · ")
                        append("${typeLabel(type)} · ${fmt.format(date)}")
                    }
                } else {
                    tvLastInfo.text = "Lịch sử cuộc gọi trống — hãy nhập số thủ công"
                }
            }
        } catch (e: SecurityException) {
            toast("Không đọc được lịch sử: ${e.message}")
        }
    }

    // ---------- Ghi log ----------

    private fun createLogs() {
        val number = etNumber.text.toString().trim()
        if (number.isEmpty()) {
            toast("Chưa có số điện thoại"); return
        }
        val type = when (toggleType.checkedButtonId) {
            R.id.btnIncoming -> CallLog.Calls.INCOMING_TYPE
            R.id.btnMissed -> CallLog.Calls.MISSED_TYPE
            else -> CallLog.Calls.OUTGOING_TYPE
        }
        val a = etDurMin.text.toString().toLongOrNull() ?: 10L
        val b = etDurMax.text.toString().toLongOrNull() ?: 25L
        val minDur = minOf(a, b)
        val maxDur = maxOf(a, b)
        val count = (etCount.text.toString().toIntOrNull() ?: 1).coerceIn(1, 100)

        if (followNow) calendar.timeInMillis = System.currentTimeMillis()
        var ok = 0
        var time = calendar.timeInMillis
        try {
            repeat(count) {
                // Mỗi log có thời lượng ngẫu nhiên trong khoảng đã chọn
                val duration = if (type == CallLog.Calls.MISSED_TYPE) 0L
                else (minDur..maxDur).random()
                val values = ContentValues().apply {
                    put(CallLog.Calls.NUMBER, number)
                    put(CallLog.Calls.TYPE, type)
                    put(CallLog.Calls.DATE, time)
                    put(CallLog.Calls.DURATION, duration)
                    put(CallLog.Calls.NEW, if (type == CallLog.Calls.MISSED_TYPE) 1 else 0)
                }
                if (contentResolver.insert(CallLog.Calls.CONTENT_URI, values) != null) ok++
                // Log kế tiếp lùi về trước 1 phút + thời lượng để không trùng nhau
                time -= duration * 1000 + 60_000
            }
            toast("✅ Đã tạo $ok/$count log cho $number")
        } catch (e: SecurityException) {
            toast("Không ghi được: ${e.message}")
        }
    }

    // ---------- Chọn ngày giờ ----------

    private fun pickDateTime() {
        DatePickerDialog(
            this,
            { _, y, m, d ->
                calendar.set(y, m, d)
                TimePickerDialog(
                    this,
                    { _, h, min ->
                        calendar.set(Calendar.HOUR_OF_DAY, h)
                        calendar.set(Calendar.MINUTE, min)
                        calendar.set(Calendar.SECOND, 0)
                        followNow = false // tự chọn giờ thì ngừng chạy theo đồng hồ
                        updateDateTimeLabel()
                    },
                    calendar.get(Calendar.HOUR_OF_DAY),
                    calendar.get(Calendar.MINUTE),
                    true
                ).show()
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun updateDateTimeLabel() {
        val date = calendar.time
        tvClock.text = if (followNow) fmtClockSec.format(date) else fmtClock.format(date)
        tvDate.text = fmtDate.format(date).replaceFirstChar { it.uppercase() }
        tvMode.text = if (followNow) "● Đang chạy theo giờ hiện tại" else "Giờ tự chọn · bấm \"Bây giờ\" để chạy lại"
    }

    private fun typeLabel(type: Int) = when (type) {
        CallLog.Calls.OUTGOING_TYPE -> "Gọi đi"
        CallLog.Calls.INCOMING_TYPE -> "Gọi đến"
        CallLog.Calls.MISSED_TYPE -> "Gọi nhỡ"
        CallLog.Calls.REJECTED_TYPE -> "Từ chối"
        else -> "Khác"
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
