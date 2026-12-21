package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.local.StudyProgramSeedData
import com.example.data.local.StudySessionEntity
import com.example.data.remote.AuthManager
import com.example.data.remote.CommunityThemeDoc
import com.example.data.remote.FamilyHouseholdDoc
import com.example.data.remote.FamilySessionDoc
import com.example.data.remote.OperationType
import com.example.data.remote.PersonalSessionDoc
import com.example.data.remote.UserProfileDoc
import com.example.data.remote.handleFirestoreError
import com.example.i18n.txt
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class FamilyAndCommunityRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private val verifiedFamilyMemberships = ConcurrentHashMap.newKeySet<String>()

    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException(
                txt(
                    "L'utilisateur doit être connecté avec Google pour accéder au cloud.",
                    "You must sign in with Google to access cloud sync.",
                    "Debes iniciar sesión con Google para acceder a la nube."
                )
            )
    }

    fun observeUserProfile(uid: String): Flow<UserProfileDoc?> {
        val docRef = db.collection("users").document(uid)
        return docRef.snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(
                        UserProfileDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else {
                    null
                }
            }
            .catch { error ->
                unwrapAndLog(error, OperationType.GET, docRef.path, uid)
                throw error
            }
    }

    fun observeFamilyHousehold(familyId: String, uid: String): Flow<FamilyHouseholdDoc?> {
        val docRef = db.collection("families").document(familyId)
        return docRef.snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(
                        FamilyHouseholdDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else {
                    null
                }
            }
            .catch { error ->
                unwrapAndLog(error, OperationType.GET, docRef.path, uid)
                throw error
            }
    }

    suspend fun saveOnboardingAndFamily(
        displayName: String,
        email: String,
        familyType: String,
        childrenAges: List<Int>,
        serviceProfile: String,
        joinFamilyCode: String?,
        familyName: String
    ): Result<UserProfileDoc> {
        val uid = requireUserId()
        return try {
            val cleanCode = joinFamilyCode?.trim()?.uppercase()?.replace(Regex("[^A-Z0-9_\\-]"), "") ?: ""
            val resolvedFamilyId: String
            val resolvedFamilyRole: String

            if (cleanCode.isNotBlank()) {
                // Rejoindre un foyer existant
                val famRef = db.collection("families").document(cleanCode)
                famRef.update(
                    mapOf(
                        "members" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                resolvedFamilyId = cleanCode
                resolvedFamilyRole = "member"
            } else {
                // Créer un nouveau foyer
                val generatedCode = "FAM_${uid.take(6).uppercase()}_${UUID.randomUUID().toString().take(4).uppercase()}"
                val famRef = db.collection("families").document(generatedCode)
                val famPayload = mapOf(
                    "ownerId" to uid,
                    "familyName" to familyName.ifBlank {
                        txt(
                            "Foyer de ${displayName.take(30)}",
                            "${displayName.take(30)}'s Household",
                            "Hogar de ${displayName.take(30)}"
                        )
                    },
                    "familyType" to familyType,
                    "childrenCount" to childrenAges.size,
                    "childrenAges" to childrenAges,
                    "members" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                famRef.set(famPayload).await()
                resolvedFamilyId = generatedCode
                resolvedFamilyRole = "owner"
            }

            val existingDoc = db.collection("users").document(uid).get().await()
            val userRef = db.collection("users").document(uid)
            val safeName = displayName.ifBlank {
                txt("Frère / Sœur", "Brother / Sister", "Hermano / Hermana")
            }.take(80)

            if (!existingDoc.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email.take(160),
                    "familyType" to familyType,
                    "childrenCount" to childrenAges.size,
                    "childrenAges" to childrenAges,
                    "familyId" to resolvedFamilyId,
                    "familyRole" to resolvedFamilyRole,
                    "serviceProfile" to serviceProfile,
                    "onboardingCompleted" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(payload).await()
            } else {
                userRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "email" to email.take(160),
                        "familyType" to familyType,
                        "childrenCount" to childrenAges.size,
                        "childrenAges" to childrenAges,
                        "familyId" to resolvedFamilyId,
                        "familyRole" to resolvedFamilyRole,
                        "serviceProfile" to serviceProfile,
                        "onboardingCompleted" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val saved = userRef.get().await().toObject(
                UserProfileDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: UserProfileDoc(
                id = uid,
                userId = uid,
                displayName = safeName,
                email = email,
                familyType = familyType,
                childrenCount = childrenAges.size,
                childrenAges = childrenAges,
                familyId = resolvedFamilyId,
                familyRole = resolvedFamilyRole,
                serviceProfile = serviceProfile,
                onboardingCompleted = true
            )
            Result.success(saved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateFamilyComposition(
        familyId: String,
        isOwner: Boolean,
        familyName: String,
        familyType: String,
        childrenAges: List<Int>
    ): Result<Unit> {
        val uid = requireUserId()
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "familyType" to familyType,
                    "childrenCount" to childrenAges.size,
                    "childrenAges" to childrenAges,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (isOwner && familyId.isNotBlank()) {
                db.collection("families").document(familyId).update(
                    mapOf(
                        "familyName" to familyName.ifBlank { txt("Mon Foyer", "My Household", "Mi Hogar") }.take(80),
                        "familyType" to familyType,
                        "childrenCount" to childrenAges.size,
                        "childrenAges" to childrenAges,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateServiceProfile(serviceProfileCode: String): Result<Unit> {
        val uid = requireUserId()
        val path = "users/$uid"
        return try {
            db.document(path).update(
                mapOf(
                    "serviceProfile" to serviceProfileCode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- PARTAGE CULTE FAMILIAL UNIQUEMENT (VISIBLE AUX MEMBRES DE LA FAMILLE) ---

    fun observeFamilySessions(familyId: String, uid: String): Flow<List<FamilySessionDoc>> {
        val path = "families/$familyId/family_sessions"
        return db.collection("families").document(familyId).collection("family_sessions")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    FamilySessionDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                unwrapAndLog(error, OperationType.LIST, path, uid)
                throw error
            }
    }

    private data class SanitizedSessionFields(
        val monthIndex: Int,
        val week: Int,
        val monthName: String,
        val mondayDateIso: String,
        val mondayDateShortFr: String,
        val objective: String,
        val theme: String,
        val references: String,
        val chosenArticle: String,
        val notes: String
    )

    private fun sanitizeForFirestore(session: StudySessionEntity): SanitizedSessionFields {
        val rawIso = session.mondayDateIso.trim()
        val safeIso = when {
            rawIso.length in 8..20 -> rawIso
            rawIso.length > 20 -> rawIso.take(20)
            else -> "2026-01-01"
        }
        val fallbackObjective = if (session.profileType == StudyProgramSeedData.PROFILE_PERSONAL) {
            "Étude individuelle"
        } else {
            "Culte familial"
        }
        return SanitizedSessionFields(
            monthIndex = session.monthIndex.coerceIn(0, 600),
            week = session.week.coerceIn(1, 5),
            monthName = session.monthName.trim().ifBlank { "Programme" }.take(60),
            mondayDateIso = safeIso,
            mondayDateShortFr = session.mondayDateShortFr.trim().ifBlank { "Date" }.take(30),
            objective = session.objective.trim().ifBlank { fallbackObjective }.take(80),
            theme = session.theme.trim().ifBlank { "Thème d'étude" }.take(200),
            references = session.references.trim().take(300),
            chosenArticle = session.chosenArticle.trim().take(400),
            notes = session.notes.trim().take(4000)
        )
    }

    private fun sanitizeFirestoreDocId(rawId: String, fallback: String): String {
        val cleaned = rawId.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        return cleaned.ifBlank { fallback }
    }

    private suspend fun ensureFamilyHouseholdReady(
        familyId: String,
        uid: String,
        userProfile: UserProfileDoc? = null
    ) {
        if (familyId.isBlank()) return
        val cacheKey = "$familyId:$uid"
        if (verifiedFamilyMemberships.contains(cacheKey)) return

        val famRef = db.collection("families").document(familyId)
        try {
            val snap = famRef.get(Source.SERVER).await()
            if (snap.exists()) {
                val members = (snap.get("members") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
                if (uid in members) {
                    verifiedFamilyMemberships.add(cacheKey)
                    return
                }
                famRef.update(
                    mapOf(
                        "members" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                verifiedFamilyMemberships.add(cacheKey)
                return
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                try {
                    famRef.update(
                        mapOf(
                            "members" to FieldValue.arrayUnion(uid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    verifiedFamilyMemberships.add(cacheKey)
                    return
                } catch (joinErr: CancellationException) {
                    throw joinErr
                } catch (joinErr: FirebaseFirestoreException) {
                    if (joinErr.code != FirebaseFirestoreException.Code.NOT_FOUND) {
                        throw joinErr
                    }
                    // Document families/{familyId} absent sur le serveur : recréation si propriétaire légitime
                }
            } else if (e.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
                return
            }
        }

        val canProvisionMissingFamily = userProfile == null ||
            userProfile.familyRole == "owner" ||
            familyId.startsWith("FAM_${uid.take(6).uppercase()}")
        if (canProvisionMissingFamily) {
            val displayName = userProfile?.displayName?.ifBlank {
                txt("Foyer", "Household", "Hogar")
            } ?: txt("Foyer", "Household", "Hogar")
            val safeFamilyType = userProfile?.familyType?.takeIf {
                it in setOf("single", "couple", "couple_with_children", "single_parent")
            } ?: "couple"
            val safeAges = if (safeFamilyType == "couple_with_children" || safeFamilyType == "single_parent") {
                (userProfile?.childrenAges ?: emptyList()).take(20)
            } else {
                emptyList()
            }
            val famPayload = mapOf(
                "ownerId" to uid,
                "familyName" to txt(
                    "Foyer de ${displayName.take(30)}",
                    "${displayName.take(30)}'s Household",
                    "Hogar de ${displayName.take(30)}"
                ).take(80),
                "familyType" to safeFamilyType,
                "childrenCount" to safeAges.size,
                "childrenAges" to safeAges,
                "members" to listOf(uid),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            famRef.set(famPayload).await()
            verifiedFamilyMemberships.add(cacheKey)
        }
    }

    suspend fun syncFamilySession(
        familyId: String,
        memberUids: List<String>,
        session: StudySessionEntity,
        userProfile: UserProfileDoc? = null
    ): Result<Unit> {
        val uid = requireUserId()
        if (familyId.isBlank()) return Result.success(Unit)
        val safeDocId = sanitizeFirestoreDocId(session.id, "family_${session.monthIndex}_${session.week}")
        val docRef = db.collection("families").document(familyId)
            .collection("family_sessions").document(safeDocId)
        val safeMembers = (memberUids + uid).distinct().take(12)
        val safe = sanitizeForFirestore(session)

        val updatePayload = mapOf(
            "memberUids" to safeMembers,
            "monthIndex" to safe.monthIndex,
            "week" to safe.week,
            "monthName" to safe.monthName,
            "mondayDateIso" to safe.mondayDateIso,
            "mondayDateShortFr" to safe.mondayDateShortFr,
            "objective" to safe.objective,
            "theme" to safe.theme,
            "references" to safe.references,
            "chosenArticle" to safe.chosenArticle,
            "notes" to safe.notes,
            "isCompleted" to session.isCompleted,
            "isCustomTheme" to session.isCustomTheme,
            "updatedBy" to uid,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val createPayload = updatePayload + mapOf(
            "familyId" to familyId,
            "createdAt" to FieldValue.serverTimestamp()
        )

        return try {
            ensureFamilyHouseholdReady(familyId, uid, userProfile)

            val serverExists: Boolean? = try {
                docRef.get(Source.SERVER).await().exists()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }

            when (serverExists) {
                true -> docRef.update(updatePayload).await()
                false -> {
                    try {
                        docRef.set(createPayload).await()
                    } catch (setErr: FirebaseFirestoreException) {
                        if (setErr.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                            setErr.code == FirebaseFirestoreException.Code.ALREADY_EXISTS
                        ) {
                            docRef.update(updatePayload).await()
                        } else {
                            throw setErr
                        }
                    }
                }
                null -> {
                    val cachedExists = runCatching { docRef.get(Source.CACHE).await().exists() }.getOrDefault(false)
                    if (cachedExists) {
                        try {
                            docRef.update(updatePayload).await()
                        } catch (updErr: FirebaseFirestoreException) {
                            if (updErr.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                                docRef.set(createPayload).await()
                            } else {
                                throw updErr
                            }
                        }
                    } else {
                        try {
                            docRef.set(createPayload).await()
                        } catch (setErr: FirebaseFirestoreException) {
                            if (setErr.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                                setErr.code == FirebaseFirestoreException.Code.ALREADY_EXISTS
                            ) {
                                docRef.update(updatePayload).await()
                            } else {
                                throw setErr
                            }
                        }
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun reconcileFamilySessionMembers(familyId: String, memberUids: List<String>) {
        val uid = auth.currentUser?.uid ?: return
        if (familyId.isBlank() || memberUids.size <= 1) return
        val safeMembers = (memberUids + uid).distinct().take(12)
        try {
            val existingDocs = db.collection("families").document(familyId)
                .collection("family_sessions")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
            existingDocs.documents.forEach { doc ->
                val docMembers = (doc.get("memberUids") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                if (!docMembers.containsAll(safeMembers)) {
                    doc.reference.update(
                        mapOf(
                            "memberUids" to safeMembers,
                            "updatedBy" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("FamilyRepo", "Non-fatal memberUids reconciliation notice", e)
        }
    }

    // --- ÉTUDE INDIVIDUELLE STRICTEMENT PRIVÉE (JAMAIS PARTAGÉE AVEC LA FAMILLE) ---

    fun observePersonalSessions(uid: String): Flow<List<PersonalSessionDoc>> {
        val path = "users/$uid/personal_sessions"
        return db.collection("users").document(uid).collection("personal_sessions")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    PersonalSessionDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                unwrapAndLog(error, OperationType.LIST, path, uid)
                throw error
            }
    }

    suspend fun syncPersonalSession(session: StudySessionEntity): Result<Unit> {
        val uid = requireUserId()
        val safeDocId = sanitizeFirestoreDocId(session.id, "personal_${session.monthIndex}_${session.week}")
        val docRef = db.collection("users").document(uid)
            .collection("personal_sessions").document(safeDocId)
        val safe = sanitizeForFirestore(session)
        val updatePayload = mapOf(
            "monthIndex" to safe.monthIndex,
            "week" to safe.week,
            "monthName" to safe.monthName,
            "mondayDateIso" to safe.mondayDateIso,
            "mondayDateShortFr" to safe.mondayDateShortFr,
            "objective" to safe.objective,
            "theme" to safe.theme,
            "references" to safe.references,
            "chosenArticle" to safe.chosenArticle,
            "notes" to safe.notes,
            "isCompleted" to session.isCompleted,
            "isCustomTheme" to session.isCustomTheme,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val createPayload = updatePayload + mapOf(
            "userId" to uid,
            "createdAt" to FieldValue.serverTimestamp()
        )
        return try {
            val serverExists: Boolean? = try {
                docRef.get(Source.SERVER).await().exists()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            when (serverExists) {
                true -> docRef.update(updatePayload).await()
                false -> {
                    try {
                        docRef.set(createPayload).await()
                    } catch (setErr: FirebaseFirestoreException) {
                        if (setErr.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                            setErr.code == FirebaseFirestoreException.Code.ALREADY_EXISTS
                        ) {
                            docRef.update(updatePayload).await()
                        } else {
                            throw setErr
                        }
                    }
                }
                null -> {
                    val cachedExists = runCatching { docRef.get(Source.CACHE).await().exists() }.getOrDefault(false)
                    if (cachedExists) {
                        try {
                            docRef.update(updatePayload).await()
                        } catch (updErr: FirebaseFirestoreException) {
                            if (updErr.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                                docRef.set(createPayload).await()
                            } else {
                                throw updErr
                            }
                        }
                    } else {
                        try {
                            docRef.set(createPayload).await()
                        } catch (setErr: FirebaseFirestoreException) {
                            if (setErr.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                                setErr.code == FirebaseFirestoreException.Code.ALREADY_EXISTS
                            ) {
                                docRef.update(updatePayload).await()
                            } else {
                                throw setErr
                            }
                        }
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    // --- PARTAGE COMMUNAUTAIRE DE THÈMES & VALIDATION ADMIN UNIQUEMENT ---

    suspend fun checkIsAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        if (user.email.equals(AuthManager.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified) {
            return true
        }
        return try {
            val snap = db.collection("admins").document(user.uid).get().await()
            snap.exists()
        } catch (_: Exception) {
            false
        }
    }

    fun observeApprovedCommunityThemes(uid: String): Flow<List<CommunityThemeDoc>> {
        val path = "community_themes"
        return db.collection(path)
            .whereEqualTo("status", "approved")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CommunityThemeDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                unwrapAndLog(error, OperationType.LIST, path, uid)
                throw error
            }
    }

    fun observeMySubmittedThemes(uid: String): Flow<List<CommunityThemeDoc>> {
        val path = "community_themes"
        return db.collection(path)
            .whereEqualTo("authorId", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CommunityThemeDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                unwrapAndLog(error, OperationType.LIST, path, uid)
                throw error
            }
    }

    fun observePendingCommunityThemesForAdmin(uid: String): Flow<List<CommunityThemeDoc>> {
        val path = "community_themes"
        return db.collection(path)
            .whereEqualTo("status", "pending")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CommunityThemeDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                unwrapAndLog(error, OperationType.LIST, path, uid)
                throw error
            }
    }

    suspend fun proposeCommunityTheme(
        authorName: String,
        title: String,
        references: String,
        material: String,
        category: String,
        targetAudience: String = "all"
    ): Result<String> {
        val uid = requireUserId()
        val docRef = db.collection("community_themes").document()
        val payload = mapOf(
            "authorId" to uid,
            "authorName" to authorName.ifBlank { txt("Membre", "Member", "Miembro") }.take(80),
            "title" to title.trim().take(160),
            "references" to references.trim().take(240),
            "material" to material.trim().ifBlank { references.trim() }.take(2000),
            "category" to category.ifBlank { txt("Thème personnalisé", "Custom Topic", "Tema personalizado") }.take(60),
            "targetAudience" to targetAudience,
            "status" to "pending",
            "reviewedBy" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun moderateCommunityTheme(themeId: String, approve: Boolean): Result<Unit> {
        val adminUid = requireUserId()
        val docRef = db.collection("community_themes").document(themeId)
        val newStatus = if (approve) "approved" else "rejected"
        return try {
            docRef.update(
                mapOf(
                    "status" to newStatus,
                    "reviewedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    private fun unwrapAndLog(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
            Log.w("FamilyRepo", "Firestore flow error on $path", exceptionToLog)
        }
    }
}
