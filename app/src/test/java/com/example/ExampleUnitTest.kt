package com.example

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialCustomException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.data.firebase.AppUserRole
import com.example.data.firebase.BOOTSTRAP_OWNER_EMAIL
import com.example.data.firebase.SigningFingerprints
import com.example.data.firebase.classifyAuthError
import com.example.data.firebase.isBootstrapOwnerEmail
import com.example.data.firebase.isDeviceAccountMissingError
import com.example.data.firebase.resolveUserRole
import com.example.data.model.AdminPermission
import com.example.data.repository.calculateMatchScore
import com.example.ui.screens.OwnerTab
import com.example.ui.screens.authorizedOwnerTabs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun bootstrap_owner_verification_requires_verified_exact_email() {
        assertTrue(isBootstrapOwnerEmail(BOOTSTRAP_OWNER_EMAIL, emailVerified = true))
        assertTrue(isBootstrapOwnerEmail("ABHIGYANKUMAR899@GMAIL.COM", emailVerified = true))
        assertFalse(isBootstrapOwnerEmail("santosh74644uty@gmail.com", emailVerified = true))
        assertFalse(isBootstrapOwnerEmail(BOOTSTRAP_OWNER_EMAIL, emailVerified = false))
        assertFalse(isBootstrapOwnerEmail("random.player@gmail.com", emailVerified = true))
        assertFalse(isBootstrapOwnerEmail(null, emailVerified = true))
    }

    @Test
    fun resolve_user_role_follows_zero_trust_hierarchy() {
        val perm = AdminPermission(uid = "staff1", manageTournaments = true)
        assertEquals(AppUserRole.OWNER, resolveUserRole(isOwner = true, adminPerm = null))
        assertEquals(AppUserRole.OWNER, resolveUserRole(isOwner = true, adminPerm = perm))
        assertEquals(AppUserRole.ADMIN, resolveUserRole(isOwner = false, adminPerm = perm))
        assertEquals(AppUserRole.PLAYER, resolveUserRole(isOwner = false, adminPerm = null))
    }

    @Test
    fun authorized_owner_tabs_restricts_admin_to_granted_permissions() {
        assertEquals(OwnerTab.entries.toList(), authorizedOwnerTabs(isOwner = true, myPerm = null))

        val partialStaff = AdminPermission(
            uid = "staff_matches",
            manageTournaments = false,
            managePlayers = false,
            manageMatches = true,
            manageResults = true,
            manageContent = false,
            managePayments = false,
            manageSupport = false
        )
        assertEquals(
            listOf(OwnerTab.OVERVIEW, OwnerTab.MATCHES, OwnerTab.RESULTS),
            authorizedOwnerTabs(isOwner = false, myPerm = partialStaff)
        )

        val tournamentStaff = AdminPermission(
            uid = "staff_tour",
            manageTournaments = true,
            managePlayers = false,
            manageMatches = false,
            manageResults = false,
            manageContent = false,
            managePayments = false,
            manageSupport = false
        )
        assertEquals(
            listOf(OwnerTab.OVERVIEW, OwnerTab.TOURNAMENTS, OwnerTab.MATCHES),
            authorizedOwnerTabs(isOwner = false, myPerm = tournamentStaff)
        )

        assertEquals(
            listOf(OwnerTab.OVERVIEW),
            authorizedOwnerTabs(isOwner = false, myPerm = null)
        )
    }

    @Test
    fun calculate_match_score_computes_placement_and_kill_points() {
        val (p1, k1, t1) = calculateMatchScore(
            placement = 1L, kills = 7L, killPointsPerKill = 2L, booyahBonus = 12L, topThreeBonus = 6L
        )
        assertEquals(12L, p1)
        assertEquals(14L, k1)
        assertEquals(26L, t1)

        val (p2, k2, t2) = calculateMatchScore(
            placement = 3L, kills = 4L, killPointsPerKill = 2L, booyahBonus = 12L, topThreeBonus = 6L
        )
        assertEquals(6L, p2)
        assertEquals(8L, k2)
        assertEquals(14L, t2)

        val (p5, k5, t5) = calculateMatchScore(
            placement = 5L, kills = 2L, killPointsPerKill = 2L, booyahBonus = 12L, topThreeBonus = 6L
        )
        assertEquals(3L, p5)
        assertEquals(4L, k5)
        assertEquals(7L, t5)

        val (p15, k15, t15) = calculateMatchScore(
            placement = 15L, kills = 1L, killPointsPerKill = 3L, booyahBonus = 12L, topThreeBonus = 6L
        )
        assertEquals(0L, p15)
        assertEquals(3L, k15)
        assertEquals(3L, t15)
    }

    @Test
    fun classify_auth_error_produces_meaningful_messages() {
        assertTrue(classifyAuthError(GetCredentialCancellationException("dismissed")).contains("cancelled"))
        assertTrue(classifyAuthError(NoCredentialException("none")).contains("No Google account"))
        assertTrue(classifyAuthError(GetCredentialInterruptedException("interrupted")).contains("interrupted"))
        assertEquals("Custom backend failure", classifyAuthError(IllegalStateException("Custom backend failure")))
        assertTrue(isDeviceAccountMissingError(NoCredentialException("none")))
        assertTrue(isDeviceAccountMissingError(GetCredentialCancellationException("cancelled")))
        assertFalse(isDeviceAccountMissingError(GetCredentialInterruptedException("interrupted")))

        val devErr = GetCredentialCustomException(
            type = "android.credentials.GetCredentialException.TYPE_UNKNOWN",
            errorMessage = "[28444] Developer console is not set up correctly."
        )
        val fp = SigningFingerprints(sha1 = "6B:79:AA", sha256 = "71:34:BB")
        val msg = classifyAuthError(devErr, fp)
        assertTrue(msg.contains("DEVELOPER_ERROR"))
        assertTrue(msg.contains("6B:79:AA"))
        assertFalse(isDeviceAccountMissingError(GetCredentialCancellationException("[28444] Developer console is not set up correctly")))

        val noCredMsg = classifyAuthError(NoCredentialException("none"), fp)
        assertTrue(noCredMsg.contains("No Google account"))
        assertTrue(noCredMsg.contains("Signing in with Google prompts"))
        assertTrue(noCredMsg.contains("APK SHA-1: 6B:79:AA"))
        assertTrue(noCredMsg.contains("APK SHA-256: 71:34:BB"))
        assertFalse(isDeviceAccountMissingError(NoCredentialException("[28444] Developer console is not set up correctly")))
    }
}
