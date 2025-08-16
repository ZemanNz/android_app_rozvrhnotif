@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.rozvrhnotif.ui

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.rozvrhnotif.data.ScheduleEntry
import com.example.rozvrhnotif.data.ScheduleStorage
import com.example.rozvrhnotif.data.Settings
import com.example.rozvrhnotif.notifications.ReminderScheduler
import com.example.rozvrhnotif.util.DaysCz
import com.example.rozvrhnotif.util.minutesToHm
import com.example.rozvrhnotif.util.parseHmToMinutes
import kotlinx.coroutines.launch

@Composable
fun ScheduleScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var list by remember { mutableStateOf<List<ScheduleEntry>>(emptyList()) }
    var showDialog by remember { mutableStateOf(false) }
    var notifEnabled by remember { mutableStateOf(Settings.isNotificationsEnabled(context)) }

    LaunchedEffect(Unit) {
        val loaded = ScheduleStorage.load(context)
        list = loaded
        // naplánuj jen pokud jsou notifikace povolené
        if (notifEnabled) loaded.forEach { ReminderScheduler.scheduleFor(context, it) }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Rozvrh") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Přidat hodinu")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(12.dp)
        ) {
            // --- Master ON/OFF switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Upozornění", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Switch(
                    checked = notifEnabled,
                    onCheckedChange = { enabled ->
                        notifEnabled = enabled
                        Settings.setNotificationsEnabled(context, enabled)
                        scope.launch {
                            if (enabled) {
                                // znovu naplánuj všechny
                                list.forEach { ReminderScheduler.scheduleFor(context, it) }
                                Toast.makeText(context, "Upozornění zapnuta", Toast.LENGTH_SHORT).show()
                            } else {
                                // zruš všechny
                                list.forEach { ReminderScheduler.cancelFor(context, it.id) }
                                Toast.makeText(context, "Upozornění vypnuta", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                )
            }

            if (list.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Zatím nemáš žádné hodiny.")
                    Spacer(Modifier.height(8.dp))
                    Text("Klepni na + a přidej první hodinu.")
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val sorted = list.sortedWith(
                        compareBy<ScheduleEntry>({ it.dayOfWeek }, { it.startMinutes })
                    )
                    items(sorted, key = { it.id }) { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(0.86f)
                            ) {
                                Text(entry.subject, style = MaterialTheme.typography.titleMedium)
                                Text("${DaysCz[entry.dayOfWeek]} • ${minutesToHm(entry.startMinutes)}–${minutesToHm(entry.endMinutes)}")
                                if (entry.location.isNotBlank()) {
                                    Text(entry.location, style = MaterialTheme.typography.bodySmall)
                                }
                                Text("Upozornit ${entry.notifyMinutesBefore} min předem", style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        ReminderScheduler.cancelFor(context, entry.id)
                                        list = list.filter { it.id != entry.id }
                                        ScheduleStorage.save(context, list)
                                        Toast.makeText(context, "Hodina smazána", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Smazat hodinu",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            if (showDialog) {
                AddLessonDialog(
                    onDismiss = { showDialog = false },
                    onAdd = { newEntry ->
                        val updated = list + newEntry
                        list = updated
                        scope.launch {
                            ScheduleStorage.save(context, updated)
                            if (notifEnabled) ReminderScheduler.scheduleFor(context, newEntry)
                            Toast.makeText(context, "Hodina přidána", Toast.LENGTH_SHORT).show()
                        }
                        showDialog = false
                    }
                )
            }
        }
    }
}

@Composable
private fun AddLessonDialog(
    onDismiss: () -> Unit,
    onAdd: (ScheduleEntry) -> Unit
) {
    var subject by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var day by remember { mutableStateOf(1) } // Pondělí
    var start by remember { mutableStateOf("08:00") }
    var end by remember { mutableStateOf("08:45") }
    var notify by remember { mutableStateOf("10") } // default 10 min

    val validStart = parseHmToMinutes(start)
    val validEnd = parseHmToMinutes(end)
    val validNotify = notify.toIntOrNull()?.coerceIn(0, 120)
    val isValid = subject.isNotBlank() && validStart != null && validEnd != null && validEnd > validStart && validNotify != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Přidat hodinu") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = subject, onValueChange = { subject = it },
                    label = { Text("Předmět") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = location, onValueChange = { location = it },
                    label = { Text("Místo (volitelné)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = start, onValueChange = { start = it },
                    label = { Text("Začátek (HH:MM)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = end, onValueChange = { end = it },
                    label = { Text("Konec (HH:MM)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                DayPicker(day = day, onDayChange = { day = it })
                OutlinedTextField(
                    value = notify, onValueChange = { notify = it },
                    label = { Text("Upozornit (min)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = isValid,
                onClick = {
                    onAdd(
                        ScheduleEntry(
                            id = System.currentTimeMillis(),
                            subject = subject.trim(),
                            location = location.trim(),
                            dayOfWeek = day,
                            startMinutes = validStart!!,
                            endMinutes = validEnd!!,
                            notifyMinutesBefore = validNotify!!
                        )
                    )
                }
            ) { Text("Přidat") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Zrušit") } }
    )
}

@Composable
private fun DayPicker(day: Int, onDayChange: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text("Den v týdnu")
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(1,2,3,4,5,6,7).forEach { d ->
                Text(
                    text = DaysCz[d].first().toString(), // P, Ú, S, Č, P, S, N
                    modifier = Modifier
                        .clickable { onDayChange(d) }
                        .padding(6.dp),
                    color = if (d == day) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }
        }
        Text(DaysCz[day], style = MaterialTheme.typography.bodySmall)
    }
}
