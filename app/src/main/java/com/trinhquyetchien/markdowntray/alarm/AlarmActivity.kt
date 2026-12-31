package com.trinhquyetchien.markdowntray.alarm

import com.trinhquyetchien.markdowntray.R

import androidx.compose.ui.res.stringResource
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.OnBackPressedCallback
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.trinhquyetchien.markdowntray.ui.theme.MarkdownTrayTheme

class AlarmActivity : ComponentActivity() {
    private val notificationId by lazy { intent.getIntExtra(CalendarAlarmReceiver.EXTRA_ID, -1) }
    private var receiverRegistered = false

    private val handledReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.getIntExtra(CalendarAlarmReceiver.EXTRA_ID, -1) == notificationId) finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (notificationId == -1) {
            finish()
            return
        }

        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = Unit
        })
        val dismissIntent = intent.pendingIntent(EXTRA_DISMISS_INTENT)
        val snoozeIntent = intent.pendingIntent(EXTRA_SNOOZE_INTENT)
        if (dismissIntent == null || snoozeIntent == null) {
            finish()
            return
        }
        ContextCompat.registerReceiver(
            this,
            handledReceiver,
            IntentFilter(CalendarAlarmReceiver.ACTION_ALARM_HANDLED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        receiverRegistered = true
        val title = intent.getStringExtra(CalendarAlarmReceiver.EXTRA_TITLE) ?: getString(R.string.text_bao_thuc)
        val note = intent.getStringExtra(CalendarAlarmReceiver.EXTRA_NOTE).orEmpty()
        setContent {
            MarkdownTrayTheme {
                AlarmScreen(
                    title = title,
                    note = note,
                    onSnooze = { perform(snoozeIntent) },
                    onDismiss = { perform(dismissIntent) }
                )
            }
        }
    }

    override fun onDestroy() {
        if (receiverRegistered) unregisterReceiver(handledReceiver)
        super.onDestroy()
    }

    private fun perform(action: PendingIntent) {
        try {
            action.send()
        } catch (_: PendingIntent.CanceledException) {
            // The alarm may already have been handled from its notification.
        }
        finish()
    }

    companion object {
        const val EXTRA_DISMISS_INTENT = "extra_dismiss_intent"
        const val EXTRA_SNOOZE_INTENT = "extra_snooze_intent"
    }
}

private fun Intent.pendingIntent(key: String): PendingIntent? =
    androidx.core.content.IntentCompat.getParcelableExtra(this, key, PendingIntent::class.java)

@Composable
private fun AlarmScreen(title: String, note: String, onSnooze: () -> Unit, onDismiss: () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(stringResource(R.string.text), style = MaterialTheme.typography.displayLarge)
            Spacer(Modifier.height(24.dp))
            Text(stringResource(R.string.text_bao_thuc), style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(16.dp))
            Text(title, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
            if (note.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(note, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(48.dp))
            Button(onClick = onSnooze, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Text(stringResource(R.string.text_bao_lai_sau_5_phut))
            }
            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Text(stringResource(R.string.text_tat_bao_thuc))
            }
        }
    }
}
