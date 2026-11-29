package com.example.data.repository

import com.example.base.FirestoreEmulatorTestBase
import com.example.data.local.StudySessionEntity
import com.example.data.remote.FamilyType
import com.example.data.remote.ServiceActivityType
import com.example.data.remote.ServiceProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class FirestoreSyncRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun onboardingAndFamilySharing_isolatesPersonalStudyAndSharesFamilySessions() = runBlocking {
        val aliceUid = signInTestUser("alice_${UUID.randomUUID().toString().take(6)}@test.com")
        val aliceRepo = FamilyAndCommunityRepository(firestore, auth)

        val profileRes = withTimeout(5000) {
            aliceRepo.saveOnboardingAndFamily(
                displayName = "Alice",
                email = "alice@test.com",
                familyType = FamilyType.COUPLE_WITH_CHILDREN.code,
                childrenAges = listOf(5, 9),
                serviceProfile = ServiceProfile.REGULAR_50.code,
                joinFamilyCode = null,
                familyName = "Famille Test"
            )
        }
        assertTrue(profileRes.isSuccess)
        val familyId = profileRes.getOrThrow().familyId
        assertTrue(familyId.isNotBlank())

        // Alice syncs a shared Family session
        val famSession = StudySessionEntity(
            id = "family_0_1",
            profileType = "family",
            monthIndex = 0,
            year = 2026,
            month = 10,
            week = 1,
            monthName = "Novembre 2026",
            mondayDateIso = "2026-11-02",
            mondayDateShortFr = "2 nov.",
            objective = "Famille",
            theme = "Jéhovah, notre Père",
            references = "Ps 25:14",
            chosenArticle = "",
            notes = "Notes familiales partagées",
            isCompleted = true
        )
        assertTrue(withTimeout(5000) {
            aliceRepo.syncFamilySession(familyId, listOf(aliceUid), famSession).isSuccess
        })

        // Alice syncs a private Personal session
        val persSession = StudySessionEntity(
            id = "personal_0_1",
            profileType = "personal",
            monthIndex = 0,
            year = 2026,
            month = 10,
            week = 1,
            monthName = "Novembre 2026",
            mondayDateIso = "2026-11-02",
            mondayDateShortFr = "2 nov.",
            objective = "Pionnier",
            theme = "Méditation personnelle",
            references = "Ps 1:1",
            chosenArticle = "",
            notes = "Secret personnel",
            isCompleted = true
        )
        assertTrue(withTimeout(5000) {
            aliceRepo.syncPersonalSession(persSession).isSuccess
        })

        // Bob (spouse) joins the family
        val bobUid = signInTestUser("bob_${UUID.randomUUID().toString().take(6)}@test.com")
        val bobRepo = FamilyAndCommunityRepository(firestore, auth)
        val bobProfile = withTimeout(5000) {
            bobRepo.saveOnboardingAndFamily(
                displayName = "Bob",
                email = "bob@test.com",
                familyType = FamilyType.COUPLE_WITH_CHILDREN.code,
                childrenAges = listOf(5, 9),
                serviceProfile = ServiceProfile.PUBLISHER.code,
                joinFamilyCode = familyId,
                familyName = ""
            )
        }
        assertTrue(bobProfile.isSuccess)
        assertEquals(familyId, bobProfile.getOrThrow().familyId)

        // Bob CANNOT read Alice's private personal_sessions
        var denied = false
        try {
            withTimeout(4000) {
                bobRepo.observePersonalSessions(aliceUid).first()
            }
        } catch (e: Exception) {
            val fsErr = e.unwrapFirestoreException()
            if (fsErr?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                denied = true
            }
        }
        assertTrue("Bob must receive PERMISSION_DENIED on Alice's personal_sessions", denied)
    }

    @Test
    fun communityThemeProposal_nonAdminCannotApprove() = runBlocking {
        signInTestUser("member_${UUID.randomUUID().toString().take(6)}@test.com")
        val repo = FamilyAndCommunityRepository(firestore, auth)

        val propRes = withTimeout(5000) {
            repo.proposeCommunityTheme(
                authorName = "Jean",
                title = "Thème partagé pour couple",
                references = "Éph 5:22-33",
                material = "Discussion pratique sur le respect et l'amour.",
                category = "Vie de couple",
                targetAudience = "couple"
            )
        }
        assertTrue(propRes.isSuccess)
        val themeId = propRes.getOrThrow()

        // Non-admin attempt to approve MUST fail with PERMISSION_DENIED
        val approveAttempt = withTimeout(5000) {
            repo.moderateCommunityTheme(themeId, approve = true)
        }
        assertTrue(approveAttempt.isFailure)
        val fsErr = approveAttempt.exceptionOrNull()?.unwrapFirestoreException()
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, fsErr?.code)
    }

    @Test
    fun serviceLogs_authenticatedOwnerWritesAndUnauthenticatedFails() = runBlocking {
        val uid = signInTestUser("pioneer_${UUID.randomUUID().toString().take(6)}@test.com")
        val serviceRepo = ServiceReportRepository(firestore, auth)

        val addRes = withTimeout(5000) {
            serviceRepo.addServiceLog(
                dateIso = "2026-11-13",
                activityType = ServiceActivityType.LDC.labelFr,
                minutes = 180,
                note = "Chantier Salle du Royaume"
            )
        }
        assertTrue(addRes.isSuccess)

        val logs = withTimeout(4000) {
            serviceRepo.observeServiceLogs(uid).first { it.isNotEmpty() }
        }
        assertEquals("LDC", logs.first().activityType)
        assertEquals(180, logs.first().minutes)

        // Owner sets and updates monthly Bible studies count
        assertTrue(withTimeout(5000) {
            serviceRepo.setMonthlyBibleStudiesCount("2026-11", 3).isSuccess
        })
        assertTrue(withTimeout(5000) {
            serviceRepo.setMonthlyBibleStudiesCount("2026-11", 5).isSuccess
        })
        val reports = withTimeout(4000) {
            serviceRepo.observeMonthlyReports(uid).first { it.isNotEmpty() }
        }
        assertEquals(5, reports.first { it.monthKey == "2026-11" }.bibleStudiesCount)

        // Sign out and verify unauthenticated access is rejected
        auth.signOut()
        var denied = false
        try {
            withTimeout(4000) {
                serviceRepo.observeServiceLogs(uid).first()
            }
        } catch (e: Exception) {
            if (e.unwrapFirestoreException()?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                denied = true
            }
        }
        assertTrue("Unauthenticated caller must fail with PERMISSION_DENIED", denied)
    }
}
