const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_001";
const OWNER_EMAIL = "santosh74644uty@gmail.com";
const ADMIN_UID = "admin_002";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function ownerCtx() {
  return testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  });
}

function spoofedOwnerCtx() {
  return testEnv.authenticatedContext("spoof_999", {
    email: OWNER_EMAIL,
    email_verified: false,
  });
}

function playerCtx(uid) {
  return testEnv.authenticatedContext(uid, {
    email: `${uid}@gmail.com`,
    email_verified: true,
  });
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated requests are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("tournaments").where("published", "==", true).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("matches").get());
  await assertFails(unauthDb.collection("results").where("published", "==", true).get());
});

test("Email spoofing with unverified email cannot assume Owner privileges", async () => {
  const spoofDb = spoofedOwnerCtx().firestore();
  const past = new Date(Date.now() - 5000);
  await assertFails(
    spoofDb.collection("tournaments").doc("tour_spoof").set({
      title: "Fake Cup",
      mode: "SOLO",
      game: "FREE_FIRE",
      mapName: "Bermuda",
      entryType: "FREE",
      entryFeeInr: 0,
      prizePoolText: "5000 Diamonds",
      maxSlots: 48,
      filledSlots: 0,
      status: "OPEN",
      published: true,
      rulesText: "No hacking",
      bannerKey: "banner_solo",
      startTimeMillis: Date.now() + 3600000,
      registrationDeadlineMillis: Date.now() + 1800000,
      killPoints: 2,
      booyahBonus: 12,
      topThreeBonus: 6,
      createdBy: "spoof_999",
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("User profile isolation, role escalation block, and valid updates", async () => {
  const aliceDb = playerCtx(ALICE_UID).firestore();
  const bobDb = playerCtx(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  // Player cannot self-assign ADMIN or OWNER role
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "AliceFF",
      email: "alice@gmail.com",
      freeFireName: "ALICE_OP",
      freeFireUid: "123456789",
      role: "OWNER",
      suspended: false,
      notificationsEnabled: true,
      matchAlertsEnabled: true,
      promoAlertsEnabled: true,
      matchesPlayed: 0,
      totalKills: 0,
      wins: 0,
      totalPoints: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Valid PLAYER creation succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "AliceFF",
      email: "alice@gmail.com",
      freeFireName: "ALICE_OP",
      freeFireUid: "123456789",
      role: "PLAYER",
      suspended: false,
      notificationsEnabled: true,
      matchAlertsEnabled: true,
      promoAlertsEnabled: true,
      matchesPlayed: 0,
      totalKills: 0,
      wins: 0,
      totalPoints: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Player can update allowed profile fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      freeFireName: "ALICE_PRO",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Player cannot modify role or stats
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user PII read is denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
});

test("Owner creates tournament, match, protected room credentials; player joins atomically and obeys release gate", async () => {
  const ownerDb = ownerCtx().firestore();
  const aliceDb = playerCtx(ALICE_UID).firestore();
  const bobDb = playerCtx(BOB_UID).firestore();
  const past = new Date(Date.now() - 10000);

  // Owner creates tournament
  await assertSucceeds(
    ownerDb.collection("tournaments").doc("ff_cup_1").set({
      title: "Venta Booyah Solo Cup",
      mode: "SOLO",
      game: "FREE_FIRE",
      mapName: "Bermuda",
      entryType: "FREE",
      entryFeeInr: 0,
      prizePoolText: "10,000 INR",
      prizeFirst: "6,000 INR",
      prizeSecond: "2,500 INR",
      prizeThird: "1,500 INR",
      maxSlots: 48,
      filledSlots: 0,
      status: "OPEN",
      published: true,
      rulesText: "Classic Bermuda Solo. No emulators.",
      bannerKey: "banner_bermuda",
      startTimeMillis: Date.now() + 3600000,
      registrationDeadlineMillis: Date.now() + 1800000,
      killPoints: 2,
      booyahBonus: 12,
      topThreeBonus: 6,
      createdBy: OWNER_UID,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Player cannot create tournament
  await assertFails(
    aliceDb.collection("tournaments").doc("ff_hack").set({
      title: "Hack Cup",
      mode: "SOLO",
      game: "FREE_FIRE",
      mapName: "Bermuda",
      entryType: "FREE",
      entryFeeInr: 0,
      prizePoolText: "Free",
      maxSlots: 12,
      filledSlots: 0,
      status: "OPEN",
      published: true,
      rulesText: "None",
      bannerKey: "banner_bermuda",
      startTimeMillis: Date.now() + 3600000,
      registrationDeadlineMillis: Date.now() + 1800000,
      killPoints: 1,
      booyahBonus: 12,
      topThreeBonus: 6,
      createdBy: ALICE_UID,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Player filtered list succeeds; unfiltered fails
  await assertSucceeds(aliceDb.collection("tournaments").where("published", "==", true).get());
  await assertFails(aliceDb.collection("tournaments").get());

  // Atomic Solo Registration transaction (create registration + eligiblePlayers + increment filledSlots)
  const batch = aliceDb.batch();
  const regId = `${ALICE_UID}_ff_cup_1`;
  batch.set(aliceDb.collection("registrations").doc(regId), {
    tournamentId: "ff_cup_1",
    tournamentTitle: "Venta Booyah Solo Cup",
    mode: "SOLO",
    userId: ALICE_UID,
    playerName: "AliceFF",
    freeFireName: "ALICE_OP",
    freeFireUid: "123456789",
    memberUids: [ALICE_UID],
    slotNumber: 1,
    status: "CONFIRMED",
    entryType: "FREE",
    createdAt: past,
    updatedAt: past,
  });
  batch.set(
    aliceDb.collection("tournaments").doc("ff_cup_1").collection("eligiblePlayers").doc(ALICE_UID),
    {
      userId: ALICE_UID,
      tournamentId: "ff_cup_1",
      registrationId: regId,
      createdAt: past,
    }
  );
  batch.update(aliceDb.collection("tournaments").doc("ff_cup_1"), {
    filledSlots: 1,
    status: "OPEN",
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(batch.commit());

  // Duplicate registration fails
  await assertFails(
    aliceDb.collection("registrations").doc(regId).set({
      tournamentId: "ff_cup_1",
      tournamentTitle: "Venta Booyah Solo Cup",
      mode: "SOLO",
      userId: ALICE_UID,
      playerName: "AliceFF",
      freeFireName: "ALICE_OP",
      freeFireUid: "123456789",
      memberUids: [ALICE_UID],
      slotNumber: 2,
      status: "CONFIRMED",
      entryType: "FREE",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Create match with FUTURE room release time
  const futureRelease = Date.now() + 600000;
  await assertSucceeds(
    ownerDb.collection("matches").doc("match_1").set({
      tournamentId: "ff_cup_1",
      tournamentTitle: "Venta Booyah Solo Cup",
      matchNumber: 1,
      roundName: "Finals Match 1",
      mapName: "Bermuda",
      mode: "SOLO",
      scheduledTimeMillis: Date.now() + 900000,
      roomReleaseTimeMillis: futureRelease,
      status: "UPCOMING",
      instructions: "Join 10 mins before start.",
      roomConfigured: true,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    ownerDb.collection("matches").doc("match_1").collection("roomCredentials").doc("secret").set({
      tournamentId: "ff_cup_1",
      matchId: "match_1",
      roomId: "99887766",
      roomPassword: "VENTA99",
      instructions: "Slot #1 only.",
      releaseTimeMillis: futureRelease,
      updatedAt: past,
    })
  );

  // Registered Alice CANNOT read room credentials before release time
  await assertFails(
    aliceDb.collection("matches").doc("match_1").collection("roomCredentials").doc("secret").get()
  );

  // Owner updates release time to past
  const pastRelease = Date.now() - 5000;
  await assertSucceeds(
    ownerDb.collection("matches").doc("match_1").update({
      roomReleaseTimeMillis: pastRelease,
      status: "ROOM_LIVE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Registered Alice CAN read room credentials after release time
  await assertSucceeds(
    aliceDb.collection("matches").doc("match_1").collection("roomCredentials").doc("secret").get()
  );

  // Unregistered Bob CANNOT read room credentials even after release time
  await assertFails(
    bobDb.collection("matches").doc("match_1").collection("roomCredentials").doc("secret").get()
  );
});

test("Results, Announcements, Notifications, AuditLogs, PaymentAccounts, SupportTickets permissions", async () => {
  const ownerDb = ownerCtx().firestore();
  const aliceDb = playerCtx(ALICE_UID).firestore();
  const bobDb = playerCtx(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  // Owner creates result & announcement
  await assertSucceeds(
    ownerDb.collection("results").doc("res_1").set({
      tournamentId: "ff_cup_1",
      tournamentTitle: "Venta Booyah Solo Cup",
      matchId: "match_1",
      mode: "SOLO",
      participantId: ALICE_UID,
      participantName: "ALICE_OP",
      freeFireUid: "123456789",
      placement: 1,
      kills: 8,
      placementPoints: 12,
      killPoints: 16,
      totalPoints: 28,
      booyah: true,
      published: true,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    aliceDb.collection("results").doc("res_hack").set({
      tournamentId: "ff_cup_1",
      tournamentTitle: "Venta Booyah Solo Cup",
      matchId: "match_1",
      mode: "SOLO",
      participantId: ALICE_UID,
      participantName: "ALICE_OP",
      freeFireUid: "123456789",
      placement: 1,
      kills: 99,
      placementPoints: 12,
      killPoints: 198,
      totalPoints: 210,
      booyah: true,
      published: true,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(aliceDb.collection("results").where("published", "==", true).get());

  // Audit logs immutable and staff-only
  await assertSucceeds(
    ownerDb.collection("auditLogs").doc("log_1").set({
      actorUid: OWNER_UID,
      actorEmail: OWNER_EMAIL,
      actorRole: "OWNER",
      action: "PUBLISH_RESULT",
      targetType: "RESULT",
      targetId: "res_1",
      summary: "Published Finals Match 1 standings",
      createdAt: past,
    })
  );
  await assertFails(aliceDb.collection("auditLogs").get());
  await assertFails(ownerDb.collection("auditLogs").doc("log_1").delete());

  // Payment accounts strictly Owner-only and paymentsEnabled must stay false
  await assertSucceeds(
    ownerDb.collection("paymentAccounts").doc("primary").set({
      accountHolderName: "Santosh Esports Org",
      onboardingStatus: "NOT_STARTED",
      adultDeclarationVerified: false,
      settlementSchedule: "DISABLED",
      paymentsEnabled: false,
      updatedBy: OWNER_UID,
      updatedAt: past,
    })
  );
  await assertFails(aliceDb.collection("paymentAccounts").doc("primary").get());

  // Support ticket creation & ownership
  await assertSucceeds(
    aliceDb.collection("supportTickets").doc("tkt_1").set({
      userId: ALICE_UID,
      playerName: "ALICE_OP",
      email: "alice@gmail.com",
      category: "ROOM_ISSUE",
      subject: "Need slot check",
      message: "Please verify my Free Fire UID for Slot 1.",
      status: "OPEN",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(bobDb.collection("supportTickets").doc("tkt_1").get());
  await assertSucceeds(
    ownerDb.collection("supportTickets").doc("tkt_1").update({
      status: "RESOLVED",
      adminReply: "Verified for Slot 1!",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
