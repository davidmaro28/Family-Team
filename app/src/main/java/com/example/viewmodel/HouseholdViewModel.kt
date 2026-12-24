package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DelegationSuggestion
import com.example.data.ExtraordinaryTask
import com.example.data.ExtraordinaryTaskStatus
import com.example.data.FavorCategory
import com.example.data.FavorRedemption
import com.example.data.FavorReward
import com.example.data.Household
import com.example.data.HouseholdRepository
import com.example.data.HouseholdTask
import com.example.data.KidGoal
import com.example.data.KidLog
import com.example.data.KidProfile
import com.example.data.KidPronoun
import com.example.data.KidTask
import com.example.data.MemberProfile
import com.example.data.RedemptionStatus
import com.example.data.SuggestionStatus
import com.example.data.TaskCategory
import com.example.data.TaskLog
import com.example.data.VacationDay
import com.example.data.VacationType
import com.example.data.WorkSchedule
import com.example.domain.BalanceCalculator
import com.example.domain.PeriodBalanceSnapshot
import com.example.domain.RankingPeriod
import com.example.util.DateUtils
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface HouseholdsUiState {
    data object Loading : HouseholdsUiState
    data class Success(val households: List<Household>) : HouseholdsUiState
    data class Error(val message: String) : HouseholdsUiState
}

data class ActiveHouseholdData(
    val household: Household,
    val tasks: List<HouseholdTask> = emptyList(),
    val logs: List<TaskLog> = emptyList(),
    val extraordinaryTasks: List<ExtraordinaryTask> = emptyList(),
    val schedules: List<WorkSchedule> = emptyList(),
    val vacationDays: List<VacationDay> = emptyList(),
    val suggestions: List<DelegationSuggestion> = emptyList(),
    val favorRewards: List<FavorReward> = emptyList(),
    val favorRedemptions: List<FavorRedemption> = emptyList(),
    val kids: List<KidProfile> = emptyList(),
    val kidTasks: List<KidTask> = emptyList(),
    val kidLogs: List<KidLog> = emptyList(),
    val kidGoals: List<KidGoal> = emptyList(),
)

data class HouseholdFeedback(
    val message: String,
    val isError: Boolean = false,
    val nonce: Long = System.currentTimeMillis(),
)

data class RunningTimerState(
    val task: HouseholdTask,
    val accumulatedMillis: Long = 0L,
    val lastStartedAtMillis: Long? = System.currentTimeMillis(),
) {
    val paused: Boolean get() = lastStartedAtMillis == null

    fun elapsedMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val activeDelta = lastStartedAtMillis?.let { (nowMillis - it).coerceAtLeast(0L) } ?: 0L
        return accumulatedMillis + activeDelta
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class HouseholdViewModel(
    private val repository: HouseholdRepository,
    val currentUserId: String,
) : ViewModel() {

    private fun <T> Flow<T>.unwrapFirestoreErrors(fallbackError: (String) -> Unit): Flow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            fallbackError(root.message ?: "Error al sincronizar datos del hogar.")
        }

    private val _selectedHouseholdId = MutableStateFlow<String?>(null)
    val selectedHouseholdId: StateFlow<String?> = _selectedHouseholdId.asStateFlow()

    private val _feedback = MutableStateFlow<HouseholdFeedback?>(null)
    val feedback: StateFlow<HouseholdFeedback?> = _feedback.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _pendingInviteCode = MutableStateFlow<String?>(null)
    val pendingInviteCode: StateFlow<String?> = _pendingInviteCode.asStateFlow()

    private val _rankingPeriod = MutableStateFlow(RankingPeriod.SEMANAL)
    val rankingPeriod: StateFlow<RankingPeriod> = _rankingPeriod.asStateFlow()

    private val _anchorDateKey = MutableStateFlow(DateUtils.todayKey())
    val anchorDateKey: StateFlow<String> = _anchorDateKey.asStateFlow()

    private val _runningTimer = MutableStateFlow<RunningTimerState?>(null)
    val runningTimer: StateFlow<RunningTimerState?> = _runningTimer.asStateFlow()

    val householdsState: StateFlow<HouseholdsUiState> = repository.observeMyHouseholds()
        .map<List<Household>, HouseholdsUiState> { HouseholdsUiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            emit(HouseholdsUiState.Error(root.message ?: "No se pudieron cargar tus hogares."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = HouseholdsUiState.Loading,
        )

    private val activeHouseholdFlow: Flow<Household?> = combine(
        householdsState,
        _selectedHouseholdId,
    ) { state, selectedId ->
        val list = (state as? HouseholdsUiState.Success)?.households ?: return@combine null
        list.firstOrNull { it.id == selectedId } ?: list.firstOrNull()
    }

    val activeData: StateFlow<ActiveHouseholdData?> = activeHouseholdFlow
        .flatMapLatest { household ->
            if (household == null) {
                flowOf(null)
            } else {
                val hid = household.id
                val coreFlow = combine(
                    repository.observeTasks(hid),
                    repository.observeTaskLogs(hid),
                    repository.observeWorkSchedules(hid),
                    repository.observeVacationDays(hid),
                    repository.observeSuggestions(hid),
                ) { tasks, logs, schedules, vacations, suggestions ->
                    CoreSlice(tasks, logs, schedules, vacations, suggestions)
                }
                val favorsFlow = combine(
                    repository.observeFavorRewards(hid),
                    repository.observeFavorRedemptions(hid),
                    repository.observeExtraordinaryTasks(hid),
                ) { rewards, redemptions, extraordinary ->
                    Triple(rewards, redemptions, extraordinary)
                }

                val kidsFlow = combine(
                    repository.observeKids(hid),
                    repository.observeKidTasks(hid),
                    repository.observeKidLogs(hid),
                    repository.observeKidGoals(hid),
                ) { kids, kidTasks, kidLogs, kidGoals ->
                    KidsSlice(kids, kidTasks, kidLogs, kidGoals)
                }

                combine(coreFlow, favorsFlow, kidsFlow) { core, favors, kids ->
                    ActiveHouseholdData(
                        household = household,
                        tasks = core.tasks.sortedBy { it.name.lowercase() },
                        logs = core.logs.sortedWith(
                            compareByDescending<TaskLog> { it.dateKey }
                                .thenByDescending { it.createdAt?.seconds ?: 0L }
                        ),
                        extraordinaryTasks = favors.third
                            .filter { it.statusEnum() == ExtraordinaryTaskStatus.PENDIENTE }
                            .sortedByDescending { it.createdAt?.seconds ?: 0L },
                        schedules = core.schedules,
                        vacationDays = core.vacations.sortedBy { it.dateKey },
                        suggestions = core.suggestions.sortedByDescending { it.createdAt?.seconds ?: 0L },
                        favorRewards = favors.first.sortedBy { it.pointsCost },
                        favorRedemptions = favors.second.sortedByDescending { it.createdAt?.seconds ?: 0L },
                        kids = kids.kids.sortedBy { it.name.lowercase() },
                        kidTasks = kids.kidTasks.sortedBy { it.name.lowercase() },
                        kidLogs = kids.kidLogs.sortedByDescending { it.createdAt?.seconds ?: 0L },
                        kidGoals = kids.kidGoals.sortedBy { it.starsRequired },
                    )
                }.unwrapFirestoreErrors { msg -> emitFeedback(msg, isError = true) }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = null,
        )

    val balanceSnapshot: StateFlow<PeriodBalanceSnapshot?> = combine(
        activeData,
        _rankingPeriod,
        _anchorDateKey,
    ) { data, period, anchor ->
        if (data == null) null
        else BalanceCalculator.computeSnapshot(
            household = data.household,
            period = period,
            anchorDateKey = anchor,
            allLogs = data.logs,
            schedules = data.schedules,
            vacationDays = data.vacationDays,
            favorRewards = data.favorRewards,
            favorRedemptions = data.favorRedemptions,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = null,
    )

    val todaySnapshot: StateFlow<PeriodBalanceSnapshot?> = activeData.map { data ->
        if (data == null) null
        else BalanceCalculator.computeSnapshot(
            household = data.household,
            period = RankingPeriod.DIARIO,
            anchorDateKey = DateUtils.todayKey(),
            allLogs = data.logs,
            schedules = data.schedules,
            vacationDays = data.vacationDays,
            favorRewards = data.favorRewards,
            favorRedemptions = data.favorRedemptions,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = null,
    )

    val currentWeekSnapshot: StateFlow<PeriodBalanceSnapshot?> = activeData.map { data ->
        if (data == null) null
        else BalanceCalculator.computeSnapshot(
            household = data.household,
            period = RankingPeriod.SEMANAL,
            anchorDateKey = DateUtils.todayKey(),
            allLogs = data.logs,
            schedules = data.schedules,
            vacationDays = data.vacationDays,
            favorRewards = data.favorRewards,
            favorRedemptions = data.favorRedemptions,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = null,
    )

    fun shouldShowWeeklyVacationPrompt(data: ActiveHouseholdData): Boolean {
        val currentWeek = DateUtils.currentWeekKey()
        val mySchedule = data.schedules.firstOrNull { it.memberUid == currentUserId }
        return mySchedule?.lastVacationPromptWeek != currentWeek
    }

    fun setPendingInviteCode(code: String?) {
        _pendingInviteCode.value = code?.takeIf { it.isNotBlank() }
    }

    fun selectHousehold(householdId: String) {
        _selectedHouseholdId.value = householdId
    }

    fun setRankingPeriod(period: RankingPeriod) {
        _rankingPeriod.value = period
    }

    fun shiftAnchorPeriod(delta: Int) {
        val current = _anchorDateKey.value
        _anchorDateKey.value = when (_rankingPeriod.value) {
            RankingPeriod.DIARIO -> DateUtils.shiftDays(current, delta)
            RankingPeriod.SEMANAL -> DateUtils.shiftDays(current, delta * 7)
            RankingPeriod.MENSUAL -> DateUtils.shiftDays(current, delta * 30)
        }
    }

    fun resetAnchorToToday() {
        _anchorDateKey.value = DateUtils.todayKey()
    }

    fun startTimer(task: HouseholdTask) {
        val active = _runningTimer.value
        if (active != null) {
            if (active.task.id == task.id) {
                if (active.paused) resumeTimer()
                return
            }
            emitFeedback(
                "Ya hay un cronómetro activo para «${active.task.name}». Páusalo o guárdalo antes de iniciar otro.",
                isError = true,
            )
            return
        }
        _runningTimer.value = RunningTimerState(
            task = task,
            accumulatedMillis = 0L,
            lastStartedAtMillis = System.currentTimeMillis(),
        )
        emitFeedback("Cronómetro iniciado: ${task.name}")
    }

    fun pauseTimer() {
        val active = _runningTimer.value ?: return
        if (active.paused) return
        _runningTimer.value = active.copy(
            accumulatedMillis = active.elapsedMillis(System.currentTimeMillis()),
            lastStartedAtMillis = null,
        )
    }

    fun resumeTimer() {
        val active = _runningTimer.value ?: return
        if (!active.paused) return
        _runningTimer.value = active.copy(
            lastStartedAtMillis = System.currentTimeMillis(),
        )
    }

    fun cancelTimer() {
        _runningTimer.value = null
    }

    fun stopAndLogTimer(householdId: String, note: String? = null) {
        val timer = _runningTimer.value ?: return
        val elapsedMinutes = (timer.elapsedMillis(System.currentTimeMillis()) / 60_000L)
            .toInt()
            .coerceAtLeast(1)
        _runningTimer.value = null
        val finalNote = note?.takeIf { it.isNotBlank() } ?: "Registrado con cronómetro"
        logTask(householdId, timer.task, DateUtils.todayKey(), elapsedMinutes, finalNote)
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    private fun emitFeedback(message: String, isError: Boolean = false) {
        _feedback.value = HouseholdFeedback(message, isError)
    }

    private fun runAction(successMessage: String? = null, block: suspend () -> Result<*>) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = block()
                res.onSuccess {
                    successMessage?.let { emitFeedback(it) }
                }.onFailure { err ->
                    emitFeedback(err.localizedMessage ?: "Ocurrió un error inesperado.", isError = true)
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    // ---- Household Actions ----

    fun createHousehold(name: String) {
        runAction("¡Hogar «${name.trim()}» creado!") {
            repository.createHousehold(name).onSuccess { created ->
                _selectedHouseholdId.value = created.id
            }
        }
    }

    fun joinHousehold(rawCodeOrLink: String) {
        runAction("Te has unido al hogar correctamente.") {
            repository.joinHouseholdByCode(rawCodeOrLink).onSuccess { joinedId ->
                _selectedHouseholdId.value = joinedId
                _pendingInviteCode.value = null
            }
        }
    }

    fun regenerateInviteCode(household: Household) {
        runAction("Nuevo enlace de invitación generado. El anterior quedó revocado.") {
            repository.regenerateInviteCode(household)
        }
    }

    fun updateHouseholdName(householdId: String, newName: String) {
        runAction("Nombre del hogar actualizado.") {
            repository.updateHouseholdName(householdId, newName)
        }
    }

    fun updateCategoryColor(household: Household, key: String, hexColor: String) {
        val updated = com.example.ui.theme.DefaultCategoryColors.toMutableMap().apply {
            putAll(household.categoryColors)
            put(key, hexColor.uppercase())
        }
        runAction("Color actualizado para el hogar.") {
            repository.updateCategoryColors(household.id, updated)
        }
    }

    fun resetCategoryColors(householdId: String) {
        runAction("Colores restablecidos a los valores neutros por defecto.") {
            repository.updateCategoryColors(householdId, com.example.ui.theme.DefaultCategoryColors)
        }
    }

    fun updateMyProfile(householdId: String, profile: MemberProfile) {
        runAction("Perfil actualizado.") {
            repository.updateMemberProfile(householdId, profile)
        }
    }

    fun leaveHousehold(household: Household) {
        runAction("Has salido del hogar.") {
            repository.leaveHousehold(household).onSuccess {
                _selectedHouseholdId.value = null
            }
        }
    }

    fun deleteMyAccountAndData(
        households: List<Household>,
        onDeleted: () -> Unit,
    ) {
        runAction("Tu cuenta y datos se han eliminado.") {
            repository.deleteMyAccountAndData(households).onSuccess {
                _selectedHouseholdId.value = null
                onDeleted()
            }
        }
    }

    // ---- Tasks & Logs ----

    fun saveTask(
        householdId: String,
        existingId: String?,
        name: String,
        category: TaskCategory,
        iconName: String,
        pointsPerHour: Double,
    ) {
        val msg = if (existingId.isNullOrBlank()) "Actividad añadida." else "Actividad actualizada."
        runAction(msg) {
            repository.saveTask(householdId, existingId, name, category, iconName, pointsPerHour)
        }
    }

    fun archiveTask(householdId: String, taskId: String) {
        runAction("Actividad eliminada del catálogo.") {
            repository.archiveTask(householdId, taskId, archived = true)
        }
    }

    fun logTask(
        householdId: String,
        task: HouseholdTask,
        dateKey: String,
        minutes: Int,
        note: String? = null,
        memberUid: String = currentUserId,
    ) {
        val msg = if (task.neutral) {
            "Tiempo personal registrado: ${task.name} (${DateUtils.formatMinutes(minutes)})."
        } else {
            val pts = BalanceCalculator.calculatePoints(task.pointsPerHour, minutes)
            "+${DateUtils.formatPoints(pts)} pts por ${task.name}"
        }
        runAction(msg) {
            repository.logTask(householdId, task, memberUid, dateKey, minutes, note)
        }
    }

    fun deleteTaskLog(householdId: String, logId: String) {
        runAction("Registro eliminado.") {
            repository.deleteTaskLog(householdId, logId)
        }
    }

    // ---- Extraordinary Pending Tasks ----

    fun saveExtraordinaryTask(
        householdId: String,
        existingId: String?,
        title: String,
        category: TaskCategory,
        estimatedMinutes: Int,
        pointsPerHour: Double,
        assignedMemberUid: String?,
        note: String?,
    ) {
        val msg = if (existingId.isNullOrBlank()) {
            "Tarea extraordinaria añadida a pendientes."
        } else {
            "Tarea extraordinaria actualizada."
        }
        runAction(msg) {
            repository.saveExtraordinaryTask(
                householdId = householdId,
                existingId = existingId,
                title = title,
                category = category,
                estimatedMinutes = estimatedMinutes,
                pointsPerHour = pointsPerHour,
                assignedMemberUid = assignedMemberUid,
                note = note,
            )
        }
    }

    fun deleteExtraordinaryTask(householdId: String, extraId: String) {
        runAction("Tarea pendiente eliminada.") {
            repository.deleteExtraordinaryTask(householdId, extraId)
        }
    }

    fun completeExtraordinaryTask(
        householdId: String,
        extra: ExtraordinaryTask,
        dateKey: String,
        minutes: Int,
        note: String?,
        memberUid: String,
    ) {
        val msg = if (extra.neutral) {
            "Completada: ${extra.title} (${DateUtils.formatMinutes(minutes)})."
        } else {
            val pts = BalanceCalculator.calculatePoints(extra.pointsPerHour, minutes)
            "¡Completada! +${DateUtils.formatPoints(pts)} pts por ${extra.title}"
        }
        runAction(msg) {
            repository.completeExtraordinaryTask(householdId, extra, memberUid, dateKey, minutes, note)
        }
    }

    // ---- Work Schedule & Vacations ----

    fun saveWorkSchedule(householdId: String, schedule: WorkSchedule) {
        runAction("Horario laboral guardado.") {
            repository.saveWorkSchedule(householdId, schedule)
        }
    }

    fun dismissWeeklyVacationPrompt(householdId: String) {
        runAction("Semana confirmada sin cambios de vacaciones.") {
            repository.markVacationPromptAnswered(householdId, currentUserId, DateUtils.currentWeekKey())
        }
    }

    fun addVacationDay(
        householdId: String,
        dateKey: String,
        type: VacationType,
        overrideHours: Double,
        label: String,
    ) {
        addVacationRange(householdId, dateKey, dateKey, type, overrideHours, label)
    }

    fun addVacationRange(
        householdId: String,
        startDateKey: String,
        endDateKey: String,
        type: VacationType,
        overrideHours: Double,
        label: String,
    ) {
        val targetMember = if (type == VacationType.FESTIVO_HOGAR) null else currentUserId
        val dateKeys = DateUtils.dateKeysInRange(startDateKey, endDateKey, maxDays = 31)
        val msg = if (dateKeys.size == 1) {
            "Fecha guardada en el calendario (${DateUtils.displayShortDate(dateKeys.first())})."
        } else {
            "${dateKeys.size} días guardados (${DateUtils.displayShortDate(dateKeys.first())} – ${DateUtils.displayShortDate(dateKeys.last())})."
        }
        runAction(msg) {
            repository.addVacationRange(householdId, dateKeys, type, targetMember, overrideHours, label)
                .also {
                    if (it.isSuccess) {
                        repository.markVacationPromptAnswered(householdId, currentUserId, DateUtils.currentWeekKey())
                    }
                }
        }
    }

    fun deleteVacationDay(householdId: String, dayId: String) {
        runAction("Fecha eliminada del calendario.") {
            repository.deleteVacationDay(householdId, dayId)
        }
    }

    // ---- Suggestions ----

    fun sendDelegationSuggestion(householdId: String, taskName: String, toUid: String, reason: String) {
        runAction("Propuesta amistosa enviada.") {
            repository.sendDelegationSuggestion(householdId, taskName, toUid, reason)
        }
    }

    fun updateSuggestionStatus(householdId: String, suggestionId: String, status: SuggestionStatus) {
        val msg = when (status) {
            SuggestionStatus.ACEPTADA -> "¡Propuesta aceptada! Gracias por equilibrar."
            SuggestionStatus.DESCARTADA -> "Propuesta descartada."
            SuggestionStatus.PENDIENTE -> null
        }
        runAction(msg) {
            repository.updateSuggestionStatus(householdId, suggestionId, status)
        }
    }

    // ---- Family Points Favors ----

    fun saveFavorReward(
        householdId: String,
        existingId: String?,
        name: String,
        category: FavorCategory,
        pointsCost: Double,
        iconName: String,
    ) {
        runAction(if (existingId == null) "Favor añadido al catálogo." else "Favor actualizado.") {
            repository.saveFavorReward(householdId, existingId, name, category, pointsCost, iconName)
        }
    }

    fun redeemFavor(
        householdId: String,
        reward: FavorReward,
        providerUid: String,
        targetDate: String?,
        note: String?,
    ) {
        runAction("Vale solicitado: «${reward.name}» (-${DateUtils.formatPoints(reward.pointsCost)} Family Points).") {
            repository.redeemFavor(householdId, reward, providerUid, targetDate, note)
        }
    }

    fun updateRedemptionStatus(householdId: String, redemptionId: String, status: RedemptionStatus) {
        val msg = when (status) {
            RedemptionStatus.ACEPTADO -> "Favor aceptado y acordado."
            RedemptionStatus.DISFRUTADO -> "¡Favor disfrutado!"
            RedemptionStatus.CANCELADO -> "Vale cancelado y puntos devueltos."
            RedemptionStatus.PENDIENTE -> null
        }
        runAction(msg) {
            repository.updateRedemptionStatus(householdId, redemptionId, status)
        }
    }

    // ---- Kids ----

    fun addKid(householdId: String, name: String, pronoun: KidPronoun, colorHex: String, avatarIcon: String) {
        runAction("¡$name se ha añadido a Peques!") {
            repository.addKid(householdId, name, pronoun, colorHex, avatarIcon)
        }
    }

    fun deleteKid(householdId: String, kidId: String) {
        runAction("Perfil infantil eliminado.") {
            repository.deleteKid(householdId, kidId)
        }
    }

    fun addKidTask(householdId: String, name: String, starsReward: Int, iconName: String) {
        runAction("Tarea infantil añadida.") {
            repository.addKidTask(householdId, name, starsReward, iconName)
        }
    }

    fun logKidTask(householdId: String, kidId: String, kidName: String, task: KidTask) {
        runAction("⭐ +${task.starsReward} estrellas para $kidName por ${task.name}!") {
            repository.logKidTask(householdId, kidId, task)
        }
    }

    fun addKidGoal(householdId: String, kidId: String, title: String, starsRequired: Int) {
        runAction("Nueva meta creada: $title ($starsRequired ⭐).") {
            repository.addKidGoal(householdId, kidId, title, starsRequired)
        }
    }

    fun redeemKidGoal(householdId: String, goal: KidGoal) {
        runAction("🎉 ¡Premio «${goal.title}» canjeado!") {
            repository.redeemKidGoal(householdId, goal.id)
        }
    }

    private data class CoreSlice(
        val tasks: List<HouseholdTask>,
        val logs: List<TaskLog>,
        val schedules: List<WorkSchedule>,
        val vacations: List<VacationDay>,
        val suggestions: List<DelegationSuggestion>,
    )

    private data class KidsSlice(
        val kids: List<KidProfile>,
        val kidTasks: List<KidTask>,
        val kidLogs: List<KidLog>,
        val kidGoals: List<KidGoal>,
    )
}
