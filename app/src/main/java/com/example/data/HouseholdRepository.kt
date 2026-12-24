package com.example.data

import android.content.Context
import com.example.R
import com.example.ui.theme.MemberColorPalette
import com.example.util.DateUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom

class HouseholdRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth
    private val random = SecureRandom()

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google primero.")

    private fun generateInviteCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789abcdefghjkmnpqrstuvwxyz"
        return buildString(16) {
            repeat(16) { append(alphabet[random.nextInt(alphabet.length)]) }
        }
    }

    // Data minimization: never read or persist the user's email address in Firestore.
    private fun displayNameForCurrentUser(): String {
        val fromProfile = auth.currentUser?.displayName?.trim().orEmpty()
        if (fromProfile.isNotEmpty()) return fromProfile.substringBefore(" ").take(24)
        return "Miembro"
    }

    private fun initialForName(name: String): String =
        name.trim().firstOrNull()?.uppercase() ?: "A"

    private fun <T> observeList(
        query: Query,
        clazz: Class<T>,
        path: String,
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // ---- Households ----

    fun observeMyHouseholds(): Flow<List<Household>> {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) return flow { emit(emptyList()) }
        val query = db.collection("households")
            .whereArrayContains("memberUids", uid)
        return observeList(query, Household::class.java, "households")
    }

    suspend fun createHousehold(name: String): Result<Household> {
        val cleanName = name.trim().take(60)
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Introduce un nombre para el hogar."))
        var docPath = "households"
        return try {
            val uid = requireUserId()
            val householdRef = db.collection("households").document()
            val householdId = householdRef.id
            docPath = householdRef.path
            val inviteCode = generateInviteCode()
            val displayName = displayNameForCurrentUser()
            val profileMap = mapOf(
                "uid" to uid,
                "name" to displayName,
                "photoInitial" to initialForName(displayName),
                "colorHex" to MemberColorPalette[0],
            )
            val payload = mapOf(
                "name" to cleanName,
                "ownerUid" to uid,
                "memberUids" to listOf(uid),
                "memberProfiles" to mapOf(uid to profileMap),
                "inviteCode" to inviteCode,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            householdRef.set(payload).await()

            // Create invite lookup document
            val invitePayload = mapOf(
                "householdId" to householdId,
                "householdName" to cleanName,
                "createdByUid" to uid,
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("householdInvites").document(inviteCode).set(invitePayload).await()

            // Seed default catalogs (chores, neutral activities, favors, kid tasks) and work schedule
            seedDefaultHouseholdData(householdId, uid)

            Result.success(
                Household(
                    id = householdId,
                    name = cleanName,
                    ownerUid = uid,
                    memberUids = listOf(uid),
                    memberProfiles = mapOf(
                        uid to MemberProfile(
                            uid = uid,
                            name = displayName,
                            photoInitial = initialForName(displayName),
                            colorHex = MemberColorPalette[0],
                        )
                    ),
                    inviteCode = inviteCode,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun seedDefaultHouseholdData(householdId: String, uid: String) {
        val batch = db.batch()
        val hhRef = db.collection("households").document(householdId)

        DefaultCatalogs.defaultTasks.forEach { t ->
            batch.set(
                hhRef.collection("tasks").document(t.id),
                mapOf(
                    "name" to t.name,
                    "category" to t.category.name,
                    "iconName" to t.iconName,
                    "pointsPerHour" to t.pointsPerHour,
                    "neutral" to t.neutral,
                    "custom" to false,
                    "archived" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        }

        DefaultCatalogs.defaultFavors.forEach { f ->
            batch.set(
                hhRef.collection("favorRewards").document(f.id),
                mapOf(
                    "name" to f.name,
                    "category" to f.category.name,
                    "pointsCost" to f.pointsCost,
                    "iconName" to f.iconName,
                    "custom" to false,
                    "archived" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        }

        DefaultCatalogs.defaultKidTasks.forEach { kt ->
            batch.set(
                hhRef.collection("kidTasks").document(kt.id),
                mapOf(
                    "name" to kt.name,
                    "starsReward" to kt.starsReward,
                    "iconName" to kt.iconName,
                    "archived" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
        }

        batch.set(
            hhRef.collection("workSchedules").document(uid),
            mapOf(
                "memberUid" to uid,
                "weeklyHours" to WorkSchedule.defaultWeeklyHours(),
                "summerEnabled" to false,
                "summerStart" to "06-15",
                "summerEnd" to "09-15",
                "summerWeeklyHours" to WorkSchedule.defaultSummerHours(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        )

        batch.commit().await()
    }

    suspend fun joinHouseholdByCode(rawInput: String): Result<String> {
        val code = extractInviteCode(rawInput)
        if (code.length < 8 || !code.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
            return Result.failure(IllegalArgumentException("Código o enlace de invitación no válido."))
        }
        return try {
            val uid = requireUserId()
            val inviteSnap = db.collection("householdInvites").document(code).get().await()
            if (!inviteSnap.exists()) {
                return Result.failure(IllegalStateException("La invitación no existe o ha sido revocada."))
            }
            val active = inviteSnap.getBoolean("active") ?: false
            if (!active) {
                return Result.failure(IllegalStateException("Este enlace de invitación ya no está activo."))
            }
            val householdId = inviteSnap.getString("householdId")
                ?: return Result.failure(IllegalStateException("Invitación incompleta."))

            val displayName = displayNameForCurrentUser()
            val color = MemberColorPalette[1]
            val profileMap = mapOf(
                "uid" to uid,
                "name" to displayName,
                "photoInitial" to initialForName(displayName),
                "colorHex" to color,
            )

            // Update household membership using server-verified pendingInviteCode
            val hhRef = db.collection("households").document(householdId)
            hhRef.update(
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "memberProfiles.$uid" to profileMap,
                    "pendingInviteCode" to code,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            // Create default work schedule for newly joined adult
            val schedRef = hhRef.collection("workSchedules").document(uid)
            val schedSnap = schedRef.get().await()
            if (!schedSnap.exists()) {
                schedRef.set(
                    mapOf(
                        "memberUid" to uid,
                        "weeklyHours" to WorkSchedule.defaultWeeklyHours(),
                        "summerEnabled" to false,
                        "summerStart" to "06-15",
                        "summerEnd" to "09-15",
                        "summerWeeklyHours" to WorkSchedule.defaultSummerHours(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            Result.success(householdId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "householdInvites/$code")
            Result.failure(e)
        }
    }

    suspend fun regenerateInviteCode(household: Household): Result<String> {
        return try {
            val uid = requireUserId()
            val newCode = generateInviteCode()
            val hhRef = db.collection("households").document(household.id)

            // Deactivate old invite if present
            if (household.inviteCode.isNotBlank()) {
                try {
                    db.collection("householdInvites").document(household.inviteCode)
                        .update(mapOf("active" to false, "updatedAt" to FieldValue.serverTimestamp()))
                        .await()
                } catch (_: Exception) {
                    // Old invite may already be missing; proceed safely
                }
            }

            db.collection("householdInvites").document(newCode).set(
                mapOf(
                    "householdId" to household.id,
                    "householdName" to household.name,
                    "createdByUid" to uid,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            hhRef.update(
                mapOf(
                    "inviteCode" to newCode,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            Result.success(newCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "households/${household.id}")
            Result.failure(e)
        }
    }

    suspend fun updateHouseholdName(householdId: String, newName: String): Result<Unit> {
        val clean = newName.trim().take(60)
        if (clean.isBlank()) return Result.failure(IllegalArgumentException("El nombre no puede estar vacío."))
        return try {
            requireUserId()
            db.collection("households").document(householdId)
                .update(mapOf("name" to clean, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "households/$householdId")
            Result.failure(e)
        }
    }

    suspend fun updateCategoryColors(
        householdId: String,
        colors: Map<String, String>,
    ): Result<Unit> {
        val validHex = Regex("^#[0-9A-Fa-f]{6}$")
        val sanitized = colors
            .filter { (k, v) -> k.length in 1..40 && validHex.matches(v) }
            .entries.take(16).associate { it.key to it.value.uppercase() }
        return try {
            requireUserId()
            db.collection("households").document(householdId)
                .update(
                    mapOf(
                        "categoryColors" to sanitized,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "households/$householdId")
            Result.failure(e)
        }
    }

    suspend fun updateMemberProfile(
        householdId: String,
        profile: MemberProfile,
    ): Result<Unit> {
        val cleanName = profile.name.trim().take(24)
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("El nombre no puede estar vacío."))
        return try {
            requireUserId()
            db.collection("households").document(householdId)
                .update(
                    mapOf(
                        "memberProfiles.${profile.uid}" to mapOf(
                            "uid" to profile.uid,
                            "name" to cleanName,
                            "photoInitial" to initialForName(cleanName),
                            "colorHex" to profile.colorHex,
                        ),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "households/$householdId")
            Result.failure(e)
        }
    }

    suspend fun leaveHousehold(household: Household): Result<Unit> {
        return try {
            val uid = requireUserId()
            if (uid == household.ownerUid) {
                return Result.failure(IllegalStateException("El creador del hogar no puede salir sin eliminarlo."))
            }
            val remaining = household.memberUids.filter { it != uid }
            db.collection("households").document(household.id)
                .update(
                    mapOf(
                        "memberUids" to remaining,
                        "memberProfiles.$uid" to FieldValue.delete(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "households/${household.id}")
            Result.failure(e)
        }
    }

    /**
     * Permanently deletes the signed-in user's personal data and Firebase Auth account.
     * - For households owned by the user, deletes all subcollections, invite doc, and household doc.
     * - For households joined as a member, removes their schedule and profile/membership.
     */
    suspend fun deleteMyAccountAndData(households: List<Household>): Result<Unit> {
        return try {
            val user = auth.currentUser
                ?: return Result.failure(IllegalStateException("Debes iniciar sesión con Google primero."))
            val uid = user.uid

            // Firebase Auth requires a recent sign-in (~5 min) to delete an account.
            // Check before erasing Firestore data so we never leave the account half-deleted.
            val lastSignIn = user.metadata?.lastSignInTimestamp ?: 0L
            val ageMs = System.currentTimeMillis() - lastSignIn
            if (lastSignIn > 0L && ageMs > 4L * 60L * 1000L) {
                return Result.failure(
                    IllegalStateException(
                        "Por seguridad de Google, cierra sesión, vuelve a iniciar sesión y pulsa de nuevo «Eliminar mi cuenta y datos»."
                    )
                )
            }

            val subcollections = listOf(
                "tasks",
                "taskLogs",
                "extraordinaryTasks",
                "workSchedules",
                "vacationDays",
                "suggestions",
                "favorRewards",
                "favorRedemptions",
                "kids",
                "kidTasks",
                "kidLogs",
                "kidGoals",
            )

            for (hh in households) {
                val hhRef = db.collection("households").document(hh.id)
                if (hh.ownerUid == uid) {
                    for (sub in subcollections) {
                        val snap = hhRef.collection(sub).get().await()
                        snap.documents.chunked(400).forEach { chunk ->
                            val batch = db.batch()
                            chunk.forEach { batch.delete(it.reference) }
                            batch.commit().await()
                        }
                    }
                    if (hh.inviteCode.isNotBlank()) {
                        try {
                            db.collection("householdInvites").document(hh.inviteCode).delete().await()
                        } catch (_: Exception) {
                            // Invite may already be deleted
                        }
                    }
                    hhRef.delete().await()
                } else if (uid in hh.memberUids) {
                    try {
                        hhRef.collection("workSchedules").document(uid).delete().await()
                    } catch (_: Exception) {
                        // Schedule might not exist yet
                    }
                    val remaining = hh.memberUids.filter { it != uid }
                    hhRef.update(
                        mapOf(
                            "memberUids" to remaining,
                            "memberProfiles.$uid" to FieldValue.delete(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }

            user.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: FirebaseAuthRecentLoginRequiredException) {
            Result.failure(
                IllegalStateException(
                    "Por seguridad de Google, cierra sesión, vuelve a iniciar sesión y reintenta eliminar tu cuenta."
                )
            )
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "account/${auth.currentUser?.uid.orEmpty()}")
            Result.failure(e)
        }
    }

    // ---- Real-time Subcollection Streams ----

    fun observeTasks(householdId: String): Flow<List<HouseholdTask>> =
        observeList(
            db.collection("households").document(householdId).collection("tasks"),
            HouseholdTask::class.java,
            "households/$householdId/tasks"
        )

    fun observeTaskLogs(householdId: String): Flow<List<TaskLog>> =
        observeList(
            db.collection("households").document(householdId).collection("taskLogs"),
            TaskLog::class.java,
            "households/$householdId/taskLogs"
        )

    fun observeExtraordinaryTasks(householdId: String): Flow<List<ExtraordinaryTask>> =
        observeList(
            db.collection("households").document(householdId).collection("extraordinaryTasks"),
            ExtraordinaryTask::class.java,
            "households/$householdId/extraordinaryTasks"
        )

    fun observeWorkSchedules(householdId: String): Flow<List<WorkSchedule>> =
        observeList(
            db.collection("households").document(householdId).collection("workSchedules"),
            WorkSchedule::class.java,
            "households/$householdId/workSchedules"
        )

    fun observeVacationDays(householdId: String): Flow<List<VacationDay>> =
        observeList(
            db.collection("households").document(householdId).collection("vacationDays"),
            VacationDay::class.java,
            "households/$householdId/vacationDays"
        )

    fun observeSuggestions(householdId: String): Flow<List<DelegationSuggestion>> =
        observeList(
            db.collection("households").document(householdId).collection("suggestions"),
            DelegationSuggestion::class.java,
            "households/$householdId/suggestions"
        )

    fun observeFavorRewards(householdId: String): Flow<List<FavorReward>> =
        observeList(
            db.collection("households").document(householdId).collection("favorRewards"),
            FavorReward::class.java,
            "households/$householdId/favorRewards"
        )

    fun observeFavorRedemptions(householdId: String): Flow<List<FavorRedemption>> =
        observeList(
            db.collection("households").document(householdId).collection("favorRedemptions"),
            FavorRedemption::class.java,
            "households/$householdId/favorRedemptions"
        )

    fun observeKids(householdId: String): Flow<List<KidProfile>> =
        observeList(
            db.collection("households").document(householdId).collection("kids"),
            KidProfile::class.java,
            "households/$householdId/kids"
        )

    fun observeKidTasks(householdId: String): Flow<List<KidTask>> =
        observeList(
            db.collection("households").document(householdId).collection("kidTasks"),
            KidTask::class.java,
            "households/$householdId/kidTasks"
        )

    fun observeKidLogs(householdId: String): Flow<List<KidLog>> =
        observeList(
            db.collection("households").document(householdId).collection("kidLogs"),
            KidLog::class.java,
            "households/$householdId/kidLogs"
        )

    fun observeKidGoals(householdId: String): Flow<List<KidGoal>> =
        observeList(
            db.collection("households").document(householdId).collection("kidGoals"),
            KidGoal::class.java,
            "households/$householdId/kidGoals"
        )

    // ---- Tasks & Neutral Activities ----

    suspend fun saveTask(
        householdId: String,
        existingId: String?,
        name: String,
        category: TaskCategory,
        iconName: String,
        pointsPerHour: Double,
    ): Result<Unit> {
        val cleanName = name.trim().take(60)
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("El nombre es obligatorio."))
        val safeNeutral = category.neutralCategory
        val safePts = if (safeNeutral) 0.0 else pointsPerHour.coerceIn(0.0, 20.0)
        val col = db.collection("households").document(householdId).collection("tasks")
        return try {
            requireUserId()
            if (existingId.isNullOrBlank()) {
                col.document().set(
                    mapOf(
                        "name" to cleanName,
                        "category" to category.name,
                        "iconName" to iconName.take(40),
                        "pointsPerHour" to safePts,
                        "neutral" to safeNeutral,
                        "custom" to true,
                        "archived" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                col.document(existingId).update(
                    mapOf(
                        "name" to cleanName,
                        "category" to category.name,
                        "iconName" to iconName.take(40),
                        "pointsPerHour" to safePts,
                        "neutral" to safeNeutral,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, col.path)
            Result.failure(e)
        }
    }

    suspend fun archiveTask(householdId: String, taskId: String, archived: Boolean): Result<Unit> {
        val ref = db.collection("households").document(householdId).collection("tasks").document(taskId)
        return try {
            requireUserId()
            ref.update(mapOf("archived" to archived, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    // ---- Task Logs ----

    suspend fun logTask(
        householdId: String,
        task: HouseholdTask,
        memberUid: String,
        dateKey: String,
        minutes: Int,
        note: String? = null,
    ): Result<Unit> {
        val safeMinutes = minutes.coerceIn(1, 1440)
        val ptsPerHour = if (task.neutral) 0.0 else task.pointsPerHour.coerceIn(0.0, 20.0)
        val awarded = if (task.neutral) 0.0 else com.example.domain.BalanceCalculator.calculatePoints(ptsPerHour, safeMinutes)
        val col = db.collection("households").document(householdId).collection("taskLogs")
        return try {
            requireUserId()
            val payload = mutableMapOf<String, Any?>(
                "taskId" to task.id,
                "taskName" to task.name.take(60),
                "category" to task.category,
                "memberUid" to memberUid,
                "dateKey" to dateKey,
                "dayOfWeek" to DateUtils.isoDayOfWeek(dateKey),
                "minutes" to safeMinutes,
                "pointsPerHourSnapshot" to ptsPerHour,
                "pointsAwarded" to awarded,
                "neutral" to task.neutral,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val cleanNote = note?.trim()?.take(200)
            if (!cleanNote.isNullOrEmpty()) payload["note"] = cleanNote
            col.document().set(payload.filterValues { it != null }).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, col.path)
            Result.failure(e)
        }
    }

    suspend fun deleteTaskLog(householdId: String, logId: String): Result<Unit> {
        val ref = db.collection("households").document(householdId).collection("taskLogs").document(logId)
        return try {
            requireUserId()
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    // ---- Extraordinary Pending Tasks ----

    suspend fun saveExtraordinaryTask(
        householdId: String,
        existingId: String?,
        title: String,
        category: TaskCategory,
        estimatedMinutes: Int,
        pointsPerHour: Double,
        assignedMemberUid: String?,
        note: String?,
    ): Result<Unit> {
        val cleanTitle = title.trim().take(80)
        if (cleanTitle.isBlank()) return Result.failure(IllegalArgumentException("Escribe un nombre para la tarea."))
        val safeMinutes = estimatedMinutes.coerceIn(1, 1440)
        val safeNeutral = category.neutralCategory
        val safePts = if (safeNeutral) 0.0 else pointsPerHour.coerceIn(0.0, 20.0)
        val cleanAssigned = assignedMemberUid?.trim()?.takeIf { it.isNotEmpty() }
        val cleanNote = note?.trim()?.take(200)?.takeIf { it.isNotEmpty() }
        val col = db.collection("households").document(householdId).collection("extraordinaryTasks")
        return try {
            val uid = requireUserId()
            if (existingId.isNullOrBlank()) {
                val payload = mutableMapOf<String, Any>(
                    "title" to cleanTitle,
                    "category" to category.name,
                    "estimatedMinutes" to safeMinutes,
                    "pointsPerHour" to safePts,
                    "neutral" to safeNeutral,
                    "status" to ExtraordinaryTaskStatus.PENDIENTE.name,
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (cleanAssigned != null) payload["assignedMemberUid"] = cleanAssigned
                if (cleanNote != null) payload["note"] = cleanNote
                col.document().set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "title" to cleanTitle,
                    "category" to category.name,
                    "estimatedMinutes" to safeMinutes,
                    "pointsPerHour" to safePts,
                    "neutral" to safeNeutral,
                    "assignedMemberUid" to (cleanAssigned ?: FieldValue.delete()),
                    "note" to (cleanNote ?: FieldValue.delete()),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                col.document(existingId).update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, col.path)
            Result.failure(e)
        }
    }

    suspend fun deleteExtraordinaryTask(householdId: String, extraId: String): Result<Unit> {
        val ref = db.collection("households").document(householdId).collection("extraordinaryTasks").document(extraId)
        return try {
            requireUserId()
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun completeExtraordinaryTask(
        householdId: String,
        extra: ExtraordinaryTask,
        memberUid: String,
        dateKey: String,
        minutes: Int,
        note: String?,
    ): Result<Unit> {
        val safeMinutes = minutes.coerceIn(1, 1440)
        val ptsPerHour = if (extra.neutral) 0.0 else extra.pointsPerHour.coerceIn(0.0, 20.0)
        val awarded = if (extra.neutral) 0.0 else com.example.domain.BalanceCalculator.calculatePoints(ptsPerHour, safeMinutes)
        val hhRef = db.collection("households").document(householdId)
        val logRef = hhRef.collection("taskLogs").document()
        val extraRef = hhRef.collection("extraordinaryTasks").document(extra.id)
        return try {
            requireUserId()
            val batch = db.batch()
            val logPayload = mutableMapOf<String, Any>(
                "taskId" to "extra_${extra.id}",
                "taskName" to extra.title.take(60),
                "category" to extra.category,
                "memberUid" to memberUid,
                "dateKey" to dateKey,
                "dayOfWeek" to DateUtils.isoDayOfWeek(dateKey),
                "minutes" to safeMinutes,
                "pointsPerHourSnapshot" to ptsPerHour,
                "pointsAwarded" to awarded,
                "neutral" to extra.neutral,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val cleanNote = note?.trim()?.take(200)?.takeIf { it.isNotEmpty() }
            if (cleanNote != null) logPayload["note"] = cleanNote
            batch.set(logRef, logPayload)

            batch.update(
                extraRef,
                mapOf(
                    "status" to ExtraordinaryTaskStatus.COMPLETADA.name,
                    "completedByUid" to memberUid,
                    "completedLogId" to logRef.id,
                    "completedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, extraRef.path)
            Result.failure(e)
        }
    }

    // ---- Work Schedules & Vacation Days ----

    suspend fun saveWorkSchedule(householdId: String, schedule: WorkSchedule): Result<Unit> {
        val uid = schedule.memberUid.ifBlank { requireUserId() }
        val ref = db.collection("households").document(householdId).collection("workSchedules").document(uid)
        return try {
            requireUserId()
            val snap = ref.get().await()
            val cleanWeekly = (1..7).associate { d -> d.toString() to (schedule.weeklyHours[d.toString()] ?: 0.0).coerceIn(0.0, 24.0) }
            val cleanSummer = (1..7).associate { d -> d.toString() to (schedule.summerWeeklyHours[d.toString()] ?: 0.0).coerceIn(0.0, 24.0) }
            if (snap.exists()) {
                val updates = mutableMapOf<String, Any?>(
                    "weeklyHours" to cleanWeekly,
                    "summerEnabled" to schedule.summerEnabled,
                    "summerStart" to schedule.summerStart,
                    "summerEnd" to schedule.summerEnd,
                    "summerWeeklyHours" to cleanSummer,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                schedule.lastVacationPromptWeek?.let { updates["lastVacationPromptWeek"] = it.take(16) }
                ref.update(updates.filterValues { it != null }).await()
            } else {
                val createMap = mutableMapOf<String, Any?>(
                    "memberUid" to uid,
                    "weeklyHours" to cleanWeekly,
                    "summerEnabled" to schedule.summerEnabled,
                    "summerStart" to schedule.summerStart,
                    "summerEnd" to schedule.summerEnd,
                    "summerWeeklyHours" to cleanSummer,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                schedule.lastVacationPromptWeek?.let { createMap["lastVacationPromptWeek"] = it.take(16) }
                ref.set(createMap.filterValues { it != null }).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun markVacationPromptAnswered(householdId: String, memberUid: String, weekKey: String): Result<Unit> {
        val ref = db.collection("households").document(householdId).collection("workSchedules").document(memberUid)
        return try {
            requireUserId()
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "lastVacationPromptWeek" to weekKey.take(16),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "memberUid" to memberUid,
                        "weeklyHours" to WorkSchedule.defaultWeeklyHours(),
                        "summerEnabled" to false,
                        "summerStart" to "06-15",
                        "summerEnd" to "09-15",
                        "summerWeeklyHours" to WorkSchedule.defaultSummerHours(),
                        "lastVacationPromptWeek" to weekKey.take(16),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun addVacationDay(
        householdId: String,
        dateKey: String,
        type: VacationType,
        memberUid: String?,
        overrideHours: Double,
        label: String,
    ): Result<Unit> {
        val col = db.collection("households").document(householdId).collection("vacationDays")
        return try {
            val uid = requireUserId()
            val payload = mutableMapOf<String, Any?>(
                "dateKey" to dateKey,
                "type" to type.name,
                "overrideHours" to overrideHours.coerceIn(0.0, 24.0),
                "label" to label.trim().take(80),
                "createdByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (type != VacationType.FESTIVO_HOGAR && !memberUid.isNullOrBlank()) {
                payload["memberUid"] = memberUid
            }
            col.document().set(payload.filterValues { it != null }).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, col.path)
            Result.failure(e)
        }
    }

    suspend fun addVacationRange(
        householdId: String,
        dateKeys: List<String>,
        type: VacationType,
        memberUid: String?,
        overrideHours: Double,
        label: String,
    ): Result<Int> {
        if (dateKeys.isEmpty()) return Result.failure(IllegalArgumentException("Selecciona al menos una fecha."))
        val col = db.collection("households").document(householdId).collection("vacationDays")
        return try {
            val uid = requireUserId()
            val cleanHours = overrideHours.coerceIn(0.0, 24.0)
            val cleanLabel = label.trim().take(80)
            val batch = db.batch()
            dateKeys.distinct().take(31).forEach { dk ->
                val payload = mutableMapOf<String, Any?>(
                    "dateKey" to dk,
                    "type" to type.name,
                    "overrideHours" to cleanHours,
                    "label" to cleanLabel,
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (type != VacationType.FESTIVO_HOGAR && !memberUid.isNullOrBlank()) {
                    payload["memberUid"] = memberUid
                }
                batch.set(col.document(), payload.filterValues { it != null })
            }
            batch.commit().await()
            Result.success(dateKeys.distinct().take(31).size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, col.path)
            Result.failure(e)
        }
    }

    suspend fun deleteVacationDay(householdId: String, dayId: String): Result<Unit> {
        val ref = db.collection("households").document(householdId).collection("vacationDays").document(dayId)
        return try {
            requireUserId()
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    // ---- Delegation Suggestions ----

    suspend fun sendDelegationSuggestion(
        householdId: String,
        taskName: String,
        toUid: String,
        reason: String,
    ): Result<Unit> {
        val col = db.collection("households").document(householdId).collection("suggestions")
        return try {
            val uid = requireUserId()
            col.document().set(
                mapOf(
                    "taskName" to taskName.trim().take(60),
                    "fromUid" to uid,
                    "toUid" to toUid,
                    "reason" to reason.trim().take(240),
                    "status" to SuggestionStatus.PENDIENTE.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, col.path)
            Result.failure(e)
        }
    }

    suspend fun updateSuggestionStatus(
        householdId: String,
        suggestionId: String,
        status: SuggestionStatus,
    ): Result<Unit> {
        val ref = db.collection("households").document(householdId).collection("suggestions").document(suggestionId)
        return try {
            requireUserId()
            ref.update(mapOf("status" to status.name, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    // ---- Family Points Favors ----

    suspend fun saveFavorReward(
        householdId: String,
        existingId: String?,
        name: String,
        category: FavorCategory,
        pointsCost: Double,
        iconName: String,
    ): Result<Unit> {
        val cleanName = name.trim().take(60)
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("El nombre del favor es obligatorio."))
        val safeCost = pointsCost.coerceIn(0.5, 500.0)
        val col = db.collection("households").document(householdId).collection("favorRewards")
        return try {
            requireUserId()
            if (existingId.isNullOrBlank()) {
                col.document().set(
                    mapOf(
                        "name" to cleanName,
                        "category" to category.name,
                        "pointsCost" to safeCost,
                        "iconName" to iconName.take(40),
                        "custom" to true,
                        "archived" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                col.document(existingId).update(
                    mapOf(
                        "name" to cleanName,
                        "category" to category.name,
                        "pointsCost" to safeCost,
                        "iconName" to iconName.take(40),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, col.path)
            Result.failure(e)
        }
    }

    suspend fun redeemFavor(
        householdId: String,
        reward: FavorReward,
        providerUid: String,
        targetDate: String?,
        note: String?,
    ): Result<Unit> {
        val col = db.collection("households").document(householdId).collection("favorRedemptions")
        return try {
            val uid = requireUserId()
            val payload = mutableMapOf<String, Any?>(
                "rewardId" to reward.id,
                "rewardName" to reward.name.take(60),
                "requesterUid" to uid,
                "providerUid" to providerUid,
                "pointsCostSnapshot" to reward.pointsCost.coerceIn(0.5, 500.0),
                "status" to RedemptionStatus.PENDIENTE.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!targetDate.isNullOrBlank()) payload["targetDate"] = targetDate
            val cleanNote = note?.trim()?.take(200)
            if (!cleanNote.isNullOrEmpty()) payload["note"] = cleanNote
            col.document().set(payload.filterValues { it != null }).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, col.path)
            Result.failure(e)
        }
    }

    suspend fun updateRedemptionStatus(
        householdId: String,
        redemptionId: String,
        status: RedemptionStatus,
    ): Result<Unit> {
        val ref = db.collection("households").document(householdId).collection("favorRedemptions").document(redemptionId)
        return try {
            requireUserId()
            ref.update(mapOf("status" to status.name, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    // ---- Kids Section ----

    suspend fun addKid(
        householdId: String,
        name: String,
        pronoun: KidPronoun,
        colorHex: String,
        avatarIcon: String,
    ): Result<Unit> {
        val cleanName = name.trim().take(40)
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Escribe el nombre."))
        val col = db.collection("households").document(householdId).collection("kids")
        return try {
            requireUserId()
            col.document().set(
                mapOf(
                    "name" to cleanName,
                    "pronounLabel" to pronoun.name,
                    "colorHex" to colorHex,
                    "avatarIcon" to avatarIcon.take(40),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, col.path)
            Result.failure(e)
        }
    }

    suspend fun deleteKid(householdId: String, kidId: String): Result<Unit> {
        val ref = db.collection("households").document(householdId).collection("kids").document(kidId)
        return try {
            requireUserId()
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun addKidTask(
        householdId: String,
        name: String,
        starsReward: Int,
        iconName: String,
    ): Result<Unit> {
        val clean = name.trim().take(60)
        if (clean.isBlank()) return Result.failure(IllegalArgumentException("Escribe el nombre de la tarea."))
        val col = db.collection("households").document(householdId).collection("kidTasks")
        return try {
            requireUserId()
            col.document().set(
                mapOf(
                    "name" to clean,
                    "starsReward" to starsReward.coerceIn(1, 20),
                    "iconName" to iconName.take(40),
                    "archived" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, col.path)
            Result.failure(e)
        }
    }

    suspend fun logKidTask(
        householdId: String,
        kidId: String,
        task: KidTask,
    ): Result<Unit> {
        val col = db.collection("households").document(householdId).collection("kidLogs")
        return try {
            val uid = requireUserId()
            col.document().set(
                mapOf(
                    "kidId" to kidId,
                    "kidTaskId" to task.id,
                    "taskName" to task.name.take(60),
                    "starsAwarded" to task.starsReward.coerceIn(1, 20),
                    "dateKey" to DateUtils.todayKey(),
                    "loggedByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, col.path)
            Result.failure(e)
        }
    }

    suspend fun addKidGoal(
        householdId: String,
        kidId: String,
        title: String,
        starsRequired: Int,
    ): Result<Unit> {
        val clean = title.trim().take(60)
        if (clean.isBlank()) return Result.failure(IllegalArgumentException("Escribe la meta o premio."))
        val col = db.collection("households").document(householdId).collection("kidGoals")
        return try {
            requireUserId()
            col.document().set(
                mapOf(
                    "kidId" to kidId,
                    "title" to clean,
                    "starsRequired" to starsRequired.coerceIn(1, 500),
                    "redeemed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, col.path)
            Result.failure(e)
        }
    }

    suspend fun redeemKidGoal(householdId: String, goalId: String): Result<Unit> {
        val ref = db.collection("households").document(householdId).collection("kidGoals").document(goalId)
        return try {
            requireUserId()
            ref.update(
                mapOf(
                    "redeemed" to true,
                    "redeemedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    companion object {
        fun extractInviteCode(raw: String): String {
            val trimmed = raw.trim()
            val queryIdx = trimmed.indexOf("code=")
            if (queryIdx >= 0) {
                return trimmed.substring(queryIdx + 5).substringBefore("&").trim()
            }
            return trimmed
        }

        fun buildShareLink(code: String): String = "familyteam://join?code=$code"

        fun buildShareMessage(householdName: String, code: String): String =
            "Únete a nuestro hogar «$householdName» en FamilyTeam (Tareas de casa con igualdad) para repartir tareas y equilibrar nuestra carga.\n\n" +
                "1. Abre la app FamilyTeam y pulsa «Unirse con código».\n" +
                "2. Introduce este código privado: $code\n\n" +
                "Si ya tienes la app instalada, también puedes abrir este enlace directo:\n" +
                "familyteam://join?code=$code"
    }
}
