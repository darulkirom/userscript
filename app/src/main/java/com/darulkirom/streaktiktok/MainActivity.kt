package com.darulkirom.streaktiktok

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private var resumeTick by mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) { Screen() }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        resumeTick++
    }

    @Composable
    private fun Screen() {
        val ctx = this
        var st by remember { mutableStateOf(Prefs.load(ctx)) }
        var hourTxt by remember { mutableStateOf(st.hour.toString()) }
        var minTxt by remember { mutableStateOf(st.minute.toString()) }
        var logs by remember { mutableStateOf(Prefs.logs(ctx)) }

        // selector bisa berubah dari inspector (SenderActivity); ambil nilai terbaru saat kembali ke layar ini
        LaunchedEffect(resumeTick) {
            val f = Prefs.load(ctx)
            st = st.copy(selProfileBtn = f.selProfileBtn, selInput = f.selInput, selSend = f.selSend)
        }

        LaunchedEffect(Unit) {
            while (true) {
                logs = Prefs.logs(ctx)
                delay(2000)
            }
        }

        fun save(): Boolean {
            val h = hourTxt.toIntOrNull()?.coerceIn(0, 23) ?: 9
            val m = minTxt.toIntOrNull()?.coerceIn(0, 59) ?: 0
            val ns = st.copy(
                username = st.username.trim().removePrefix("@"),
                cookie = st.cookie.trim(),
                hour = h,
                minute = m
            )
            st = ns
            hourTxt = h.toString()
            minTxt = m.toString()
            Prefs.save(ctx, ns)
            if (ns.enabled) Scheduler.schedule(ctx) else Scheduler.cancel(ctx)
            return ns.username.isNotBlank()
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 40.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall)

            OutlinedTextField(
                value = st.username,
                onValueChange = { st = st.copy(username = it) },
                label = { Text(stringResource(R.string.label_username)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = st.cookie,
                onValueChange = { st = st.copy(cookie = it) },
                label = { Text(stringResource(R.string.label_cookie)) },
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = st.messages,
                onValueChange = { st = st.copy(messages = it) },
                label = { Text(stringResource(R.string.label_messages)) },
                minLines = 2,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth()
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = st.random, onCheckedChange = { st = st.copy(random = it) })
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.label_random))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = st.enabled, onCheckedChange = { st = st.copy(enabled = it) })
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.label_enabled))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = hourTxt,
                    onValueChange = { hourTxt = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text(stringResource(R.string.label_hour)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = minTxt,
                    onValueChange = { minTxt = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text(stringResource(R.string.label_minute)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            Text(stringResource(R.string.note_battery), style = MaterialTheme.typography.bodySmall)

            Button(
                onClick = {
                    save()
                    Toast.makeText(ctx, R.string.toast_saved, Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.btn_save)) }

            OutlinedButton(
                onClick = {
                    startActivity(Intent(ctx, SenderActivity::class.java).putExtra("login", true))
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.btn_login)) }

            OutlinedButton(
                onClick = {
                    if (save()) Scheduler.runNow(ctx)
                    else Toast.makeText(ctx, R.string.toast_need_data, Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.btn_send_bg)) }

            OutlinedButton(
                onClick = {
                    if (save()) startActivity(Intent(ctx, SenderActivity::class.java))
                    else Toast.makeText(ctx, R.string.toast_need_data, Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.btn_send_visible)) }

            Text(stringResource(R.string.title_advanced), style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = st.selProfileBtn,
                onValueChange = { st = st.copy(selProfileBtn = it) },
                label = { Text(stringResource(R.string.label_sel_profile)) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = st.selInput,
                onValueChange = { st = st.copy(selInput = it) },
                label = { Text(stringResource(R.string.label_sel_input)) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = st.selSend,
                onValueChange = { st = st.copy(selSend = it) },
                label = { Text(stringResource(R.string.label_sel_send)) },
                modifier = Modifier.fillMaxWidth()
            )

            Text(stringResource(R.string.title_log), style = MaterialTheme.typography.titleSmall)
            Text(logs, style = MaterialTheme.typography.bodySmall)
        }
    }
}
