package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Event
import com.example.data.model.Habit
import com.example.ui.components.BlurRadialGlow
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassTactileButton
import com.example.ui.components.GlowingFAB
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.graphicsLayer
import com.example.ui.viewmodel.CalendarHelper
import com.example.ui.viewmodel.CalendarViewModel
import com.example.ui.viewmodel.SimpleDate
import com.example.ui.viewmodel.ViewMode
import com.example.ui.viewmodel.WeatherInfo
import kotlinx.coroutines.launch

enum class MainTab {
    Calendar, Habits, AiCoach
}

@OptIn(ExperimentalAnimationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CalendarDashboard(viewModel: CalendarViewModel) {
    // Collect Flow states using lifecycle-safe extension
    val currentYear by viewModel.currentYear.collectAsStateWithLifecycle()
    val currentMonth by viewModel.currentMonth.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val viewMode by viewModel.viewMode.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val allHabits by viewModel.allHabits.collectAsStateWithLifecycle()
    val eventsByDate by viewModel.eventsOfSelectedDate.collectAsStateWithLifecycle()
    val accentColorHex by viewModel.accentThemeColorHex.collectAsStateWithLifecycle()
    val aiSuggestions by viewModel.aiSuggestions.collectAsStateWithLifecycle()
    val aiLoading by viewModel.aiLoading.collectAsStateWithLifecycle()
    val weatherState by viewModel.weatherState.collectAsStateWithLifecycle()

    val accentColor = remember(accentColorHex) { Color(android.graphics.Color.parseColor(accentColorHex)) }
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    // Navigation and state controllers
    var activeTab by remember { mutableStateOf(MainTab.Calendar) }
    var isSearchActive by remember { mutableStateOf(false) }
    
    // Bottom Sheet panel overlay states
    var showAddEventSheet by remember { mutableStateOf(false) }
    var showAddHabitSheet by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Cosmic Background Gradient & Glow Orbs
        BlurRadialGlow(
            primaryGlowColor = accentColor,
            secondaryGlowColor = Color(0xFF4F46E5) // Elegant Dark Indigo Depth
        )

        // 2. Main Scrollable Container
        Scaffold(
            containerColor = Color.Transparent, // Support glass bleed-through
            contentWindowInsets = WindowInsets.safeDrawing,
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 80.dp) // Leave exact space for floating navigation bar
                ) {
                    // Category Top Header Row
                    DashboardHeader(
                        viewModel = viewModel,
                        accentColor = accentColor,
                        isSearchActive = isSearchActive,
                        searchQuery = searchQuery,
                        onToggleSearch = {
                            isSearchActive = !isSearchActive
                            if (!isSearchActive) viewModel.setSearchQuery("")
                        },
                        onSearchQueryChanged = { viewModel.setSearchQuery(it) }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    if (isSearchActive && searchQuery.trim().isNotEmpty()) {
                        // Search View Overlay (Filtered events)
                        SearchResultsList(
                            searchResults = searchResults,
                            accentColor = accentColor,
                            onEventClick = { viewModel.selectDate(SimpleDate(it.startYear, it.startMonth, it.startDay)) },
                            onDeleteEvent = { viewModel.deleteEvent(it) }
                        )
                    } else {
                        // Regular tab switching animation
                        AnimatedContent(
                            targetState = activeTab,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(300)) togetherWith
                                        fadeOut(animationSpec = tween(300))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            label = "tab_content"
                        ) { tab ->
                            when (tab) {
                                MainTab.Calendar -> {
                                    CalendarViewSection(
                                        viewModel = viewModel,
                                        currentYear = currentYear,
                                        currentMonth = currentMonth,
                                        selectedDate = selectedDate,
                                        viewMode = viewMode,
                                        events = eventsByDate,
                                        weatherState = weatherState,
                                        accentColor = accentColor
                                    )
                                }
                                MainTab.Habits -> {
                                    HabitsViewSection(
                                        habits = allHabits,
                                        selectedDate = selectedDate,
                                        accentColor = accentColor,
                                        onToggleCompletion = { habit ->
                                            viewModel.toggleHabitCompletion(habit, selectedDate)
                                        },
                                        onAddHabitClick = { showAddHabitSheet = true },
                                        onDeleteHabit = { viewModel.deleteHabit(it) }
                                    )
                                }
                                MainTab.AiCoach -> {
                                    AiCoachViewSection(
                                        aiSuggestions = aiSuggestions,
                                        aiLoading = aiLoading,
                                        accentColor = accentColor,
                                        onRequestSuggestions = { viewModel.suggestTodaySchedule() }
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Floating Action Button aligned symmetrically in lower right
                if (activeTab == MainTab.Calendar && !isSearchActive) {
                    GlowingFAB(
                        onClick = { showAddEventSheet = true },
                        icon = Icons.Default.Add,
                        accentColor = accentColor,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 20.dp, bottom = 100.dp),
                        testTag = "add_event_fab"
                    )
                }

                // 4. Integrated Premium Glass Navigation Bar (Aligned bottom mid)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GlassNavigationBar(
                        activeTab = activeTab,
                        accentColor = accentColor,
                        onTabSelected = { activeTab = it }
                    )
                }

                // 5. Immersive Slideup absolute overlays for Forms
                if (showAddEventSheet) {
                    AddEventOverlaySheet(
                        accentColor = accentColor,
                        selectedDate = selectedDate,
                        onDismiss = { showAddEventSheet = false },
                        onSave = { title, desc, h, m, dur, category, hex ->
                            viewModel.addEvent(
                                title = title,
                                description = desc,
                                year = selectedDate.year,
                                month = selectedDate.month,
                                day = selectedDate.day,
                                hour = h,
                                minute = m,
                                duration = dur,
                                category = category,
                                colorHex = hex
                            )
                            showAddEventSheet = false
                        }
                    )
                }

                if (showAddHabitSheet) {
                    AddHabitOverlaySheet(
                        accentColor = accentColor,
                        onDismiss = { showAddHabitSheet = false },
                        onSave = { name, icon, hex ->
                            viewModel.addHabit(name, icon, hex)
                            showAddHabitSheet = false
                        }
                    )
                }
            }
        }
    }
}

// ========================== TOP HEADER SECTION ==========================

@Composable
fun DashboardHeader(
    viewModel: CalendarViewModel,
    accentColor: Color,
    isSearchActive: Boolean,
    searchQuery: String,
    onToggleSearch: () -> Unit,
    onSearchQueryChanged: (String) -> Unit
) {
    val presetColors = listOf(
        "#06B6D4", // Cyber Cyan
        "#4F46E5", // Elegant Indigo
        "#10B981", // Emerald Mint
        "#F59E0B", // Golden Amber
        "#EC4899"  // Rose Pink
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "AURA PRODUCTIVE",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    color = Color.White.copy(alpha = 0.5f)
                )
                Text(
                    text = "Cognitive OS",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
            }

            // Quick Accent Theme Selectors
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presetColors.forEach { hex ->
                    val color = Color(android.graphics.Color.parseColor(hex))
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (hex.equals(
                                        String.format(
                                            "#%06X",
                                            0xFFFFFF and viewModel.accentThemeColorHex.value.let {
                                                android.graphics.Color.parseColor(it)
                                            }
                                        ), ignoreCase = true
                                    )) 2.dp else 0.dp,
                                color = Color.White,
                                shape = CircleShape
                            )
                            .clickable { viewModel.setAccentThemeHex(hex) }
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                IconButton(
                    onClick = onToggleSearch,
                    modifier = Modifier
                        .size(36.dp)
                        .background(Color.White.copy(alpha = 0.08f), CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape)
                ) {
                    Icon(
                        imageVector = if (isSearchActive) Icons.Default.Close else Icons.Default.Search,
                        contentDescription = "Search Selector",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Search Input field when active
        AnimatedVisibility(
            visible = isSearchActive,
            enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChanged,
                placeholder = { Text("Search title, tag or priorities...", color = Color.Gray) },
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Query", tint = accentColor) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                    focusedContainerColor = Color.White.copy(alpha = 0.04f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.02f)
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { /* Done */ }),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .testTag("search_text_input")
            )
        }
    }
}

// ========================== NAVIGATION BAR SECTION ==========================

@Composable
fun GlassNavigationBar(
    activeTab: MainTab,
    accentColor: Color,
    onTabSelected: (MainTab) -> Unit
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp),
        cornerRadius = 24.dp,
        borderWidth = 1.dp
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            GlassTactileButton(
                onClick = { onTabSelected(MainTab.Calendar) },
                isSelected = activeTab == MainTab.Calendar,
                selectedColor = accentColor,
                testTag = "tab_calendar",
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = "Calendar",
                    tint = if (activeTab == MainTab.Calendar) accentColor else Color.White.copy(alpha = 0.6f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                if (activeTab == MainTab.Calendar) {
                    Text(
                        "Calendar",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            GlassTactileButton(
                onClick = { onTabSelected(MainTab.Habits) },
                isSelected = activeTab == MainTab.Habits,
                selectedColor = accentColor,
                testTag = "tab_habits",
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Repeat,
                    contentDescription = "Routines",
                    tint = if (activeTab == MainTab.Habits) accentColor else Color.White.copy(alpha = 0.6f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                if (activeTab == MainTab.Habits) {
                    Text(
                        "Habits",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            GlassTactileButton(
                onClick = { onTabSelected(MainTab.AiCoach) },
                isSelected = activeTab == MainTab.AiCoach,
                selectedColor = accentColor,
                testTag = "tab_ai",
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = "AI Suggestions",
                    tint = if (activeTab == MainTab.AiCoach) accentColor else Color.White.copy(alpha = 0.6f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                if (activeTab == MainTab.AiCoach) {
                    Text(
                        "AI Coach",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

// ========================== CALENDAR SUB-VIEW SECTION ==========================

@Composable
fun CalendarViewSection(
    viewModel: CalendarViewModel,
    currentYear: Int,
    currentMonth: Int,
    selectedDate: SimpleDate,
    viewMode: ViewMode,
    events: List<Event>,
    weatherState: WeatherInfo,
    accentColor: Color
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        // Toggle view calendar modes & Month Arrow Controller
        CalendarController(
            viewModel = viewModel,
            currentYear = currentYear,
            currentMonth = currentMonth,
            viewMode = viewMode,
            accentColor = accentColor
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Selected view grid layout
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.3f)
        ) {
            AnimatedContent(
                targetState = viewMode,
                transitionSpec = {
                    slideInVertically(animationSpec = tween(300)) + fadeIn() togetherWith
                            slideOutVertically(animationSpec = tween(300)) + fadeOut()
                },
                label = "calendar_grids"
            ) { mode ->
                when (mode) {
                    ViewMode.Month -> {
                        MonthlyGrid(
                            year = currentYear,
                            month = currentMonth,
                            selectedDate = selectedDate,
                            accentColor = accentColor,
                            onDateSelected = { viewModel.selectDate(it) }
                        )
                    }
                    else -> { // Week view representation
                        WeeklyGrid(
                            selectedDate = selectedDate,
                            accentColor = accentColor,
                            onDateSelected = { viewModel.selectDate(it) }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Weather integration & list counts
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${CalendarHelper.MONTH_NAMES[selectedDate.month - 1]} ${selectedDate.day}, ${selectedDate.year}",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            // Futuristic micro Weather Widget
            GlassCard(
                modifier = Modifier
                    .wrapContentSize(),
                cornerRadius = 14.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = when (weatherState.icon) {
                            "Sunny" -> Icons.Default.WbSunny
                            "Rainy" -> Icons.Default.Check
                            "Windy" -> Icons.Default.Timer
                            "Stormy" -> Icons.Default.AutoAwesome
                            else -> Icons.Default.WbSunny
                        },
                        contentDescription = "Weather type",
                        tint = accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "${weatherState.temp} | ${weatherState.condition}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Agenda items detail lists
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (events.isEmpty()) {
                EmptyEventsLayout(accentColor)
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(events, key = { it.id }) { event ->
                        AgendaEventCard(
                            event = event,
                            accentColor = accentColor,
                            onToggleComplete = { viewModel.toggleEventCompletion(event) },
                            onDelete = { viewModel.deleteEvent(event) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CalendarController(
    viewModel: CalendarViewModel,
    currentYear: Int,
    currentMonth: Int,
    viewMode: ViewMode,
    accentColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Month Switcher controls (Left side)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = { viewModel.prevMonth() },
                modifier = Modifier
                    .size(32.dp)
                    .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(10.dp))
            ) {
                Icon(Icons.Default.ChevronLeft, contentDescription = "Prev Month", tint = Color.White)
            }

            Text(
                text = "${CalendarHelper.MONTH_NAMES[currentMonth - 1]} $currentYear",
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                color = Color.White,
                modifier = Modifier.widthIn(min = 100.dp),
                textAlign = TextAlign.Center
            )

            IconButton(
                onClick = { viewModel.nextMonth() },
                modifier = Modifier
                    .size(32.dp)
                    .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(10.dp))
            ) {
                Icon(Icons.Default.ChevronRight, contentDescription = "Next Month", tint = Color.White)
            }
        }

        // Mode switchers (Month / Week toggle)
        Row(
            modifier = Modifier
                .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(14.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(ViewMode.Month, ViewMode.Week).forEach { mode ->
                val active = viewMode == mode
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) accentColor.copy(alpha = 0.25f) else Color.Transparent)
                        .border(
                            width = 1.dp,
                            color = if (active) accentColor.copy(alpha = 0.4f) else Color.Transparent,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { viewModel.setViewMode(mode) }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = mode.name,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) Color.White else Color.White.copy(alpha = 0.6f)
                    )
                }
            }

            // Today Fast Return Selector button
            IconButton(
                onClick = { viewModel.goToToday() },
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.08f))
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = "Today button selector",
                    tint = accentColor,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
fun MonthlyGrid(
    year: Int,
    month: Int,
    selectedDate: SimpleDate,
    accentColor: Color,
    onDateSelected: (SimpleDate) -> Unit
) {
    val cells = remember(year, month) { CalendarHelper.getCalendarGrid(year, month) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Week headers Mon-Sun
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
            CalendarHelper.DAY_NAMES.forEach { name ->
                Text(
                    text = name.substring(0, 1),
                    color = Color.White.copy(alpha = 0.35f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
            }
        }

        // Dates grid cells
        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(cells.size) { index ->
                val cell = cells[index]
                val thisDate = SimpleDate(cell.year, cell.month, cell.day)
                val isSelected = selectedDate == thisDate

                val scaleAnimation by animateFloatAsState(
                    targetValue = if (isSelected) 1.05f else 1.0f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                )

                GlassCard(
                    modifier = Modifier
                        .aspectRatio(1f)
                        .graphicsLayer(scaleX = scaleAnimation, scaleY = scaleAnimation)
                        .clickable { onDateSelected(thisDate) },
                    cornerRadius = 14.dp,
                    borderWidth = if (isSelected) 1.5.dp else 1.dp,
                    accentGlowColor = if (isSelected) accentColor else Color.Transparent,
                    glowIntensity = 0.3f
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = cell.day.toString(),
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.Black else FontWeight.Medium,
                            color = when {
                                isSelected -> Color.White
                                cell.isCurrentMonth -> Color.White.copy(alpha = 0.9f)
                                else -> Color.White.copy(alpha = 0.25f)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WeeklyGrid(
    selectedDate: SimpleDate,
    accentColor: Color,
    onDateSelected: (SimpleDate) -> Unit
) {
    val cells = remember(selectedDate) {
        CalendarHelper.getWeekGrid(selectedDate.year, selectedDate.month, selectedDate.day)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        cells.forEach { cell ->
            val thisDate = SimpleDate(cell.year, cell.month, cell.day)
            val isSelected = selectedDate == thisDate
            val dayName = CalendarHelper.DAY_NAMES[CalendarHelper.getDayOfWeekOfFirst(cell.year, cell.month).let { first ->
                (first + cell.day - 1) % 7
            }]

            GlassCard(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable { onDateSelected(thisDate) },
                cornerRadius = 16.dp,
                borderWidth = if (isSelected) 1.5.dp else 1.dp,
                accentGlowColor = if (isSelected) accentColor else Color.Transparent,
                glowIntensity = 0.2f
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = dayName,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) accentColor else Color.White.copy(alpha = 0.4f)
                    )
                    Text(
                        text = cell.day.toString(),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                }
            }
        }
    }
}

// ========================== EVENT CARDS LIST SECTIONS ==========================

@Composable
fun AgendaEventCard(
    event: Event,
    accentColor: Color,
    onToggleComplete: () -> Unit,
    onDelete: () -> Unit
) {
    val eventColor = remember(event.colorHex) {
        try {
            Color(android.graphics.Color.parseColor(event.colorHex))
        } catch (_: Exception) {
            accentColor
        }
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth(),
        cornerRadius = 20.dp,
        accentGlowColor = eventColor,
        glowIntensity = 0.08f
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Priority Tag Category color band
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(eventColor)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = event.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (event.isCompleted) Color.White.copy(alpha = 0.4f) else Color.White,
                        textDecoration = if (event.isCompleted) TextDecoration.LineThrough else null,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "[${event.category}]",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = eventColor.copy(alpha = 0.8f)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                if (event.description.isNotEmpty()) {
                    Text(
                        text = event.description,
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.5f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = "Time slot",
                        tint = Color.White.copy(alpha = 0.3f),
                        modifier = Modifier.size(10.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = String.format("%02d:%02d (%d min)", event.startHour, event.startMinute, event.durationMinutes),
                        fontSize = 10.sp,
                        color = Color.White.copy(alpha = 0.4f)
                    )
                }
            }

            // Checks Action Checkbox
            IconButton(onClick = onToggleComplete) {
                Icon(
                    imageVector = if (event.isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = "Tag Completed",
                    tint = if (event.isCompleted) eventColor else Color.White.copy(alpha = 0.2f),
                    modifier = Modifier.size(24.dp)
                )
            }

            // Delete Action Checkbox
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete Event",
                    tint = Color.White.copy(alpha = 0.3f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun EmptyEventsLayout(accentColor: Color) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.AutoAwesome,
            contentDescription = "Zen Empty",
            tint = accentColor.copy(alpha = 0.3f),
            modifier = Modifier.size(44.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            "Clear Frequency",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            "No agendas declared yet.",
            fontSize = 11.sp,
            color = Color.White.copy(alpha = 0.4f)
        )
    }
}

// ========================== HABIT TRACKER TAB SECTIONS ==========================

@Composable
fun HabitsViewSection(
    habits: List<Habit>,
    selectedDate: SimpleDate,
    accentColor: Color,
    onToggleCompletion: (Habit) -> Unit,
    onAddHabitClick: () -> Unit,
    onDeleteHabit: (Habit) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "Mindful Habits",
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                color = Color.White
            )

            // Trigger Add Habit sheet Button
            GlassTactileButton(
                onClick = onAddHabitClick,
                selectedColor = accentColor
            ) {
                Icon(Icons.Default.Add, contentDescription = "New Habit", tint = Color.White, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Routine", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (habits.isEmpty()) {
            EmptyHabitsState(accentColor)
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(habits) { habit ->
                    val dateKey = selectedDate.toString()
                    val completedList = habit.completedDates.split(";").filter { it.isNotEmpty() }
                    val isDoneToday = completedList.contains(dateKey)
                    val habitColor = remember(habit.colorHex) {
                        try {
                            Color(android.graphics.Color.parseColor(habit.colorHex))
                        } catch (_: Exception) {
                            accentColor
                        }
                    }

                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 20.dp,
                        accentGlowColor = habitColor,
                        glowIntensity = 0.05f
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // Symbol Icon tag representation
                                IconButton(
                                    onClick = { /* Decor only */ },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(habitColor.copy(alpha = 0.15f), CircleShape)
                                        .border(1.dp, habitColor.copy(alpha = 0.3f), CircleShape)
                                ) {
                                    Icon(
                                        imageVector = when (habit.icon) {
                                            "water" -> Icons.Default.WbSunny
                                            "fit" -> Icons.Default.FitnessCenter
                                            "atm" -> Icons.Default.LocalAtm
                                            "star" -> Icons.Default.Star
                                            else -> Icons.Default.Star
                                        },
                                        contentDescription = "Habit Icon",
                                        tint = habitColor
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column {
                                    Text(
                                        text = habit.name,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = "streak",
                                            tint = Color(0xFFFF9100),
                                            modifier = Modifier.size(10.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            "${habit.streak} day streak",
                                            fontSize = 10.sp,
                                            color = Color.White.copy(alpha = 0.5f)
                                        )
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                // Dynamic Complete Circle
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(if (isDoneToday) habitColor else Color.White.copy(alpha = 0.05f))
                                        .border(1.dp, if (isDoneToday) Color.Transparent else Color.White.copy(alpha = 0.20f), CircleShape)
                                        .clickable { onToggleCompletion(habit) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Mark Habit completion",
                                        tint = if (isDoneToday) Color.Black else Color.White.copy(alpha = 0.3f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }

                                IconButton(onClick = { onDeleteHabit(habit) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete Habit", tint = Color.White.copy(alpha = 0.2f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyHabitsState(accentColor: Color) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.Repeat,
            contentDescription = "Routine Empty",
            tint = accentColor.copy(alpha = 0.3f),
            modifier = Modifier.size(44.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            "Consistence Mode Status",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            "No atomic habits configured.",
            fontSize = 11.sp,
            color = Color.White.copy(alpha = 0.4f)
        )
    }
}

// ========================== AI SCHEDULER TAB SECTIONS ==========================

@Composable
fun AiCoachViewSection(
    aiSuggestions: String,
    aiLoading: Boolean,
    accentColor: Color,
    onRequestSuggestions: () -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .verticalScroll(scrollState)
    ) {
        // Hologram AI Bot Profile Panel
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Glow avatar logo
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.15f))
                        .border(1.dp, accentColor.copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "AI Head",
                        tint = accentColor,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    "GEMINI PRODUCTIVITY CORE",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )

                Text(
                    "Synergizes your habits and daily timelines into low-entropy flows.",
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.5f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Suggest schedule Button
                Button(
                    onClick = onRequestSuggestions,
                    enabled = !aiLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("optimize_schedule_button")
                ) {
                    if (aiLoading) {
                        CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(18.dp))
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = "suggest")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Calculate Optimal Flow", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // AI coach results console
        if (aiSuggestions.isNotEmpty() || aiLoading) {
            Text(
                "SYSTEM RECONSTRUCTION OUTPUT",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = Color.White.copy(alpha = 0.4f),
                modifier = Modifier.padding(bottom = 8.dp)
            )

            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                cornerRadius = 24.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    if (aiLoading) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(color = accentColor, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Rebuilding focus blocks from habits database...", fontSize = 12.sp, color = Color.Gray)
                        }
                    } else {
                        Text(
                            text = aiSuggestions,
                            fontSize = 13.sp,
                            lineHeight = 22.sp,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }
    }
}

// ========================== OVERLAY SHEET DRAWERS ==========================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEventOverlaySheet(
    accentColor: Color,
    selectedDate: SimpleDate,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, Int, Int, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var hour by remember { mutableStateOf(9) }
    var minute by remember { mutableStateOf(0) }
    var duration by remember { mutableStateOf(60) }
    var category by remember { mutableStateOf("Work") }
    var selectedColorHex by remember { mutableStateOf("#00F0FF") } // Work Cyan defaults

    val categories = listOf("Work", "Personal", "Health", "Social", "Finance")
    val colors = listOf("#00F0FF", "#B557FF", "#39FF14", "#FFFF7A00", "#FFFFD600")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable { onDismiss() }, // Click outer blur dismisses
        contentAlignment = Alignment.BottomCenter
    ) {
        // Overlay form glass drawer
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .clickable(enabled = false) {} // Disable clicks from going through
                .padding(horizontal = 8.dp)
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)),
            cornerRadius = 32.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Text(
                    text = "DECLARE AGENDA EVENT",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = accentColor,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Text(
                    text = "New Scheduled Priority",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // Input fields
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Priority Title", color = Color.Gray) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, focusedBorderColor = accentColor, unfocusedBorderColor = Color.White.copy(alpha = 0.15f)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("add_event_title")
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Details/Notes (Optional)", color = Color.Gray) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, focusedBorderColor = accentColor, unfocusedBorderColor = Color.White.copy(alpha = 0.15f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Time parameters spinners row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = hour.toString(),
                        onValueChange = { hour = it.toIntOrNull() ?: 9 },
                        label = { Text("Hour (0-23)", color = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minute.toString(),
                        onValueChange = { minute = it.toIntOrNull() ?: 0 },
                        label = { Text("Minute", color = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = duration.toString(),
                        onValueChange = { duration = it.toIntOrNull() ?: 60 },
                        label = { Text("Duration (min)", color = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Category selection Chips
                Text("Category Type", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(bottom = 6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        val selected = category == cat
                        val catIdx = categories.indexOf(cat)
                        val colHex = colors[catIdx]
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) Color(android.graphics.Color.parseColor(colHex)).copy(alpha = 0.25f) else Color.White.copy(alpha = 0.04f))
                                .border(1.dp, if (selected) Color(android.graphics.Color.parseColor(colHex)) else Color.Transparent, RoundedCornerShape(10.dp))
                                .clickable {
                                    category = cat
                                    selectedColorHex = colHex
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(cat, fontSize = 11.sp, color = if (selected) Color.White else Color.White.copy(alpha = 0.6f))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Action controls Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }

                    Button(
                        onClick = {
                            if (title.trim().isNotEmpty()) {
                                onSave(title, desc, hour, minute, duration, category, selectedColorHex)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.Black),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("save_event_button")
                    ) {
                        Text("Commit Priority", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AddHabitOverlaySheet(
    accentColor: Color,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedIcon by remember { mutableStateOf("star") }
    var selectedHex by remember { mutableStateOf("#B557FF") } // Habit cosmic purple preset

    val iconsList = listOf("star", "fit", "water", "atm")
    val colors = listOf("#00F0FF", "#B557FF", "#39FF14", "#FFFF7A00")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable { onDismiss() },
        contentAlignment = Alignment.BottomCenter
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .clickable(enabled = false) {}
                .padding(horizontal = 8.dp)
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)),
            cornerRadius = 32.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Text(
                    text = "DEFINE ROUTINE ACCELERATION",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = accentColor,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Text(
                    text = "New Habit Flow",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Routine Name (e.g., Hydration, Meditation)", color = Color.Gray) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, focusedBorderColor = accentColor, unfocusedBorderColor = Color.White.copy(alpha = 0.15f)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("add_habit_name")
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Habits Icons selection
                Text("Habit Icon Catalyst", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(bottom = 8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    iconsList.forEach { icon ->
                        val selected = selectedIcon == icon
                        IconButton(
                            onClick = { selectedIcon = icon },
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (selected) accentColor.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.04f))
                                .border(1.dp, if (selected) accentColor else Color.Transparent, CircleShape)
                        ) {
                            Icon(
                                imageVector = when (icon) {
                                    "water" -> Icons.Default.WbSunny
                                    "fit" -> Icons.Default.FitnessCenter
                                    "atm" -> Icons.Default.LocalAtm
                                    else -> Icons.Default.Star
                                },
                                contentDescription = "icon choose",
                                tint = if (selected) accentColor else Color.White.copy(alpha = 0.4f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Theme selection
                Text("Accentuating Catalyst Theme", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(bottom = 8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    colors.forEach { hex ->
                        val spotColor = Color(android.graphics.Color.parseColor(hex))
                        val isSel = selectedHex == hex
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(spotColor)
                                .border(if (isSel) 2.dp else 0.dp, Color.White, CircleShape)
                                .clickable { selectedHex = hex }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }

                    Button(
                        onClick = {
                            if (name.trim().isNotEmpty()) {
                                onSave(name, selectedIcon, selectedHex)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.Black),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("save_habit_button")
                    ) {
                        Text("Deploy Routine", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ========================== INTEGRATED ADVANCED SEARCH RESULTS LAYER ==========================

@Composable
fun SearchResultsList(
    searchResults: List<Event>,
    accentColor: Color,
    onEventClick: (Event) -> Unit,
    onDeleteEvent: (Event) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "MATCHING RESULTS (${searchResults.size})",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = Color.White.copy(alpha = 0.5f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (searchResults.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text("No items match query parameters.", color = Color.Gray, fontSize = 13.sp)
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                items(searchResults) { event ->
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEventClick(event) },
                        cornerRadius = 20.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val hexColor = remember(event.colorHex) {
                                try {
                                    Color(android.graphics.Color.parseColor(event.colorHex))
                                } catch (_: Exception) {
                                    accentColor
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .width(6.dp)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(hexColor)
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = event.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Date: ${event.startYear}-${event.startMonth}-${event.startDay} | Event category: ${event.category}",
                                    fontSize = 10.sp,
                                    color = Color.White.copy(alpha = 0.4f)
                                )
                            }

                            IconButton(onClick = { onDeleteEvent(event) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Priority", tint = Color.White.copy(alpha = 0.3f))
                            }
                        }
                    }
                }
            }
        }
    }
}
