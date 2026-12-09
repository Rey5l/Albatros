package org.reysl.albatros

import android.os.Bundle
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.light(Color.TRANSPARENT, Color.DKGRAY)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        val preferences = getSharedPreferences("life_balance", MODE_PRIVATE)
        val formatter = SimpleDateFormat("d MMM yyyy", Locale.forLanguageTag("ru"))
        setContent {
            var stored by remember { mutableStateOf(preferences.getString("audits", "").orEmpty()) }
            var goals by remember { mutableStateOf(GoalStore(preferences.getString("goals", "").orEmpty())) }
            App(
                stored = stored,
                onSave = {
                    preferences.edit().putString("audits", it).apply()
                    stored = it
                },
                goals = goals,
                onCreateGoal = { area, title, description ->
                    goals = goals.add(area, title, description)
                    preferences.edit().putString("goals", goals.encode()).apply()
                },
                now = System::currentTimeMillis,
                date = { formatter.format(Date(it)) },
            )
        }
    }
}
