package com.aistudio.classroomlms.ui.screens

import androidx.activity.compose.BackHandler
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.classroomlms.data.entity.AcademicEventCategory
import com.aistudio.classroomlms.data.entity.AcademicEventEntity
import com.aistudio.classroomlms.ui.viewmodel.AcademicCalendarViewModel
import com.aistudio.classroomlms.util.BsCalendarCell
import com.aistudio.classroomlms.util.NepaliDateConverter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcademicCalendarScreen(
    onBack: () -> Unit,
    calendarViewModel: AcademicCalendarViewModel = hiltViewModel()
) {
    BackHandler { onBack() }

    val uiState by calendarViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = BS+AD Month Grid, 1 = All Events

    val todayBs = remember { NepaliDateConverter.adToBs(Calendar.getInstance()) }
    var viewBsYear by rememberSaveable { mutableIntStateOf(todayBs?.year ?: 2083) }
    var viewBsMonth by rememberSaveable { mutableIntStateOf(todayBs?.month ?: 1) }
    var selectedAdDate by rememberSaveable {
        mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()))
    }

    LaunchedEffect(uiState.userNotificationMessage) {
        uiState.userNotificationMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            calendarViewModel.clearToast()
        }
    }

    val filteredEvents = remember(uiState.events, uiState.selectedCategory) {
        if (uiState.selectedCategory == null) uiState.events
        else uiState.events.filter { it.category == uiState.selectedCategory }
    }
    val context = LocalContext.current
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { calendarViewModel.importCalendarJson(context, it) }
    }
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        uri?.let { calendarViewModel.exportCalendarJson(context, it) }
    }

    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = {
                    Column {
                        Text("Academic Year & Calendar", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text(
                            "BS + AD Calendar, holidays, exams & events",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/*", "*/*")) }) {
                        Icon(Icons.Default.UploadFile, contentDescription = "Import Calendar JSON")
                    }
                    IconButton(onClick = { exportLauncher.launch("academic_calendar.json") }) {
                        Icon(Icons.Default.Download, contentDescription = "Export Calendar JSON")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    calendarViewModel.openAddEvent(
                        prefillDate = if (selectedTab == 0) selectedAdDate else ""
                    )
                }
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Event")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("BS + AD Month", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("All Events (${uiState.events.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                )
            }

            if (selectedTab == 0) {
                BsAdMonthCalendarTab(
                    bsYear = viewBsYear,
                    bsMonth = viewBsMonth,
                    selectedAdDate = selectedAdDate,
                    events = uiState.events,
                    onPrevMonth = {
                        if (viewBsMonth == 1) {
                            if (viewBsYear > 2070) {
                                viewBsYear -= 1
                                viewBsMonth = 12
                            }
                        } else {
                            viewBsMonth -= 1
                        }
                    },
                    onNextMonth = {
                        if (viewBsMonth == 12) {
                            if (viewBsYear < 2095) {
                                viewBsYear += 1
                                viewBsMonth = 1
                            }
                        } else {
                            viewBsMonth += 1
                        }
                    },
                    onToday = {
                        todayBs?.let {
                            viewBsYear = it.year
                            viewBsMonth = it.month
                        }
                        selectedAdDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                    },
                    onSelectDay = { cell -> selectedAdDate = cell.adDateStr },
                    onAddEventForDay = { calendarViewModel.openAddEvent(selectedAdDate) },
                    onEditEvent = { calendarViewModel.openEditEvent(it) },
                    onDeleteEvent = { calendarViewModel.deleteEvent(it) }
                )
            } else {
                // Compact Category Filter Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = uiState.selectedCategory == null,
                        onClick = { calendarViewModel.selectCategoryFilter(null) },
                        label = { Text("All (${uiState.events.size})", fontSize = 11.sp) },
                        modifier = Modifier.height(30.dp)
                    )
                    AcademicEventCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = uiState.selectedCategory == cat,
                            onClick = { calendarViewModel.selectCategoryFilter(cat) },
                            label = { Text("${cat.emoji} ${cat.displayName}", fontSize = 11.sp) },
                            modifier = Modifier.height(30.dp)
                        )
                    }
                }

                if (filteredEvents.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("No Academic Events Planned", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Add holidays, festival breaks, or exam windows. Upcoming dates automatically appear in your Morning Briefing.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredEvents, key = { it.id }) { event ->
                            AcademicEventCard(
                                event = event,
                                onEdit = { calendarViewModel.openEditEvent(event) },
                                onDelete = { calendarViewModel.deleteEvent(event) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (uiState.isAddEditDialogOpen) {
        AddEditAcademicEventDialog(
            initialEvent = uiState.editingEvent,
            prefillDate = uiState.prefillDate,
            onDismiss = { calendarViewModel.closeDialog() },
            onSave = { event -> calendarViewModel.saveEvent(event) }
        )
    }
}

@Composable
private fun BsAdMonthCalendarTab(
    bsYear: Int,
    bsMonth: Int,
    selectedAdDate: String,
    events: List<AcademicEventEntity>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToday: () -> Unit,
    onSelectDay: (BsCalendarCell) -> Unit,
    onAddEventForDay: () -> Unit,
    onEditEvent: (AcademicEventEntity) -> Unit,
    onDeleteEvent: (AcademicEventEntity) -> Unit
) {
    val cells = remember(bsYear, bsMonth) {
        NepaliDateConverter.buildBsMonthGrid(bsYear, bsMonth)
    }
    val bsMonthName = NepaliDateConverter.nepaliMonthsDevanagari.getOrElse(bsMonth - 1) { "" }
    val bsYearDeva = NepaliDateConverter.toDevanagariDigits(bsYear.toString())

    val adRangeLabel = remember(cells) {
        if (cells.isEmpty()) ""
        else {
            val iso = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val mmmY = SimpleDateFormat("MMM yyyy", Locale.US)
            val first = runCatching { iso.parse(cells.first().adDateStr)?.let { mmmY.format(it) } }.getOrNull() ?: ""
            val last = runCatching { iso.parse(cells.last().adDateStr)?.let { mmmY.format(it) } }.getOrNull() ?: ""
            if (first == last) first else "$first / $last"
        }
    }

    val leadingBlanks = (cells.firstOrNull()?.dayOfWeekIndex ?: Calendar.SUNDAY) - Calendar.SUNDAY
    val gridSlots: List<BsCalendarCell?> = remember(cells, leadingBlanks) {
        List(leadingBlanks) { null } + cells
    }
    val weeks = remember(gridSlots) { gridSlots.chunked(7) }
    val dayHeaders = listOf("आइत", "सोम", "मंगल", "बुध", "बिही", "शुक्र", "शनि")

    val selectedDayEvents = remember(events, selectedAdDate) {
        events.filter { selectedAdDate >= it.startDate && selectedAdDate <= it.endDate }
    }
    val selectedBsLabel = remember(selectedAdDate) {
        NepaliDateConverter.adDateStringToBsDevanagari(selectedAdDate, includeWeekday = true)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Month Header + Navigation
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = onPrevMonth, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous BS Month")
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$bsMonthName $bsYearDeva (वि.सं.)",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (adRangeLabel.isNotBlank()) {
                                Text(
                                    text = adRangeLabel,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                onClick = onToday,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text("Today", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            IconButton(onClick = onNextMonth, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next BS Month")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Weekday headers
                    Row(modifier = Modifier.fillMaxWidth()) {
                        dayHeaders.forEachIndexed { idx, label ->
                            Text(
                                text = label,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (idx == 6) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // 7-Column BS + AD Day Cells
                    weeks.forEach { week ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            for (i in 0 until 7) {
                                val cell = week.getOrNull(i)
                                if (cell == null) {
                                    Spacer(modifier = Modifier.weight(1f).height(48.dp))
                                } else {
                                    val dayEvents = events.filter { cell.adDateStr >= it.startDate && cell.adDateStr <= it.endDate }
                                    val isHoliday = cell.dayOfWeekIndex == Calendar.SATURDAY ||
                                        dayEvents.any {
                                            it.category == AcademicEventCategory.HOLIDAY ||
                                                it.category == AcademicEventCategory.FESTIVAL_BREAK
                                        }
                                    val isSelected = cell.adDateStr == selectedAdDate

                                    val bgColor = when {
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        cell.isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                        dayEvents.isNotEmpty() -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
                                        else -> Color.Transparent
                                    }
                                    val bsTextColor = when {
                                        isSelected -> MaterialTheme.colorScheme.onPrimary
                                        isHoliday -> MaterialTheme.colorScheme.error
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                    val adTextColor = when {
                                        isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(bgColor)
                                            .then(
                                                if (cell.isToday && !isSelected) {
                                                    Modifier.border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .clickable { onSelectDay(cell) }
                                            .padding(vertical = 3.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = NepaliDateConverter.toDevanagariDigits(cell.bsDay.toString()),
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = bsTextColor,
                                                lineHeight = 14.sp
                                            )
                                            Text(
                                                text = cell.adShortLabel,
                                                fontSize = 8.5.sp,
                                                color = adTextColor,
                                                lineHeight = 10.sp
                                            )
                                            if (dayEvents.isNotEmpty()) {
                                                Spacer(modifier = Modifier.height(1.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                            else if (isHoliday) MaterialTheme.colorScheme.error
                                                            else MaterialTheme.colorScheme.primary
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Selected Day Panel
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (selectedBsLabel.isNotBlank()) "$selectedBsLabel (वि.सं.)" else selectedAdDate,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "AD: $selectedAdDate",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedButton(
                    onClick = onAddEventForDay,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Event", fontSize = 11.sp)
                }
            }
        }

        if (selectedDayEvents.isEmpty()) {
            item {
                Text(
                    text = "No events or holidays on this date.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        } else {
            items(selectedDayEvents, key = { "day_${it.id}" }) { ev ->
                AcademicEventCard(
                    event = ev,
                    onEdit = { onEditEvent(ev) },
                    onDelete = { onDeleteEvent(ev) }
                )
            }
        }
    }
}

@Composable
private fun AcademicEventCard(
    event: AcademicEventEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val bsStart = remember(event.startDate) {
        NepaliDateConverter.adDateStringToBsDevanagari(event.startDate, includeWeekday = false)
    }
    val bsEnd = remember(event.endDate) {
        if (event.endDate != event.startDate) {
            NepaliDateConverter.adDateStringToBsDevanagari(event.endDate, includeWeekday = false)
        } else {
            ""
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${event.category.emoji} ${event.title}",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        maxLines = 1
                    )
                    if (event.academicYearLabel.isNotBlank()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = event.academicYearLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                val adRange = if (event.endDate != event.startDate) {
                    "${event.startDate} → ${event.endDate}"
                } else {
                    event.startDate
                }
                val bsRange = when {
                    bsStart.isBlank() -> ""
                    bsEnd.isNotBlank() -> "$bsStart – $bsEnd"
                    else -> bsStart
                }

                Text(
                    text = if (bsRange.isNotBlank()) "$bsRange (वि.सं.)  •  $adRange" else adRange,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.primary
                )

                if (event.notes.isNotBlank()) {
                    Text(
                        text = event.notes,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddEditAcademicEventDialog(
    initialEvent: AcademicEventEntity?,
    prefillDate: String = "",
    onDismiss: () -> Unit,
    onSave: (AcademicEventEntity) -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false } }
    val defaultDate = remember(prefillDate) { prefillDate.ifBlank { dateFormat.format(Date()) } }

    var title by remember { mutableStateOf(initialEvent?.title.orEmpty()) }
    var category by remember { mutableStateOf(initialEvent?.category ?: AcademicEventCategory.HOLIDAY) }
    var startDate by remember { mutableStateOf(initialEvent?.startDate ?: defaultDate) }
    var endDate by remember { mutableStateOf(initialEvent?.endDate ?: defaultDate) }
    var academicYearLabel by remember { mutableStateOf(initialEvent?.academicYearLabel ?: "२०८३ / 2026-27") }
    var notes by remember { mutableStateOf(initialEvent?.notes.orEmpty()) }

    val startValid = remember(startDate) { runCatching { dateFormat.parse(startDate) }.getOrNull() != null }
    val endValid = remember(endDate) { runCatching { dateFormat.parse(endDate) }.getOrNull() != null }

    AlertDialog(
        modifier = Modifier.imePadding(),
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialEvent == null) "Add Academic Calendar Event" else "Edit Academic Event",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Event / Holiday Title *") },
                    placeholder = { Text("e.g. Dashain Break, First Terminal Exam") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Category", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AcademicEventCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text("${cat.emoji} ${cat.displayName}", fontSize = 11.sp) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startDate,
                        onValueChange = { startDate = it },
                        label = { Text("Start (YYYY-MM-DD)") },
                        isError = !startValid,
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endDate,
                        onValueChange = { endDate = it },
                        label = { Text("End (YYYY-MM-DD)") },
                        isError = !endValid,
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                val bsPreview = remember(startDate) {
                    if (startValid) NepaliDateConverter.adDateStringToBsDevanagari(startDate, includeWeekday = true) else ""
                }
                if (bsPreview.isNotBlank()) {
                    Text(
                        text = "BS: $bsPreview",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                OutlinedTextField(
                    value = academicYearLabel,
                    onValueChange = { academicYearLabel = it },
                    label = { Text("Academic Year") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val normalizedEnd = if (endDate < startDate) startDate else endDate
                    onSave(
                        AcademicEventEntity(
                            id = initialEvent?.id ?: 0L,
                            title = title.trim(),
                            category = category,
                            startDate = startDate.trim(),
                            endDate = normalizedEnd.trim(),
                            notes = notes.trim(),
                            academicYearLabel = academicYearLabel.trim()
                        )
                    )
                },
                enabled = title.isNotBlank() && startValid && endValid
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
