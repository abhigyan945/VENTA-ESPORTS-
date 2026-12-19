package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.Announcement
import com.example.data.model.AppNotification
import com.example.data.model.MatchResult
import com.example.data.model.MatchSchedule
import com.example.data.model.Registration
import com.example.data.model.SupportTicket
import com.example.data.model.Tournament
import com.example.data.model.TournamentMode
import com.example.data.model.UserProfile
import com.example.ui.VentaApp
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DemoArenaScreen
import com.example.ui.screens.HelpSupportScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.MyTournamentsScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PlayerProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TournamentListingScreen
import com.example.ui.screens.TournamentRegistrationScreen
import com.example.ui.theme.VentaEsportsTheme
import com.example.ui.viewmodel.UiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val samplePlayer = UserProfile(
        userId = "player_1",
        displayName = "ApexRider",
        email = "player@gmail.com",
        freeFireName = "FF_APEX",
        freeFireUid = "123456789",
        role = "PLAYER",
        matchesPlayed = 4L,
        totalKills = 18L,
        wins = 1L,
        totalPoints = 64L
    )

    private val sampleTournament = Tournament(
        id = "tour_bermuda_1",
        title = "Bermuda Clash Cup",
        mode = TournamentMode.SOLO.name,
        mapName = "Bermuda",
        prizePoolText = "5,000 INR",
        maxSlots = 48L,
        filledSlots = 12L,
        status = "OPEN",
        published = true,
        startTimeMillis = System.currentTimeMillis() + 3600_000L,
        registrationDeadlineMillis = System.currentTimeMillis() + 1800_000L
    )

    @Test
    fun firebase_and_app_resources_are_configured() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        val dbId = context.getString(R.string.firestore_database_id)
        // google-services.json is optional in CI, so this generated resource may not exist.
        val webClientResourceId = context.resources.getIdentifier(
            "default_web_client_id", "string", context.packageName
        )
        val webClientId = if (webClientResourceId == 0) {
            null
        } else {
            context.getString(webClientResourceId)
        }

        assertEquals("VENTA ESPORTS", appName)
        assertEquals("com.aistudio.ventaesports.kxmzpq", BuildConfig.APPLICATION_ID)
        assertTrue("Expected firestore_database_id", dbId.isNotBlank())
        if (webClientId != null) {
            assertTrue(
                "If configured, default_web_client_id must be a Google OAuth web client ID",
                webClientId.endsWith(".apps.googleusercontent.com")
            )
        }
    }

    @Test
    fun auth_screen_has_separate_player_and_owner_login_paths() {
        composeRule.setContent {
            VentaEsportsTheme {
                AuthScreen(
                    onAuthSuccess = {},
                    enableAutoSignIn = false,
                    initialErrorMessage = "Authentication test message"
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("auth_error_banner").assertExists()
        composeRule.onNodeWithText("Authentication test message").assertExists()
        composeRule.onNodeWithText("Player Login").assertExists()
        composeRule.onNodeWithText("Login").assertExists()

        composeRule.onNodeWithText("Create ID").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Create your Player Account").assertExists()
        composeRule.onNodeWithText("Nickname").assertExists()
        composeRule.onNodeWithText("Player ID").assertExists()
        composeRule.onNodeWithText("Create Player Account").assertExists()

        composeRule.onNodeWithText("Owner").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Owner / Admin Access").assertExists()
        composeRule.onNodeWithTag("google_sign_in_button").assertIsEnabled()
    }

    @Test
    fun home_dashboard_respects_staff_access_and_navigation() {
        var openedTournamentId: String? = null
        var openedNotifications = false
        var openedOwnerConsole = false

        composeRule.setContent {
            VentaEsportsTheme {
                HomeDashboardScreen(
                    profileState = UiState.Success(samplePlayer),
                    tournamentsState = UiState.Success(listOf(sampleTournament)),
                    registrationsState = UiState.Success(emptyList<Registration>()),
                    announcementsState = UiState.Success(
                        listOf(Announcement(id = "ann1", title = "Season 1 Open", body = "Free entry cups live now", pinned = true))
                    ),
                    matchesState = UiState.Success(emptyList<MatchSchedule>()),
                    notificationsState = UiState.Success(
                        listOf(AppNotification(id = "n1", title = "Welcome", body = "Ready to drop"))
                    ),
                    readIds = emptySet(),
                    hasStaffAccess = true,
                    onOpenTournament = { openedTournamentId = it.id },
                    onOpenAllTournaments = {},
                    onOpenMyTournaments = {},
                    onOpenMatch = {},
                    onOpenNotifications = { openedNotifications = true },
                    onOpenProfileEdit = {},
                    onOpenOwnerDashboard = { openedOwnerConsole = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_owner_console_btn").performClick()
        composeRule.onNodeWithTag("home_notifications_btn").performClick()
        composeRule.onNodeWithTag("featured_tournament_hero").performClick()

        assertTrue(openedOwnerConsole)
        assertTrue(openedNotifications)
        assertEquals("tour_bermuda_1", openedTournamentId)
    }

    @Test
    fun tournament_listing_filters_by_search_query() {
        val tour2 = sampleTournament.copy(id = "tour_purgatory_2", title = "Purgatory Duo Bash", mapName = "Purgatory", mode = TournamentMode.DUO.name)
        composeRule.setContent {
            VentaEsportsTheme {
                TournamentListingScreen(
                    tournamentsState = UiState.Success(listOf(sampleTournament, tour2)),
                    registrationsState = UiState.Success(emptyList()),
                    onOpenTournament = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tournament_search_input").performTextInput("Purgatory")
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Purgatory Duo Bash").assertExists()
        assertTrue(composeRule.onAllNodesWithText("Bermuda Clash Cup").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun tournament_registration_requires_uid_when_missing() {
        var redirectedToProfile = false
        composeRule.setContent {
            VentaEsportsTheme {
                TournamentRegistrationScreen(
                    tournament = sampleTournament,
                    profile = samplePlayer.copy(freeFireUid = "", freeFireName = ""),
                    teams = emptyList(),
                    isSubmitting = false,
                    onBack = {},
                    onCreateTeam = { _, _, _ -> },
                    onJoinTeam = {},
                    onConfirmRegister = {},
                    onGoProfile = { redirectedToProfile = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Free Fire Profile Required").assertExists()
        composeRule.onNodeWithText("SET FREE FIRE UID").performClick()
        assertTrue(redirectedToProfile)
    }

    @Test
    fun tournament_registration_allows_solo_confirm_when_verified() {
        var confirmed = false
        composeRule.setContent {
            VentaEsportsTheme {
                TournamentRegistrationScreen(
                    tournament = sampleTournament,
                    profile = samplePlayer,
                    teams = emptyList(),
                    isSubmitting = false,
                    onBack = {},
                    onCreateTeam = { _, _, _ -> },
                    onJoinTeam = {},
                    onConfirmRegister = { confirmed = true },
                    onGoProfile = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("confirm_registration_btn")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()
        assertTrue(confirmed)
    }

    @Test
    fun player_profile_renders_owner_console_notifications_and_logout() {
        var ownerConsoleClicked = false
        composeRule.setContent {
            VentaEsportsTheme {
                PlayerProfileScreen(
                    profileState = UiState.Success(samplePlayer.copy(role = "OWNER")),
                    hasStaffAccess = true,
                    isOwner = true,
                    isSubmitting = false,
                    onSaveProfile = { _, _, _, _ -> },
                    onOpenOwnerDashboard = { ownerConsoleClicked = true },
                    onOpenMatchHistory = {},
                    onOpenNotifications = {},
                    onOpenSettings = {},
                    onOpenSupport = {},
                    onOpenPaymentsInfo = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("OWNER SUPER ADMIN CONSOLE").performScrollTo().performClick()
        assertTrue(ownerConsoleClicked)
        composeRule.onNodeWithTag("menu_notifications").performScrollTo().assertExists()
        composeRule.onNodeWithTag("menu_match_history").performScrollTo().assertExists()
        composeRule.onNodeWithTag("menu_support").performScrollTo().assertExists()
        composeRule.onNodeWithTag("menu_settings").performScrollTo().assertExists()
        composeRule.onNodeWithTag("profile_logout_btn").performScrollTo().assertIsEnabled()
    }

    @Test
    fun settings_screen_renders_logout_button() {
        composeRule.setContent {
            VentaEsportsTheme {
                SettingsScreen(profile = samplePlayer, onBack = {}, onUpdatePrefs = { _, _, _ -> })
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("logout_button").assertIsEnabled()
    }

    @Test
    fun leaderboard_screen_displays_published_booyah_result() {
        composeRule.setContent {
            VentaEsportsTheme {
                LeaderboardScreen(
                    resultsState = UiState.Success(
                        listOf(
                            MatchResult(
                                id = "r1",
                                tournamentId = "t1",
                                tournamentTitle = "Bermuda Clash Cup",
                                matchId = "m1",
                                mode = TournamentMode.SOLO.name,
                                participantId = "p1",
                                participantName = "FF_APEX",
                                kills = 6L,
                                placement = 1L,
                                placementPoints = 12L,
                                killPoints = 12L,
                                totalPoints = 24L,
                                booyah = true,
                                published = true
                            )
                        )
                    )
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("FF_APEX").assertExists()
        composeRule.onNodeWithText("BOOYAH").assertExists()
    }

    @Test
    fun notifications_screen_displays_room_notification() {
        composeRule.setContent {
            VentaEsportsTheme {
                NotificationsScreen(
                    notificationsState = UiState.Success(listOf(AppNotification(id = "n1", title = "Room Unlocked", body = "Room ID live"))),
                    readIds = emptySet(),
                    onBack = {},
                    onMarkRead = {},
                    onMarkAllRead = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Room Unlocked").assertExists()
    }

    @Test
    fun my_tournaments_screen_displays_confirmed_slot() {
        composeRule.setContent {
            VentaEsportsTheme {
                MyTournamentsScreen(
                    registrationsState = UiState.Success(
                        listOf(Registration(id = "reg1", tournamentId = "tour_bermuda_1", tournamentTitle = "Bermuda Clash Cup", slotNumber = 7L, status = "CONFIRMED"))
                    ),
                    tournamentsState = UiState.Success(listOf(sampleTournament)),
                    matchesState = UiState.Success(emptyList()),
                    onOpenTournament = {},
                    onOpenMatch = {},
                    onCancelRegistration = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("SLOT #7").assertExists()
    }

    @Test
    fun help_support_screen_disables_empty_ticket_submit() {
        composeRule.setContent {
            VentaEsportsTheme {
                HelpSupportScreen(
                    profile = samplePlayer,
                    ticketsState = UiState.Success(emptyList<SupportTicket>()),
                    isSubmitting = false,
                    onBack = {},
                    onSubmitTicket = { _, _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("submit_ticket_btn").assertIsNotEnabled()
    }

    @Test
    fun demo_arena_screen_renders_tournaments_rankings_and_retry() {
        var retried = false
        composeRule.setContent {
            VentaEsportsTheme {
                DemoArenaScreen(onRetryFirebase = { retried = true })
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("demo_mode_banner").assertExists()
        composeRule.onNodeWithText("Bermuda Clash Open (Demo)").assertExists()

        composeRule.onNodeWithTag("demo_tab_rankings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("FF_APEX_IND").assertExists()

        composeRule.onNodeWithTag("demo_tab_setup").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("demo_setup_retry_btn")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        assertTrue(retried)
    }

    @Test
    fun venta_app_opens_demo_screen_when_firebase_unavailable() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            VentaEsportsTheme {
                VentaApp(forceDemoMode = true)
            }
        }
        composeRule.mainClock.advanceTimeBy(1800L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("demo_mode_banner").assertExists()
    }
}
