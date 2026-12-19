package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.firebase.AppUserRole
import com.example.data.firebase.PreferencesManager
import com.example.data.firebase.resolveFirebaseAuthOrNull
import com.example.data.firebase.resolveUserRole
import com.example.data.model.RegistrationStatus
import com.example.data.repository.VentaAdminRepository
import com.example.data.repository.VentaPlayerRepository
import com.example.ui.components.EsportsLoadingState
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DemoArenaScreen
import com.example.ui.screens.HelpSupportScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.MatchDetailsScreen
import com.example.ui.screens.MatchHistoryScreen
import com.example.ui.screens.MyTournamentsScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OwnerDashboardScreen
import com.example.ui.screens.PlayerPaymentsInfoScreen
import com.example.ui.screens.PlayerProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TournamentDetailsScreen
import com.example.ui.screens.TournamentListingScreen
import com.example.ui.screens.TournamentRegistrationScreen
import com.example.ui.screens.VentaSplashScreen
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VentaOrange
import com.example.ui.viewmodel.RoomFetchState
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.VentaAdminViewModel
import com.example.ui.viewmodel.VentaPlayerViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    ARENA("Arena", Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports, "nav_arena"),
    MY_CUPS("My Cups", Icons.Filled.ConfirmationNumber, Icons.Outlined.ConfirmationNumber, "nav_my_cups"),
    RANKINGS("Rankings", Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents, "nav_rankings"),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
}

private sealed interface SubScreen {
    data object None : SubScreen
    data class TournamentDetails(val tournamentId: String) : SubScreen
    data class TournamentRegister(val tournamentId: String) : SubScreen
    data class MatchDetails(val matchId: String) : SubScreen
    data object Notifications : SubScreen
    data object MatchHistory : SubScreen
    data object Settings : SubScreen
    data object HelpSupport : SubScreen
    data object PaymentsInfo : SubScreen
    data object OwnerConsole : SubScreen
}

@Composable
fun VentaApp(
    auth: FirebaseAuth? = null,
    forceDemoMode: Boolean = false
) {
    val context = LocalContext.current
    var splashDone by rememberSaveable { mutableStateOf(false) }
    var firebaseRetryTick by remember { mutableIntStateOf(0) }
    val activeAuth = remember(auth, forceDemoMode, firebaseRetryTick) {
        if (forceDemoMode) null else auth ?: resolveFirebaseAuthOrNull(context)
    }
    var currentUser by remember(activeAuth) { mutableStateOf(activeAuth?.currentUser) }

    DisposableEffect(activeAuth) {
        if (activeAuth == null) {
            currentUser = null
            onDispose {}
        } else {
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                currentUser = firebaseAuth.currentUser
            }
            activeAuth.addAuthStateListener(listener)
            onDispose { activeAuth.removeAuthStateListener(listener) }
        }
    }

    if (!splashDone) {
        VentaSplashScreen(onSplashFinished = { splashDone = true })
        return
    }

    if (activeAuth == null) {
        DemoArenaScreen(onRetryFirebase = { firebaseRetryTick++ })
        return
    }

    val user = currentUser
    if (user != null &&
        !com.example.data.firebase.isBootstrapOwnerUser(user) &&
        !user.email.orEmpty().lowercase().endsWith("@players.ventaesports.app")
    ) {
        LaunchedEffect(user.uid) {
            activeAuth.signOut()
            currentUser = null
        }
        EsportsLoadingState("Switching to secure Player ID login...")
        return
    }
    if (user == null) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = activeAuth.currentUser
            }
        )
    } else {
        key(user.uid) {
            AuthenticatedVentaShell(
                currentUserId = user.uid,
                onSignOutComplete = {
                    currentUser = activeAuth.currentUser
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedVentaShell(
    currentUserId: String,
    onSignOutComplete: () -> Unit
) {
    val playerVm: VentaPlayerViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                VentaPlayerViewModel(
                    playerRepo = VentaPlayerRepository(db),
                    adminRepo = VentaAdminRepository(db),
                    prefsManager = PreferencesManager(app),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val profileState by playerVm.userProfile.collectAsStateWithLifecycle()
    val myAdminState by playerVm.myAdminPermission.collectAsStateWithLifecycle()
    val tournamentsState by playerVm.tournaments.collectAsStateWithLifecycle()
    val registrationsState by playerVm.myRegistrations.collectAsStateWithLifecycle()
    val teamsState by playerVm.myTeams.collectAsStateWithLifecycle()
    val matchesState by playerVm.matches.collectAsStateWithLifecycle()
    val resultsState by playerVm.results.collectAsStateWithLifecycle()
    val announcementsState by playerVm.announcements.collectAsStateWithLifecycle()
    val notificationsState by playerVm.notifications.collectAsStateWithLifecycle()
    val ticketsState by playerVm.mySupportTickets.collectAsStateWithLifecycle()
    val transactionsState by playerVm.myPaymentTransactions.collectAsStateWithLifecycle()
    val readIds by playerVm.readNotificationIds.collectAsStateWithLifecycle()
    val roomStateMap by playerVm.roomStateMap.collectAsStateWithLifecycle()
    val actionMessage by playerVm.actionMessage.collectAsStateWithLifecycle()
    val isSubmitting by playerVm.isSubmitting.collectAsStateWithLifecycle()

    val myPerm = (myAdminState as? UiState.Success)?.data
    val effectiveRole = resolveUserRole(playerVm.isOwner, myPerm)
    val hasStaffAccess = playerVm.isOwner

    val profile = (profileState as? UiState.Success)?.data
    val tournaments = (tournamentsState as? UiState.Success)?.data.orEmpty()
    val registrations = (registrationsState as? UiState.Success)?.data.orEmpty()
    val teams = (teamsState as? UiState.Success)?.data.orEmpty()
    val matches = (matchesState as? UiState.Success)?.data.orEmpty()

    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var subScreen by remember {
        mutableStateOf<SubScreen>(
            if (playerVm.isOwner) SubScreen.OwnerConsole else SubScreen.None
        )
    }
    var roleResolved by remember { mutableStateOf(playerVm.isOwner) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(playerVm.isOwner, myAdminState) {
        if (!roleResolved) {
            if (playerVm.isOwner) {
                subScreen = SubScreen.OwnerConsole
                roleResolved = true
            } else if (myAdminState !is UiState.Loading) {
                if ((myAdminState as? UiState.Success)?.data != null) {
                    subScreen = SubScreen.OwnerConsole
                }
                roleResolved = true
            }
        }
    }

    LaunchedEffect(currentUserId) {
        if (!roleResolved) {
            delay(2500L)
            roleResolved = true
        }
    }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            playerVm.clearMessage()
        }
    }

    if (!roleResolved) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg)
        ) {
            EsportsLoadingState("Verifying account role...")
        }
        return
    }

    if (subScreen != SubScreen.None) {
        BackHandler {
            subScreen = when (subScreen) {
                is SubScreen.TournamentRegister ->
                    SubScreen.TournamentDetails((subScreen as SubScreen.TournamentRegister).tournamentId)
                else -> SubScreen.None
            }
        }
    }

    if (subScreen == SubScreen.OwnerConsole && hasStaffAccess) {
        val adminVm: VentaAdminViewModel = viewModel(
            key = "admin_$currentUserId",
            factory = viewModelFactory {
                initializer {
                    val app = checkNotNull(this[APPLICATION_KEY])
                    val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                    VentaAdminViewModel(
                        adminRepo = VentaAdminRepository(db),
                        currentUserId = currentUserId,
                        isOwner = playerVm.isOwner
                    )
                }
            }
        )
        val adminMsg by adminVm.adminMessage.collectAsStateWithLifecycle()
        LaunchedEffect(adminMsg) {
            val m = adminMsg
            if (m != null) {
                snackbarHostState.showSnackbar(m)
                adminVm.clearMessage()
            }
        }

        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Box(Modifier.padding(innerPadding)) {
                OwnerDashboardScreen(
                    adminVm = adminVm,
                    myPerm = myPerm,
                    onBack = { subScreen = SubScreen.None },
                    onSignOutComplete = onSignOutComplete
                )
            }
        }
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val useRail = maxWidth >= 720.dp
        val showBottomNav = !useRail && subScreen == SubScreen.None

        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showBottomNav) {
                    NavigationBar(containerColor = SlateSurface) {
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab; subScreen = SubScreen.None },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.tag),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ObsidianBg,
                                    selectedTextColor = VentaOrange,
                                    indicatorColor = VentaOrange,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && subScreen == SubScreen.None) {
                    NavigationRail(containerColor = SlateSurface) {
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab; subScreen = SubScreen.None },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ObsidianBg,
                                    selectedTextColor = VentaOrange,
                                    indicatorColor = VentaOrange,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (val currentSub = subScreen) {
                        is SubScreen.TournamentDetails -> {
                            val tour = tournaments.firstOrNull { it.id == currentSub.tournamentId }
                            if (tour == null) {
                                subScreen = SubScreen.None
                            } else {
                                val reg = registrations.firstOrNull {
                                    it.tournamentId == tour.id && it.statusEnum != RegistrationStatus.CANCELLED
                                }
                                TournamentDetailsScreen(
                                    tournament = tour,
                                    myRegistration = reg,
                                    matches = matches,
                                    onBack = { subScreen = SubScreen.None },
                                    onRegisterClick = { subScreen = SubScreen.TournamentRegister(tour.id) },
                                    onOpenMatch = { m -> subScreen = SubScreen.MatchDetails(m.id) }
                                )
                            }
                        }

                        is SubScreen.TournamentRegister -> {
                            val tour = tournaments.firstOrNull { it.id == currentSub.tournamentId }
                            if (tour == null) {
                                subScreen = SubScreen.None
                            } else {
                                TournamentRegistrationScreen(
                                    tournament = tour,
                                    profile = profile,
                                    teams = teams,
                                    isSubmitting = isSubmitting,
                                    onBack = { subScreen = SubScreen.TournamentDetails(tour.id) },
                                    onCreateTeam = { name, tag, mode ->
                                        if (profile != null) playerVm.createTeam(name, tag, mode, profile)
                                    },
                                    onJoinTeam = { code ->
                                        if (profile != null) playerVm.joinTeam(code, profile)
                                    },
                                    onConfirmRegister = { selectedTeam ->
                                        if (profile != null) {
                                            playerVm.registerForTournament(tour, profile, selectedTeam) {
                                                subScreen = SubScreen.TournamentDetails(tour.id)
                                            }
                                        }
                                    },
                                    onGoProfile = {
                                        subScreen = SubScreen.None
                                        activeTab = MainTab.PROFILE
                                    }
                                )
                            }
                        }

                        is SubScreen.MatchDetails -> {
                            val match = matches.firstOrNull { it.id == currentSub.matchId }
                            if (match == null) {
                                subScreen = SubScreen.None
                            } else {
                                val reg = registrations.firstOrNull {
                                    it.tournamentId == match.tournamentId && it.statusEnum != RegistrationStatus.CANCELLED
                                }
                                MatchDetailsScreen(
                                    match = match,
                                    registration = reg,
                                    roomFetchState = roomStateMap[match.id] ?: RoomFetchState.Idle,
                                    onBack = { subScreen = SubScreen.None },
                                    onUnlockRoom = { playerVm.unlockRoomCredentials(match) }
                                )
                            }
                        }

                        SubScreen.Notifications -> NotificationsScreen(
                            notificationsState = notificationsState,
                            readIds = readIds,
                            onBack = { subScreen = SubScreen.None },
                            onMarkRead = { playerVm.markNotificationRead(it) },
                            onMarkAllRead = { playerVm.markAllNotificationsRead(it) }
                        )

                        SubScreen.MatchHistory -> MatchHistoryScreen(
                            resultsState = resultsState,
                            currentUserId = currentUserId,
                            freeFireUid = profile?.freeFireUid ?: "",
                            onBack = { subScreen = SubScreen.None }
                        )

                        SubScreen.Settings -> SettingsScreen(
                            profile = profile,
                            onBack = { subScreen = SubScreen.None },
                            onUpdatePrefs = { a, m, p -> playerVm.updateNotificationPrefs(a, m, p) },
                            onSignOutComplete = onSignOutComplete
                        )

                        SubScreen.HelpSupport -> HelpSupportScreen(
                            profile = profile,
                            ticketsState = ticketsState,
                            isSubmitting = isSubmitting,
                            onBack = { subScreen = SubScreen.None },
                            onSubmitTicket = { cat, subj, msg ->
                                if (profile != null) playerVm.submitTicket(profile, cat, subj, msg)
                            }
                        )

                        SubScreen.PaymentsInfo -> PlayerPaymentsInfoScreen(
                            transactionsState = transactionsState,
                            onBack = { subScreen = SubScreen.None }
                        )

                        SubScreen.OwnerConsole, SubScreen.None -> {
                            when (activeTab) {
                                MainTab.HOME -> HomeDashboardScreen(
                                    profileState = profileState,
                                    tournamentsState = tournamentsState,
                                    registrationsState = registrationsState,
                                    announcementsState = announcementsState,
                                    matchesState = matchesState,
                                    notificationsState = notificationsState,
                                    readIds = readIds,
                                    hasStaffAccess = hasStaffAccess,
                                    onOpenTournament = { t -> subScreen = SubScreen.TournamentDetails(t.id) },
                                    onOpenAllTournaments = { activeTab = MainTab.ARENA },
                                    onOpenMyTournaments = { activeTab = MainTab.MY_CUPS },
                                    onOpenMatch = { m -> subScreen = SubScreen.MatchDetails(m.id) },
                                    onOpenNotifications = { subScreen = SubScreen.Notifications },
                                    onOpenProfileEdit = { activeTab = MainTab.PROFILE },
                                    onOpenOwnerDashboard = { subScreen = SubScreen.OwnerConsole },
                                    resultsState = resultsState,
                                    onOpenLeaderboard = { activeTab = MainTab.RANKINGS }
                                )

                                MainTab.ARENA -> TournamentListingScreen(
                                    tournamentsState = tournamentsState,
                                    registrationsState = registrationsState,
                                    onOpenTournament = { t -> subScreen = SubScreen.TournamentDetails(t.id) }
                                )

                                MainTab.MY_CUPS -> MyTournamentsScreen(
                                    registrationsState = registrationsState,
                                    tournamentsState = tournamentsState,
                                    matchesState = matchesState,
                                    onOpenTournament = { t -> subScreen = SubScreen.TournamentDetails(t.id) },
                                    onOpenMatch = { m -> subScreen = SubScreen.MatchDetails(m.id) },
                                    onCancelRegistration = { reg -> playerVm.cancelRegistration(reg) }
                                )

                                MainTab.RANKINGS -> LeaderboardScreen(resultsState = resultsState)

                                MainTab.PROFILE -> PlayerProfileScreen(
                                    profileState = profileState,
                                    hasStaffAccess = hasStaffAccess,
                                    isOwner = playerVm.isOwner,
                                    isSubmitting = isSubmitting,
                                    onSaveProfile = { name, ffName, ffUid, photo ->
                                        playerVm.saveProfile(name, ffName, ffUid, photo)
                                    },
                                    onOpenOwnerDashboard = { subScreen = SubScreen.OwnerConsole },
                                    onOpenMatchHistory = { subScreen = SubScreen.MatchHistory },
                                    onOpenNotifications = { subScreen = SubScreen.Notifications },
                                    onOpenSettings = { subScreen = SubScreen.Settings },
                                    onOpenSupport = { subScreen = SubScreen.HelpSupport },
                                    onOpenPaymentsInfo = { subScreen = SubScreen.PaymentsInfo },
                                    onSignOutComplete = onSignOutComplete
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
