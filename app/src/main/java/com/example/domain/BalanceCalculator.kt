package com.example.domain

import com.example.data.FavorReward
import com.example.data.FavorRedemption
import com.example.data.Household
import com.example.data.MemberProfile
import com.example.data.RedemptionStatus
import com.example.data.TaskLog
import com.example.data.VacationDay
import com.example.data.VacationType
import com.example.data.WorkSchedule
import com.example.util.DateUtils
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToLong

enum class RankingPeriod(val label: String) {
    DIARIO("Hoy"),
    SEMANAL("Semana"),
    MENSUAL("Mes"),
}

data class MemberLoadSummary(
    val member: MemberProfile,
    val householdHours: Double,
    val householdPoints: Double,
    val workHours: Double,
    val totalLoadHours: Double,
    val neutralHours: Double,
    val totalLoadSharePercent: Double,
    val householdSharePercent: Double,
    val dayOfWeekTotals: Map<Int, Double>, // ISO 1..7 -> total load hours
    val peakDayOfWeek: Int?,
    val peakDayHours: Double,
    val familyPointsEarnedAllTime: Double,
    val familyPointsSpentAllTime: Double,
    val familyPointsAvailable: Double,
)

data class LocalBalanceAlert(
    val id: String,
    val title: String,
    val message: String,
    val suggestedTaskName: String? = null,
    val fromUid: String? = null,
    val toUid: String? = null,
    val severity: AlertSeverity = AlertSeverity.INFO,
)

enum class AlertSeverity {
    BALANCED,
    INFO,
    WARNING,
}

data class PeriodBalanceSnapshot(
    val period: RankingPeriod,
    val dateKeys: List<String>,
    val summaries: List<MemberLoadSummary>,
    val alerts: List<LocalBalanceAlert>,
    val fairnessLabel: String,
    val fairnessBalanced: Boolean,
    val maxDayHoursOverall: Double,
)

object BalanceCalculator {

    /** Exact proportional calculation: e.g. 2.0 pts/h * 30 min = 1.0 pt */
    fun calculatePoints(pointsPerHour: Double, minutes: Int): Double {
        if (pointsPerHour <= 0.0 || minutes <= 0) return 0.0
        val raw = pointsPerHour * (minutes / 60.0)
        return (raw * 100.0).roundToLong() / 100.0
    }

    fun expectedWorkHoursForDate(
        memberUid: String,
        dateKey: String,
        schedulesByUid: Map<String, WorkSchedule>,
        vacationDays: List<VacationDay>,
    ): Double {
        // 1. Household-wide holiday takes priority
        val sharedHoliday = vacationDays.firstOrNull {
            it.dateKey == dateKey && it.typeEnum() == VacationType.FESTIVO_HOGAR
        }
        if (sharedHoliday != null) return sharedHoliday.overrideHours

        // 2. Personal vacation or single-day override
        val personalOverride = vacationDays.firstOrNull {
            it.dateKey == dateKey &&
                it.memberUid == memberUid &&
                it.typeEnum() != VacationType.FESTIVO_HOGAR
        }
        if (personalOverride != null) return personalOverride.overrideHours

        // 3. Regular vs summer weekly schedule
        val schedule = schedulesByUid[memberUid] ?: WorkSchedule(memberUid = memberUid)
        val isoDay = DateUtils.isoDayOfWeek(dateKey).toString()
        val isSummer = schedule.summerEnabled &&
            DateUtils.isDateInMonthDayRange(dateKey, schedule.summerStart, schedule.summerEnd)
        val map = if (isSummer) schedule.summerWeeklyHours else schedule.weeklyHours
        return map[isoDay] ?: 0.0
    }

    fun computeWallet(
        memberUid: String,
        allLogs: List<TaskLog>,
        allRedemptions: List<FavorRedemption>,
    ): Triple<Double, Double, Double> {
        val earned = allLogs
            .filter { !it.neutral && it.memberUid == memberUid }
            .sumOf { it.pointsAwarded }
        val spent = allRedemptions
            .filter { it.requesterUid == memberUid && it.statusEnum() != RedemptionStatus.CANCELADO }
            .sumOf { it.pointsCostSnapshot }
        val roundedEarned = (earned * 100.0).roundToLong() / 100.0
        val roundedSpent = (spent * 100.0).roundToLong() / 100.0
        val available = max(0.0, ((roundedEarned - roundedSpent) * 100.0).roundToLong() / 100.0)
        return Triple(roundedEarned, roundedSpent, available)
    }

    fun computeSnapshot(
        household: Household,
        period: RankingPeriod,
        anchorDateKey: String,
        allLogs: List<TaskLog>,
        schedules: List<WorkSchedule>,
        vacationDays: List<VacationDay>,
        favorRewards: List<FavorReward>,
        favorRedemptions: List<FavorRedemption>,
    ): PeriodBalanceSnapshot {
        val dateKeys = when (period) {
            RankingPeriod.DIARIO -> listOf(anchorDateKey)
            RankingPeriod.SEMANAL -> DateUtils.weekDateKeys(anchorDateKey)
            RankingPeriod.MENSUAL -> DateUtils.monthDateKeys(anchorDateKey)
        }
        val dateKeySet = dateKeys.toSet()
        val schedulesByUid = schedules.associateBy { it.memberUid }
        val members = household.profileList()
        val periodLogs = allLogs.filter { it.dateKey in dateKeySet }

        val rawSummaries = members.map { member ->
            val memberPeriodLogs = periodLogs.filter { it.memberUid == member.uid }
            val choreLogs = memberPeriodLogs.filter { !it.neutral }
            val neutralLogs = memberPeriodLogs.filter { it.neutral }

            val householdHours = choreLogs.sumOf { it.minutes } / 60.0
            val householdPoints = choreLogs.sumOf { it.pointsAwarded }
            val neutralHours = neutralLogs.sumOf { it.minutes } / 60.0

            val dayTotals = mutableMapOf<Int, Double>()
            for (d in 1..7) dayTotals[d] = 0.0

            var workHours = 0.0
            for (dk in dateKeys) {
                val iso = DateUtils.isoDayOfWeek(dk)
                val w = expectedWorkHoursForDate(member.uid, dk, schedulesByUid, vacationDays)
                workHours += w
                dayTotals[iso] = (dayTotals[iso] ?: 0.0) + w
            }
            for (log in choreLogs) {
                val iso = log.dayOfWeek.coerceIn(1, 7)
                dayTotals[iso] = (dayTotals[iso] ?: 0.0) + (log.minutes / 60.0)
            }

            val peakEntry = dayTotals.entries.maxByOrNull { it.value }
            val (earnedAll, spentAll, availAll) = computeWallet(member.uid, allLogs, favorRedemptions)

            MemberLoadSummary(
                member = member,
                householdHours = householdHours,
                householdPoints = householdPoints,
                workHours = workHours,
                totalLoadHours = workHours + householdHours,
                neutralHours = neutralHours,
                totalLoadSharePercent = 0.0,
                householdSharePercent = 0.0,
                dayOfWeekTotals = dayTotals,
                peakDayOfWeek = peakEntry?.takeIf { it.value > 0.0 }?.key,
                peakDayHours = peakEntry?.value ?: 0.0,
                familyPointsEarnedAllTime = earnedAll,
                familyPointsSpentAllTime = spentAll,
                familyPointsAvailable = availAll,
            )
        }

        val totalAllLoad = rawSummaries.sumOf { it.totalLoadHours }
        val totalAllHome = rawSummaries.sumOf { it.householdHours }
        val count = max(1, rawSummaries.size)

        val summaries = rawSummaries.map { s ->
            val totalPct = if (totalAllLoad > 0.0) (s.totalLoadHours / totalAllLoad) * 100.0 else (100.0 / count)
            val homePct = if (totalAllHome > 0.0) (s.householdHours / totalAllHome) * 100.0 else (100.0 / count)
            s.copy(totalLoadSharePercent = totalPct, householdSharePercent = homePct)
        }.sortedByDescending { it.totalLoadHours }

        val maxDayHours = summaries.flatMap { it.dayOfWeekTotals.values }.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0

        val (fairnessLabel, balanced) = evaluateFairness(summaries, totalAllHome)
        val alerts = buildLocalAlerts(summaries, periodLogs, favorRewards)

        return PeriodBalanceSnapshot(
            period = period,
            dateKeys = dateKeys,
            summaries = summaries,
            alerts = alerts,
            fairnessLabel = fairnessLabel,
            fairnessBalanced = balanced,
            maxDayHoursOverall = maxDayHours,
        )
    }

    private fun evaluateFairness(
        summaries: List<MemberLoadSummary>,
        totalHomeHours: Double,
    ): Pair<String, Boolean> {
        if (summaries.size < 2) return "Solo 1 adulto en el hogar" to true
        if (totalHomeHours <= 0.0 && summaries.all { it.totalLoadHours <= 0.0 }) {
            return "Sin registros aún" to true
        }
        val top = summaries.first()
        val bottom = summaries.last()
        val gap = abs(top.totalLoadSharePercent - bottom.totalLoadSharePercent)
        return when {
            gap <= 10.0 -> "Equilibrado (${top.totalLoadSharePercent.roundToLong()}% / ${bottom.totalLoadSharePercent.roundToLong()}%)" to true
            gap <= 20.0 -> "Desequilibrio leve (+${gap.roundToLong()}%)" to false
            else -> "Sobrecarga detectada (+${gap.roundToLong()}%)" to false
        }
    }

    private fun buildLocalAlerts(
        summaries: List<MemberLoadSummary>,
        periodLogs: List<TaskLog>,
        favorRewards: List<FavorReward>,
    ): List<LocalBalanceAlert> {
        val alerts = mutableListOf<LocalBalanceAlert>()
        if (summaries.size < 2) {
            alerts.add(
                LocalBalanceAlert(
                    id = "invite_partner",
                    title = "Comparte tu hogar",
                    message = "Invita a tu pareja con el enlace del hogar en la pestaña Hogar para comparar cargas y recibir sugerencias.",
                    severity = AlertSeverity.INFO,
                )
            )
            return alerts
        }

        val top = summaries.first()
        val bottom = summaries.last()
        val loadGap = top.totalLoadHours - bottom.totalLoadHours
        val loadPctGap = top.totalLoadSharePercent - bottom.totalLoadSharePercent

        val choreLogs = periodLogs.filter { !it.neutral }
        val topTaskEntry = choreLogs
            .groupBy { it.taskName }
            .entries
            .filter { it.value.size >= 2 }
            .maxByOrNull { (_, logs) ->
                logs.count { it.memberUid == top.member.uid }.toDouble() / logs.size
            }

        if (loadPctGap > 15.0 && loadGap >= 1.0) {
            val recommendedTask = topTaskEntry?.key
            alerts.add(
                LocalBalanceAlert(
                    id = "load_gap",
                    title = "${top.member.name} lleva ${DateUtils.formatHours(loadGap)} más",
                    message = if (recommendedTask != null) {
                        "Para compensar, ${top.member.name} podría delegar «$recommendedTask» a ${bottom.member.name} esta semana."
                    } else {
                        "${bottom.member.name} podría asumir parte de las tareas del hogar para equilibrar la semana."
                    },
                    suggestedTaskName = recommendedTask ?: "Hacer la compra",
                    fromUid = top.member.uid,
                    toUid = bottom.member.uid,
                    severity = AlertSeverity.WARNING,
                )
            )
        } else {
            alerts.add(
                LocalBalanceAlert(
                    id = "balanced",
                    title = "¡Buen equilibrio en equipo!",
                    message = "La diferencia de carga total es de ${DateUtils.formatHours(abs(loadGap))}. Seguid cuidando vuestros descansos.",
                    severity = AlertSeverity.BALANCED,
                )
            )
        }

        // Hyper-concentrated task alert
        if (topTaskEntry != null && topTaskEntry.value.size >= 2) {
            val dominantUid = topTaskEntry.value
                .groupBy { it.memberUid }
                .maxByOrNull { it.value.size }?.key
            val ratio = if (dominantUid != null) {
                topTaskEntry.value.count { it.memberUid == dominantUid }.toDouble() / topTaskEntry.value.size
            } else 0.0
            if (dominantUid != null && ratio >= 0.75) {
                val other = summaries.firstOrNull { it.member.uid != dominantUid }
                val ownerName = summaries.firstOrNull { it.member.uid == dominantUid }?.member?.name ?: "Alguien"
                if (other != null && topTaskEntry.key != alerts.firstOrNull()?.suggestedTaskName) {
                    alerts.add(
                        LocalBalanceAlert(
                            id = "concentrated_${topTaskEntry.key}",
                            title = "Tarea muy concentrada: ${topTaskEntry.key}",
                            message = "$ownerName ha realizado el ${(ratio * 100).roundToLong()}% de las veces. ¿Qué tal turnarla con ${other.member.name}?",
                            suggestedTaskName = topTaskEntry.key,
                            fromUid = dominantUid,
                            toUid = other.member.uid,
                            severity = AlertSeverity.INFO,
                        )
                    )
                }
            }
        }

        // Family Points compensation suggestion
        val affordableFavor = favorRewards
            .filter { !it.archived && it.pointsCost <= top.familyPointsAvailable }
            .maxByOrNull { it.pointsCost }
        if (affordableFavor != null && loadPctGap > 12.0) {
            alerts.add(
                LocalBalanceAlert(
                    id = "favor_suggestion",
                    title = "Compensa con Family Points",
                    message = "${top.member.name} tiene ${DateUtils.formatPoints(top.familyPointsAvailable)} pts disponibles: puede canjear «${affordableFavor.name}» (${DateUtils.formatPoints(affordableFavor.pointsCost)} pts).",
                    severity = AlertSeverity.INFO,
                )
            )
        }

        // Neutral self-care visibility alert
        val topNeutral = summaries.maxByOrNull { it.neutralHours }
        val minNeutral = summaries.minByOrNull { it.neutralHours }
        if (topNeutral != null && minNeutral != null && topNeutral.member.uid != minNeutral.member.uid) {
            if (topNeutral.neutralHours - minNeutral.neutralHours >= 2.0) {
                alerts.add(
                    LocalBalanceAlert(
                        id = "self_care_gap",
                        title = "Ojo al tiempo personal y salud",
                        message = "${topNeutral.member.name} dedicó ${DateUtils.formatHours(topNeutral.neutralHours)} a actividades neutras y ${minNeutral.member.name} ${DateUtils.formatHours(minNeutral.neutralHours)}. Reservad un hueco de autocuidado.",
                        severity = AlertSeverity.INFO,
                    )
                )
            }
        }

        return alerts
    }

    fun buildMonthlyShareReport(
        household: Household,
        monthTitle: String,
        snapshot: PeriodBalanceSnapshot,
    ): String {
        val sb = StringBuilder()
        sb.appendLine("Resumen mensual · ${household.name} ($monthTitle)")
        sb.appendLine("Estado: ${snapshot.fairnessLabel}")
        sb.appendLine()
        snapshot.summaries.forEach { s ->
            sb.appendLine("• ${s.member.name}:")
            sb.appendLine("  Carga total: ${DateUtils.formatHours(s.totalLoadHours)} (${s.totalLoadSharePercent.roundToLong()}%)")
            sb.appendLine("  Hogar: ${DateUtils.formatHours(s.householdHours)} (${DateUtils.formatPoints(s.householdPoints)} pts)")
            sb.appendLine("  Trabajo: ${DateUtils.formatHours(s.workHours)}")
            sb.appendLine("  Autocuidado (neutra): ${DateUtils.formatHours(s.neutralHours)}")
            sb.appendLine("  Family Points disponibles: ${DateUtils.formatPoints(s.familyPointsAvailable)} pts")
            s.peakDayOfWeek?.let {
                sb.appendLine("  Día más cargado: ${DateUtils.dayFullLabel(it)} (${DateUtils.formatHours(s.peakDayHours)})")
            }
            sb.appendLine()
        }
        sb.appendLine("Generado con FamilyTeam — Tareas de casa con igualdad")
        return sb.toString().trim()
    }
}
