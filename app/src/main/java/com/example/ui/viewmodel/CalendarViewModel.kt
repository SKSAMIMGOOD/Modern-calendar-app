package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.Event
import com.example.data.model.Habit
import com.example.data.remote.GeminiScheduleService
import com.example.data.repository.CalendarRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar

enum class ViewMode {
    Month, Week, Day
}

data class SimpleDate(val year: Int, val month: Int, val day: Int) {
    override fun toString(): String {
        return String.format("%04d-%02d-%02d", year, month, day)
    }

    companion object {
        fun fromString(str: String): SimpleDate {
            val parts = str.split("-")
            return SimpleDate(
                parts[0].toInt(),
                parts[1].toInt(),
                parts[2].toInt()
            )
        }
    }
}

data class WeatherInfo(
    val temp: String,
    val condition: String,
    val icon: String // "Sunny", "Cloudy", "Rainy", "Windy", "Stormy"
)

class CalendarViewModel(private val repository: CalendarRepository) : ViewModel() {

    // Current viewed page/focus
    private val _currentYear = MutableStateFlow(2026)
    val currentYear: StateFlow<Int> = _currentYear.asStateFlow()

    private val _currentMonth = MutableStateFlow(5) // Default to May
    val currentMonth: StateFlow<Int> = _currentMonth.asStateFlow()

    private val _selectedDate = MutableStateFlow(SimpleDate(2026, 5, 22)) // Default to May 22, 2026
    val selectedDate: StateFlow<SimpleDate> = _selectedDate.asStateFlow()

    private val _viewMode = MutableStateFlow(ViewMode.Month)
    val viewMode: StateFlow<ViewMode> = _viewMode.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Dynamic accent theme hex code
    private val _accentThemeColorHex = MutableStateFlow("#00E5FF") // Default neon cyan
    val accentThemeColorHex: StateFlow<String> = _accentThemeColorHex.asStateFlow()

    // AI suggestions properties
    private val _aiSuggestions = MutableStateFlow("")
    val aiSuggestions: StateFlow<String> = _aiSuggestions.asStateFlow()

    private val _aiLoading = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

    // Database values
    val allEvents: StateFlow<List<Event>> = repository.allEvents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allHabits: StateFlow<List<Habit>> = repository.allHabits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filtered events of selected date
    @OptIn(ExperimentalCoroutinesApi::class)
    val eventsOfSelectedDate: StateFlow<List<Event>> = _selectedDate
        .flatMapLatest { date ->
            repository.getEventsByDay(date.year, date.month, date.day)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Search Results Flow
    @OptIn(ExperimentalCoroutinesApi::class)
    val searchResults: StateFlow<List<Event>> = _searchQuery
        .flatMapLatest { query ->
            if (query.trim().isEmpty()) {
                flowOf(emptyList())
            } else {
                repository.searchEvents(query)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Heuristic Simulated Weather
    private val _weatherState = MutableStateFlow(WeatherInfo("72°F", "Partly Cloudy", "Cloudy"))
    val weatherState: StateFlow<WeatherInfo> = _weatherState.asStateFlow()

    init {
        // Initialize current calendar state
        val today = Calendar.getInstance()
        val year = today.get(Calendar.YEAR)
        val month = today.get(Calendar.MONTH) + 1 // 1-indexed
        val day = today.get(Calendar.DAY_OF_MONTH)

        // Set state safely
        _currentYear.value = year
        _currentMonth.value = month
        _selectedDate.value = SimpleDate(year, month, day)

        updateWeatherForSelectedDate(year, month, day)
    }

    fun selectDate(date: SimpleDate) {
        _selectedDate.value = date
        updateWeatherForSelectedDate(date.year, date.month, date.day)
    }

    fun setViewMode(mode: ViewMode) {
        _viewMode.value = mode
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setAccentThemeHex(hex: String) {
        _accentThemeColorHex.value = hex
    }

    fun goToToday() {
        val today = Calendar.getInstance()
        val year = today.get(Calendar.YEAR)
        val month = today.get(Calendar.MONTH) + 1
        val day = today.get(Calendar.DAY_OF_MONTH)

        _currentYear.value = year
        _currentMonth.value = month
        selectDate(SimpleDate(year, month, day))
    }

    fun nextMonth() {
        if (_currentMonth.value == 12) {
            _currentMonth.value = 1
            _currentYear.value += 1
        } else {
            _currentMonth.value += 1
        }
    }

    fun prevMonth() {
        if (_currentMonth.value == 1) {
            _currentMonth.value = 12
            _currentYear.value -= 1
        } else {
            _currentMonth.value -= 1
        }
    }

    // Events CRUD
    fun addEvent(
        title: String,
        description: String,
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        duration: Int,
        category: String,
        colorHex: String,
        remindMinutesBefore: Int = 15
    ) {
        viewModelScope.launch {
            val event = Event(
                title = title,
                description = description,
                startYear = year,
                startMonth = month,
                startDay = day,
                startHour = hour,
                startMinute = minute,
                durationMinutes = duration,
                category = category,
                colorHex = colorHex,
                remindMinutesBefore = remindMinutesBefore,
                isCompleted = false
            )
            repository.insertEvent(event)
        }
    }

    fun deleteEvent(event: Event) {
        viewModelScope.launch {
            repository.deleteEvent(event)
        }
    }

    fun updateEvent(event: Event) {
        viewModelScope.launch {
            repository.updateEvent(event)
        }
    }

    fun toggleEventCompletion(event: Event) {
        viewModelScope.launch {
            repository.insertEvent(event.copy(isCompleted = !event.isCompleted))
        }
    }

    // Habits CRUD & Streak system
    fun addHabit(name: String, icon: String, colorHex: String) {
        viewModelScope.launch {
            val habit = Habit(
                name = name,
                icon = icon,
                colorHex = colorHex,
                streak = 0,
                completedDates = ""
            )
            repository.insertHabit(habit)
        }
    }

    fun deleteHabit(habit: Habit) {
        viewModelScope.launch {
            repository.deleteHabit(habit)
        }
    }

    fun toggleHabitCompletion(habit: Habit, date: SimpleDate) {
        viewModelScope.launch {
            val dateStr = date.toString()
            val list = habit.completedDates.split(";").filter { it.isNotEmpty() }.toMutableList()
            if (list.contains(dateStr)) {
                list.remove(dateStr)
            } else {
                list.add(dateStr)
            }
            val newListStr = list.joinToString(";")
            val dynamicStreak = calculateActiveStreak(list, SimpleDate(Calendar.getInstance().get(Calendar.YEAR), Calendar.getInstance().get(Calendar.MONTH) + 1, Calendar.getInstance().get(Calendar.DAY_OF_MONTH)))

            val updatedHabit = habit.copy(
                completedDates = newListStr,
                streak = dynamicStreak
            )
            repository.updateHabit(updatedHabit)
        }
    }

    /**
     * Streak calculations using dynamic Epoch calculations
     */
    private fun calculateActiveStreak(completedDatesList: List<String>, today: SimpleDate): Int {
        if (completedDatesList.isEmpty()) return 0
        
        val completedEpochDays = completedDatesList.map {
            val date = SimpleDate.fromString(it)
            dateToEpochDays(date.year, date.month, date.day)
        }.toSet()

        val todayEpoch = dateToEpochDays(today.year, today.month, today.day)
        
        // A streak is active if completed today or yesterday
        var streakValue = 0
        if (completedEpochDays.contains(todayEpoch)) {
            var checkDay = todayEpoch
            while (completedEpochDays.contains(checkDay)) {
                streakValue++
                checkDay--
            }
        } else if (completedEpochDays.contains(todayEpoch - 1)) {
            var checkDay = todayEpoch - 1
            while (completedEpochDays.contains(checkDay)) {
                streakValue++
                checkDay--
            }
        } else {
            // Find longest consecutive streak in the historical set
            var longestStreak = 0
            val sortedEpochs = completedEpochDays.sorted()
            if (sortedEpochs.isNotEmpty()) {
                var currentChain = 1
                for (i in 1 until sortedEpochs.size) {
                    if (sortedEpochs[i] == sortedEpochs[i - 1] + 1) {
                        currentChain++
                    } else {
                        if (currentChain > longestStreak) longestStreak = currentChain
                        currentChain = 1
                    }
                }
                if (currentChain > longestStreak) longestStreak = currentChain
                streakValue = longestStreak
            }
        }
        return streakValue
    }

    private fun dateToEpochDays(year: Int, month: Int, day: Int): Int {
        var days = (year - 1970) * 365 + (year - 1970) / 4
        for (m in 1 until month) {
            days += CalendarHelper.getDaysInMonth(year, m)
        }
        days += day
        return days
    }

    // Dynamic Weather Simulating
    private fun updateWeatherForSelectedDate(year: Int, month: Int, day: Int) {
        val seed = (year * 31 + month * 12 + day) % 7
        val (temp, desc, term) = when (seed) {
            0 -> Triple("78°F", "Radiant Sunshine", "Sunny")
            1 -> Triple("68°F", "Subtle Whispering Rain", "Rainy")
            2 -> Triple("74°F", "Drifting Stratus", "Cloudy")
            3 -> Triple("62°F", "Wind Shear", "Windy")
            4 -> Triple("82°F", "Sunlit Oasis", "Sunny")
            5 -> Triple("70°F", "Low Visibility Overcast", "Cloudy")
            else -> Triple("58°F", "Nebulous Rainstorms", "Stormy")
        }
        _weatherState.value = WeatherInfo(temp, desc, term)
    }

    // Request dynamic Gemini optimization suggestions
    fun suggestTodaySchedule() {
        _aiLoading.value = true
        _aiSuggestions.value = ""
        viewModelScope.launch {
            try {
                // Compile items
                val todayEvents = eventsOfSelectedDate.value.map {
                    "${it.title} at ${String.format("%02d:%02d", it.startHour, it.startMinute)} (${it.category})"
                }
                val todayHabits = allHabits.value.map { it.name }

                val suggestionResult = GeminiScheduleService.getScheduleSuggestions(
                    habits = todayHabits,
                    events = todayEvents
                )
                _aiSuggestions.value = suggestionResult
            } catch (e: Exception) {
                Log.e("CalendarViewModel", "Gemini suggestion error", e)
                _aiSuggestions.value = "Unable to process dynamic suggestions. Try again shortly."
            } finally {
                _aiLoading.value = false
            }
        }
    }
}

class CalendarViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CalendarViewModel::class.java)) {
            val db = AppDatabase.getDatabase(context)
            val repository = CalendarRepository(db.eventDao(), db.habitDao())
            @Suppress("UNCHECKED_CAST")
            return CalendarViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
