package com.bintang.tukangposmobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bintang.tukangposmobile.data.RequestEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: MainViewModel) {
    val tabs = listOf("Request", "History", "Scheduled")
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val coroutineScope = rememberCoroutineScope()
    
    val selectedIds = remember { mutableStateListOf<Long>() }
    val historyList by viewModel.history.collectAsState(initial = emptyList())
    val scheduledList by viewModel.scheduledRequests.collectAsState(initial = emptyList())

    // Clear selection when changing tabs
    LaunchedEffect(pagerState.currentPage) {
        selectedIds.clear()
    }

    Scaffold(
        topBar = {
            if (selectedIds.isNotEmpty()) {
                TopAppBar(
                    title = { Text("${selectedIds.size} Selected") },
                    navigationIcon = {
                        IconButton(onClick = { selectedIds.clear() }) {
                            Text("✖", fontSize = 20.sp, color = MaterialTheme.colorScheme.onPrimary)
                        }
                    },
                    actions = {
                        TextButton(onClick = {
                            if (pagerState.currentPage == 1) {
                                selectedIds.clear()
                                selectedIds.addAll(historyList.map { it.id })
                            } else if (pagerState.currentPage == 2) {
                                selectedIds.clear()
                                selectedIds.addAll(scheduledList.map { it.id })
                            }
                        }) {
                            Text("Select All", color = MaterialTheme.colorScheme.onPrimary)
                        }
                        IconButton(onClick = {
                            if (pagerState.currentPage == 1) {
                                viewModel.deleteHistory(selectedIds.toSet())
                            } else if (pagerState.currentPage == 2) {
                                viewModel.deleteScheduled(selectedIds.toSet())
                            }
                            selectedIds.clear()
                        }) {
                            Text("🗑️", fontSize = 20.sp)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary,
                        navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                        actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            } else {
                TopAppBar(
                    title = { Text("Tukang Pos Mobile", fontWeight = FontWeight.Bold) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }
    ) { paddingValues ->
        Column(modifier = Modifier.padding(paddingValues)) {
            TabRow(selectedTabIndex = pagerState.currentPage) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = pagerState.currentPage == index,
                        onClick = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(index)
                            }
                        },
                        text = { Text(title) }
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                when (page) {
                    0 -> RequestTab(viewModel)
                    1 -> HistoryTab(viewModel, historyList, selectedIds)
                    2 -> ScheduledTab(viewModel, scheduledList, selectedIds)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RequestTab(viewModel: MainViewModel) {
    val url by viewModel.url.collectAsState()
    val method by viewModel.method.collectAsState()
    val headers by viewModel.headers.collectAsState()
    val body by viewModel.body.collectAsState()
    val responseStatusCode by viewModel.responseStatusCode.collectAsState()
    val responseBody by viewModel.responseBody.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    var showScheduleDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            var expanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded },
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            ) {
                OutlinedTextField(
                    value = method,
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
                            onClick = {
                                viewModel.updateMethod(selectionOption)
                                expanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = url,
                onValueChange = { viewModel.updateUrl(it) },
                label = { Text("URL") },
                modifier = Modifier.weight(2f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        
        OutlinedTextField(
            value = headers,
            onValueChange = { viewModel.updateHeaders(it) },
            label = { Text("Headers (Key: Value)") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = body,
            onValueChange = { viewModel.updateBody(it) },
            label = { Text("Body") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 4
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Button(
                onClick = { viewModel.sendRequest() },
                enabled = !isLoading,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            ) {
                Text(if (isLoading) "Sending..." else "Send")
            }
            
            OutlinedButton(
                onClick = { showScheduleDialog = true },
                modifier = Modifier.weight(1f).padding(start = 8.dp)
            ) {
                Text("Schedule")
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text("Response", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        
        if (responseStatusCode != null) {
            val statusColor = if (responseStatusCode in 200..299) Color(0xFF4CAF50) else Color.Red
            Text("Status: $responseStatusCode", color = statusColor, fontWeight = FontWeight.Bold)
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = MaterialTheme.shapes.medium
        ) {
            Text(
                text = responseBody ?: "No response",
                modifier = Modifier.padding(16.dp),
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
            )
        }
    }

    if (showScheduleDialog) {
        ScheduleDialog(
            onDismiss = { showScheduleDialog = false },
            onConfirm = { hour, minute, daysOfWeek ->
                viewModel.scheduleRequest(hour, minute, daysOfWeek)
                showScheduleDialog = false
            }
        )
    }
}

@Composable
fun HistoryTab(
    viewModel: MainViewModel,
    historyList: List<RequestEntity>,
    selectedIds: MutableList<Long>
) {
    var selectedItem by remember { mutableStateOf<RequestEntity?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(historyList) { item ->
                RequestItemCard(
                    item = item,
                    isSelected = selectedIds.contains(item.id),
                    onCheckedChange = { checked ->
                        if (checked) selectedIds.add(item.id) else selectedIds.remove(item.id)
                    },
                    onClick = { selectedItem = item }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    selectedItem?.let { item ->
        HistoryDetailDialog(
            request = item,
            onDismiss = { selectedItem = null },
            onLoadToBuilder = {
                viewModel.loadRequestFromHistory(item)
                selectedItem = null
            }
        )
    }
}

@Composable
fun ScheduledTab(
    viewModel: MainViewModel,
    scheduledList: List<RequestEntity>,
    selectedIds: MutableList<Long>
) {
    var selectedItem by remember { mutableStateOf<RequestEntity?>(null) }
    
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(scheduledList) { item ->
                RequestItemCard(
                    item = item,
                    isSelected = selectedIds.contains(item.id),
                    onCheckedChange = { checked ->
                        if (checked) selectedIds.add(item.id) else selectedIds.remove(item.id)
                    },
                    onClick = { selectedItem = item }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    selectedItem?.let { item ->
        EditScheduleDialog(
            request = item,
            onDismiss = { selectedItem = null },
            onDelete = {
                viewModel.cancelScheduledRequest(item)
                selectedItem = null
            },
            onConfirm = { url, method, headers, body, hour, minute, daysOfWeek ->
                viewModel.editScheduledRequest(item, url, method, headers, body, hour, minute, daysOfWeek)
                selectedItem = null
            }
        )
    }
}

@Composable
fun RequestItemCard(
    item: RequestEntity,
    isSelected: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(item.method, fontWeight = FontWeight.Bold)
                    val color = when (item.status) {
                        "SUCCESS" -> Color(0xFF4CAF50)
                        "ERROR" -> Color.Red
                        else -> Color.Gray
                    }
                    Text(item.status, color = color, fontWeight = FontWeight.Bold)
                }
                Text(item.url, fontSize = 14.sp, color = Color.Gray, maxLines = 1)
                Spacer(modifier = Modifier.height(4.dp))
                val sdf = SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault())
                Text(sdf.format(Date(if (item.isScheduled && item.status == "SCHEDULED") item.scheduleTime ?: 0 else item.executedAt)), fontSize = 12.sp)
            }
            Checkbox(
                checked = isSelected,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}
