package com.app.autoreminder

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.collection.arrayMapOf
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.Calendar

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<Button>(R.id.btnRemind).setOnClickListener {
            checkNotificationPermissionAndSchedule()
        }
    }

    private fun checkNotificationPermissionAndSchedule() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                scheduleReminder()
            } else {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    1001
                )
            }
        } else {
            scheduleReminder()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == 1001 && grantResults.isNotEmpty()
            && grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            scheduleReminder()
        }
    }

    private fun scheduleReminder() {

        val eventCalendar = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, 2025)
            set(Calendar.MONTH, Calendar.DECEMBER)
            set(Calendar.DAY_OF_MONTH, 27)
            set(Calendar.HOUR_OF_DAY, 16)
            set(Calendar.MINUTE, 54)
            set(Calendar.SECOND, 0)
        }

        if (eventCalendar.timeInMillis <= System.currentTimeMillis()) {
            Toast.makeText(this, "Date is in the past", Toast.LENGTH_SHORT).show()
            return
        }

        // 🔔 Notification 2 minutes earlier
        val notificationTimeMillis =
            eventCalendar.timeInMillis - (2 * 60 * 1000)

        val intent = Intent(this, ReminderReceiver::class.java).apply {
            putExtra("EVENT_TIME", eventCalendar.timeInMillis)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            !alarmManager.canScheduleExactAlarms()
        ) {
            startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
            return
        }

        alarmManager.setExact(
            AlarmManager.RTC_WAKEUP,
            notificationTimeMillis,
            pendingIntent
        )

        // 📅 Add to Calendar
        addEventToCalendar(eventCalendar)

        Toast.makeText(this, "Reminder set (2 min before)", Toast.LENGTH_SHORT).show()
    }

    private fun addEventToCalendar(calendar: Calendar) {
        val endTimeMillis = calendar.timeInMillis + (30 * 60 * 1000)

        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = android.provider.CalendarContract.Events.CONTENT_URI
            putExtra(android.provider.CalendarContract.Events.TITLE, "Auto Reminder")
            putExtra(
                android.provider.CalendarContract.Events.DESCRIPTION,
                "Reminder starts at 4:03 PM"
            )
            putExtra(
                android.provider.CalendarContract.EXTRA_EVENT_BEGIN_TIME,
                calendar.timeInMillis
            )
            putExtra(
                android.provider.CalendarContract.EXTRA_EVENT_END_TIME,
                endTimeMillis
            )
            putExtra(android.provider.CalendarContract.Events.HAS_ALARM, 1)
        }

        startActivity(intent)
    }

}
