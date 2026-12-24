package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
enum class TaskCategory(val label: String, val neutralCategory: Boolean = false) {
    COCINA("Cocina"),
    LIMPIEZA("Limpieza"),
    ROPA("Ropa"),
    COMPRAS_GESTION("Compras y Gestión"),
    CARGA_MENTAL("Carga Mental"),
    CUIDADO_FAMILIAR("Cuidado Familiar"),
    HOGAR_MASCOTAS("Hogar y Mascotas"),
    NEUTRA_AUTOCUIDADO("Neutra / Autocuidado", neutralCategory = true);

    companion object {
        fun fromRaw(raw: String): TaskCategory =
            entries.firstOrNull { it.name == raw } ?: HOGAR_MASCOTAS
    }
}

@Keep
enum class VacationType(val label: String) {
    FESTIVO_HOGAR("Festivo del hogar"),
    VACACIONES_PERSONAL("Vacaciones"),
    EXCEPCION_HORAS("Ajuste de jornada");

    companion object {
        fun fromRaw(raw: String): VacationType =
            entries.firstOrNull { it.name == raw } ?: VACACIONES_PERSONAL
    }
}

@Keep
enum class FavorCategory(val label: String) {
    TIEMPO_LIBRE("Tiempo libre"),
    CUIDADO_EXTRA("Cuidados y extras");

    companion object {
        fun fromRaw(raw: String): FavorCategory =
            entries.firstOrNull { it.name == raw } ?: CUIDADO_EXTRA
    }
}

@Keep
enum class RedemptionStatus(val label: String) {
    PENDIENTE("Pendiente"),
    ACEPTADO("Aceptado"),
    DISFRUTADO("Disfrutado"),
    CANCELADO("Cancelado");

    companion object {
        fun fromRaw(raw: String): RedemptionStatus =
            entries.firstOrNull { it.name == raw } ?: PENDIENTE
    }
}

@Keep
enum class SuggestionStatus(val label: String) {
    PENDIENTE("Pendiente"),
    ACEPTADA("Aceptada"),
    DESCARTADA("Descartada");

    companion object {
        fun fromRaw(raw: String): SuggestionStatus =
            entries.firstOrNull { it.name == raw } ?: PENDIENTE
    }
}

@Keep
enum class KidPronoun(val label: String) {
    NINO("Niño"),
    NINA("Niña"),
    NINE("Niñe");

    companion object {
        fun fromRaw(raw: String): KidPronoun =
            entries.firstOrNull { it.name == raw } ?: NINE
    }
}

@Keep
@IgnoreExtraProperties
data class MemberProfile(
    val uid: String = "",
    val name: String = "",
    val photoInitial: String = "?",
    val colorHex: String = "#2B6B62",
)

@Keep
@IgnoreExtraProperties
data class Household(
    @DocumentId val id: String = "",
    val name: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val memberProfiles: Map<String, MemberProfile> = emptyMap(),
    val inviteCode: String = "",
    val pendingInviteCode: String? = null,
    val categoryColors: Map<String, String> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun profileList(): List<MemberProfile> =
        memberUids.map { uid ->
            memberProfiles[uid]?.takeIf { it.name.isNotBlank() }
                ?: MemberProfile(uid = uid, name = "Miembro", photoInitial = "M")
        }

    fun memberName(uid: String): String =
        memberProfiles[uid]?.name?.takeIf { it.isNotBlank() } ?: "Miembro"

    fun colorHexForKey(key: String): String =
        com.example.ui.theme.categoryColorHex(key, categoryColors)

    fun colorForKey(key: String): androidx.compose.ui.graphics.Color =
        com.example.ui.theme.categoryColor(key, categoryColors)
}

@Keep
@IgnoreExtraProperties
data class HouseholdInvite(
    @DocumentId val code: String = "",
    val householdId: String = "",
    val householdName: String = "",
    val createdByUid: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class HouseholdTask(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = TaskCategory.COCINA.name,
    val iconName: String = "task",
    val pointsPerHour: Double = 1.0,
    val neutral: Boolean = false,
    val custom: Boolean = false,
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun categoryEnum(): TaskCategory = TaskCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class TaskLog(
    @DocumentId val id: String = "",
    val taskId: String = "",
    val taskName: String = "",
    val category: String = TaskCategory.COCINA.name,
    val memberUid: String = "",
    val dateKey: String = "",
    val dayOfWeek: Int = 1,
    val minutes: Int = 30,
    val pointsPerHourSnapshot: Double = 1.0,
    val pointsAwarded: Double = 0.5,
    val neutral: Boolean = false,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun categoryEnum(): TaskCategory = TaskCategory.fromRaw(category)
}

@Keep
enum class ExtraordinaryTaskStatus(val label: String) {
    PENDIENTE("Pendiente"),
    COMPLETADA("Completada");

    companion object {
        fun fromRaw(raw: String): ExtraordinaryTaskStatus =
            entries.firstOrNull { it.name == raw } ?: PENDIENTE
    }
}

@Keep
@IgnoreExtraProperties
data class ExtraordinaryTask(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = TaskCategory.COMPRAS_GESTION.name,
    val estimatedMinutes: Int = 60,
    val pointsPerHour: Double = 1.5,
    val neutral: Boolean = false,
    val assignedMemberUid: String? = null,
    val note: String? = null,
    val status: String = ExtraordinaryTaskStatus.PENDIENTE.name,
    val createdByUid: String = "",
    val completedByUid: String? = null,
    val completedLogId: String? = null,
    @ServerTimestamp val completedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun categoryEnum(): TaskCategory = TaskCategory.fromRaw(category)
    fun statusEnum(): ExtraordinaryTaskStatus = ExtraordinaryTaskStatus.fromRaw(status)

    fun toHouseholdTask(): HouseholdTask = HouseholdTask(
        id = "extra_$id",
        name = title.take(60),
        category = category,
        iconName = iconForCategory(categoryEnum()),
        pointsPerHour = pointsPerHour,
        neutral = neutral,
        custom = true,
        archived = false,
    )

    companion object {
        fun iconForCategory(category: TaskCategory): String = when (category) {
            TaskCategory.COCINA -> "restaurant"
            TaskCategory.LIMPIEZA -> "cleaning"
            TaskCategory.ROPA -> "local_laundry"
            TaskCategory.COMPRAS_GESTION -> "shopping_cart"
            TaskCategory.CARGA_MENTAL -> "psychology"
            TaskCategory.CUIDADO_FAMILIAR -> "family"
            TaskCategory.HOGAR_MASCOTAS -> "home"
            TaskCategory.NEUTRA_AUTOCUIDADO -> "self_improvement"
        }
    }
}

@Keep
@IgnoreExtraProperties
data class WorkSchedule(
    @DocumentId val id: String = "",
    val memberUid: String = "",
    val weeklyHours: Map<String, Double> = defaultWeeklyHours(),
    val summerEnabled: Boolean = false,
    val summerStart: String = "06-15",
    val summerEnd: String = "09-15",
    val summerWeeklyHours: Map<String, Double> = defaultSummerHours(),
    val lastVacationPromptWeek: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    companion object {
        fun defaultWeeklyHours(): Map<String, Double> = mapOf(
            "1" to 8.0,
            "2" to 8.0,
            "3" to 8.0,
            "4" to 8.0,
            "5" to 7.0,
            "6" to 0.0,
            "7" to 0.0,
        )

        fun defaultSummerHours(): Map<String, Double> = mapOf(
            "1" to 7.0,
            "2" to 7.0,
            "3" to 7.0,
            "4" to 7.0,
            "5" to 6.0,
            "6" to 0.0,
            "7" to 0.0,
        )
    }
}

@Keep
@IgnoreExtraProperties
data class VacationDay(
    @DocumentId val id: String = "",
    val dateKey: String = "",
    val type: String = VacationType.VACACIONES_PERSONAL.name,
    val memberUid: String? = null,
    val overrideHours: Double = 0.0,
    val label: String = "",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun typeEnum(): VacationType = VacationType.fromRaw(type)
}

@Keep
@IgnoreExtraProperties
data class DelegationSuggestion(
    @DocumentId val id: String = "",
    val taskName: String = "",
    val fromUid: String = "",
    val toUid: String = "",
    val reason: String = "",
    val status: String = SuggestionStatus.PENDIENTE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun statusEnum(): SuggestionStatus = SuggestionStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class FavorReward(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = FavorCategory.TIEMPO_LIBRE.name,
    val pointsCost: Double = 4.0,
    val iconName: String = "gift",
    val custom: Boolean = false,
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun categoryEnum(): FavorCategory = FavorCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class FavorRedemption(
    @DocumentId val id: String = "",
    val rewardId: String = "",
    val rewardName: String = "",
    val requesterUid: String = "",
    val providerUid: String = "",
    val pointsCostSnapshot: Double = 4.0,
    val targetDate: String? = null,
    val note: String? = null,
    val status: String = RedemptionStatus.PENDIENTE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun statusEnum(): RedemptionStatus = RedemptionStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class KidProfile(
    @DocumentId val id: String = "",
    val name: String = "",
    val pronounLabel: String = KidPronoun.NINE.name,
    val colorHex: String = "#D99B38",
    val avatarIcon: String = "star",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun pronounEnum(): KidPronoun = KidPronoun.fromRaw(pronounLabel)
}

@Keep
@IgnoreExtraProperties
data class KidTask(
    @DocumentId val id: String = "",
    val name: String = "",
    val starsReward: Int = 1,
    val iconName: String = "star",
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class KidLog(
    @DocumentId val id: String = "",
    val kidId: String = "",
    val kidTaskId: String = "",
    val taskName: String = "",
    val starsAwarded: Int = 1,
    val dateKey: String = "",
    val loggedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class KidGoal(
    @DocumentId val id: String = "",
    val kidId: String = "",
    val title: String = "",
    val starsRequired: Int = 10,
    val redeemed: Boolean = false,
    @ServerTimestamp val redeemedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
