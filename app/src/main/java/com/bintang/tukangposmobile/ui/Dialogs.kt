package com.bintang.tukangposmobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bintang.tukangposmobile.data.RequestEntity
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleDialog(
    initialHour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
    initialMinute: Int = Calendar.getInstance().get(Calendar.MINUTE),
    initialDays: String? = null,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onConfirm: (hour: Int, minute: Int, daysOfWeek: String?) -> Unit
) {
    var hourText by remember { mutableStateOf(initialHour.toString().padStart(2, '0')) }
    var minuteText by remember { mutableStateOf(initialMinute.toString().padStart(2, '0')) }

    // Parse initial days
    val initialDaysList = initialDays?.split(",")?.mapNotNull { it.trim().toIntOrNull() } ?: emptyList()
    val selectedDays = remember { mutableStateListOf<Int>().apply { addAll(initialDaysList) } }

    val daysMap = mapOf(
        2 to "Mon", 3 to "Tue", 4 to "Wed", 5 to "Thu", 6 to "Fri", 7 to "Sat", 1 to "Sun"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Schedule Request", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("Time", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 8.dp))
                
                // Simple custom time picker for MVP if TimePicker API is too bulky
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = hourText,
                        onValueChange = { 
                            if (it.length <= 2 && it.all { char -> char.isDigit() }) {
                                hourText = it
                            }
                        },
                        modifier = Modifier.weight(1f),
                        label = { Text("Hour") },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                        )
                    )
                    Text(" : ", fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp))
                    OutlinedTextField(
                        value = minuteText,
                        onValueChange = { 
                            if (it.length <= 2 && it.all { char -> char.isDigit() }) {
                                minuteText = it
                            }
                        },
                        modifier = Modifier.weight(1f),
                        label = { Text("Minute") },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                        )
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text("Repeat on Days (Optional)", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 8.dp))
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    daysMap.forEach { (dayInt, dayName) ->
                        val isSelected = selectedDays.contains(dayInt)
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.LightGray)
                                .clickable {
                                    if (isSelected) selectedDays.remove(dayInt) else selectedDays.add(dayInt)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = dayName.take(1),
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else Color.Black,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                if (selectedDays.isEmpty()) {
                    Text("Will only run once.", fontSize = 12.sp, color = Color.Gray, modifier = Modifier.padding(top = 4.dp))
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val finalHour = hourText.toIntOrNull() ?: 0
                val finalMinute = minuteText.toIntOrNull() ?: 0
                val safeHour = finalHour.coerceIn(0, 23)
                val safeMinute = finalMinute.coerceIn(0, 59)
                val daysStr = if (selectedDays.isEmpty()) null else selectedDays.joinToString(",")
                onConfirm(safeHour, safeMinute, daysStr)
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete, colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)) { Text("Delete") }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditScheduleDialog(
    request: RequestEntity,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onConfirm: (url: String, method: String, headers: String, body: String, hour: Int, minute: Int, daysOfWeek: String?) -> Unit
) {
    var urlText by remember { mutableStateOf(request.url) }
    var methodText by remember { mutableStateOf(request.method) }
    var headersText by remember { mutableStateOf(request.headers) }
    var bodyText by remember { mutableStateOf(request.body) }

    val initialHour = request.scheduledHour ?: Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val initialMinute = request.scheduledMinute ?: Calendar.getInstance().get(Calendar.MINUTE)
    var hourText by remember { mutableStateOf(initialHour.toString().padStart(2, '0')) }
    var minuteText by remember { mutableStateOf(initialMinute.toString().padStart(2, '0')) }

    val initialDaysList = request.scheduledDaysOfWeek?.split(",")?.mapNotNull { it.trim().toIntOrNull() } ?: emptyList()
    val selectedDays = remember { mutableStateListOf<Int>().apply { addAll(initialDaysList) } }
    val daysMap = mapOf(2 to "Mon", 3 to "Tue", 4 to "Wed", 5 to "Thu", 6 to "Fri", 7 to "Sat", 1 to "Sun")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Text("Edit Scheduled Request", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Spacer(modifier = Modifier.height(16.dp))

                Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        var expanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = expanded,
                            onExpandedChange = { expanded = !expanded },
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        ) {
                            OutlinedTextField(
                                value = methodText,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Method") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                                modifier = Modifier.menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false }
                            ) {
                                listOf("GET", "POST", "PUT", "DELETE", "PATCH").forEach { selectionOption ->
                                    DropdownMenuItem(
                                        text = { Text(selectionOption) },
                                        onClick = { methodText = selectionOption; expanded = false }
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = urlText,
                            onValueChange = { urlText = it },
                            label = { Text("URL") },
                            modifier = Modifier.weight(2f)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = headersText,
                        onValueChange = { headersText = it },
                        label = { Text("Headers (Key: Value)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = bodyText,
                        onValueChange = { bodyText = it },
                        label = { Text("Body") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Schedule Time", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = hourText,
                            onValueChange = { if (it.length <= 2 && it.all { c -> c.isDigit() }) hourText = it },
                            modifier = Modifier.weight(1f),
                            label = { Text("Hour") },
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                        )
                        Text(" : ", fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp))
                        OutlinedTextField(
                            value = minuteText,
                            onValueChange = { if (it.length <= 2 && it.all { c -> c.isDigit() }) minuteText = it },
                            modifier = Modifier.weight(1f),
                            label = { Text("Minute") },
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Repeat on Days", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        daysMap.forEach { (dayInt, dayName) ->
                            val isSelected = selectedDays.contains(dayInt)
                            Box(
                                modifier = Modifier.size(36.dp).clip(CircleShape).background(if (isSelected) MaterialTheme.colorScheme.primary else Color.LightGray)
                                    .clickable { if (isSelected) selectedDays.remove(dayInt) else selectedDays.add(dayInt) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(dayName.take(1), color = if (isSelected) MaterialTheme.colorScheme.onPrimary else Color.Black, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = onDelete, colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)) { Text("Delete") }
                    Row {
                        TextButton(onClick = onDismiss) { Text("Cancel") }
                        Button(onClick = {
                            val finalHour = hourText.toIntOrNull() ?: 0
                            val finalMinute = minuteText.toIntOrNull() ?: 0
                            val safeHour = finalHour.coerceIn(0, 23)
                            val safeMinute = finalMinute.coerceIn(0, 59)
                            val daysStr = if (selectedDays.isEmpty()) null else selectedDays.joinToString(",")
                            onConfirm(urlText, methodText, headersText, bodyText, safeHour, safeMinute, daysStr)
                        }) {
                            Text("Save Edit")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryDetailDialog(
    request: RequestEntity,
    onDismiss: () -> Unit,
    onLoadToBuilder: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Text("Request Details", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text("Method & URL", fontWeight = FontWeight.SemiBold)
                    Text("${request.method} ${request.url}", color = Color.DarkGray)
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Headers", fontWeight = FontWeight.SemiBold)
                    Text(request.headers.ifBlank { "None" }, color = Color.DarkGray)
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Body", fontWeight = FontWeight.SemiBold)
                    Text(request.body.ifBlank { "None" }, color = Color.DarkGray)
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Response Code", fontWeight = FontWeight.SemiBold)
                    val statusColor = if ((request.responseStatusCode ?: 0) in 200..299) Color(0xFF4CAF50) else Color.Red
                    Text("${request.responseStatusCode ?: "Unknown"}", color = statusColor)
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Response Body", fontWeight = FontWeight.SemiBold)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = request.responseBody ?: "No response",
                            modifier = Modifier.padding(8.dp),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onDismiss) { Text("Close") }
                    Button(onClick = onLoadToBuilder) { Text("Load to Builder") }
                }
            }
        }
    }
}
