const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_lepika_001";
const OWNER_EMAIL = "sarkarlepika888@gmail.com";
const ALICE_UID = "player_alice_123";
const BOB_UID = "player_bob_456";
const VALID_SHA256_HASH = "a".repeat(64);
const OTHER_SHA256_HASH = "b".repeat(64);

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validAppConfigPayload(now = new Date(Date.now() - 1000)) {
  return {
    adsEnabled: true,
    bannerEnabled: true,
    interstitialEnabled: true,
    rewardedEnabled: true,
    bannerAdUnitId: "ca-app-pub-3940256099942544/6300978111",
    interstitialAdUnitId: "ca-app-pub-3940256099942544/1033173712",
    rewardedAdUnitId: "ca-app-pub-3940256099942544/5224354917",
    interstitialFrequency: 3,
    levelWinCoins: 25,
    specialOfferCoins: 100,
    freeCoinsBonus: 25,
    tournamentPrizePool: 5000,
    storeDiscountPercent: 0,
    dailyBonusMultiplier: 1,
    dailyBonusEnabled: true,
    storeEnabled: true,
    leaderboardEnabled: true,
    specialOfferEnabled: true,
    hintsEnabled: true,
    extraGlassEnabled: true,
    skipLevelEnabled: true,
    maintenanceMode: false,
    maintenanceMessage: "LumiSort is updating. Back soon!",
    announcementEnabled: true,
    announcementText: "Welcome to LumiSort 3D!",
    updatedAt: now,
  };
}

function validPlayerPayload(uid, now = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    countryCode: "BD",
    countryName: "Bangladesh",
    timeZoneRegion: "Asia/Dhaka",
    appVersion: "1.0",
    unlockedLevel: 5,
    coins: 250,
    activeDayKey: "2026-12-17",
    createdAt: now,
    lastSeenAt: now,
  };
}

function validLeaderboardPayload(uid, now = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    playerName: "LumiPanda101",
    avatarId: "panda",
    currentLevel: 5,
    dailyCoinsEarned: 150,
    dayKey: "2026-12-17",
    updatedAt: now,
  };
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

// --- 1. UNAUTHENTICATED DENIAL ---

test("Unauthenticated users: denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("app_config").doc("global").get());
  await assertFails(unauthDb.collection("admin_private").doc("security").get());
  await assertFails(unauthDb.collection("players").get());
  await assertFails(unauthDb.collection("leaderboard_entries").where("dayKey", "==", "2026-12-17").get());
  await assertFails(unauthDb.collection("players").doc(ALICE_UID).set(validPlayerPayload(ALICE_UID)));
});

// --- 2. EMAIL SPOOFING & OWNER ADMIN SECURITY TESTS ---

test("Email spoofing (unverified owner email): rejected on admin paths", async () => {
  const spoofedDb = testEnv.authenticatedContext("spoof_uid", {
    email: OWNER_EMAIL,
    email_verified: false,
  }).firestore();

  await assertFails(spoofedDb.collection("app_config").doc("global").set(validAppConfigPayload()));
  await assertFails(spoofedDb.collection("admin_private").doc("security").set({
    passwordHash: VALID_SHA256_HASH,
    hint: "my pin",
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertFails(spoofedDb.collection("players").get());
});

test("Verified owner: full control over app_config, admin_private, and player analytics list", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(ownerDb.collection("app_config").doc("global").set(validAppConfigPayload()));
  await assertSucceeds(ownerDb.collection("app_config").doc("global").update({
    levelWinCoins: 50,
    maintenanceMode: true,
    announcementText: "Double coins weekend!",
    updatedAt: new Date(Date.now() - 500),
  }));

  await assertSucceeds(ownerDb.collection("admin_private").doc("security").set({
    passwordHash: VALID_SHA256_HASH,
    hint: "Secret pin",
    updatedAt: new Date(Date.now() - 1000),
  }));

  await assertSucceeds(ownerDb.collection("admin_private").doc("security").update({
    passwordHash: OTHER_SHA256_HASH,
    updatedAt: new Date(Date.now() - 500),
  }));

  await assertSucceeds(ownerDb.collection("players").get());
});

test("Regular player: can read app_config/global, CANNOT write app_config, read admin_private, or list players", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("app_config").doc("global").set(validAppConfigPayload());
    await adminDb.collection("admin_private").doc("security").set({
      passwordHash: VALID_SHA256_HASH,
      updatedAt: new Date(Date.now() - 1000),
    });
    await adminDb.collection("players").doc(BOB_UID).set(validPlayerPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(aliceDb.collection("app_config").doc("global").get());
  await assertFails(aliceDb.collection("app_config").get());
  await assertFails(aliceDb.collection("app_config").doc("global").update({ levelWinCoins: 999 }));
  await assertFails(aliceDb.collection("admin_private").doc("security").get());
  await assertFails(aliceDb.collection("players").get());
  await assertFails(aliceDb.collection("players").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("admins").doc(ALICE_UID).set({
    userId: ALICE_UID,
    label: "Self-Promoted",
    createdAt: new Date(Date.now() - 1000),
  }));
});

// --- 3. PLAYER TELEMETRY ISOLATION & SCHEMA INTEGRITY ---

test("Player analytics: owner create/update works; ghost fields, cross-user writes, and future timestamps fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const createdAt = new Date(Date.now() - 10000);

  await assertSucceeds(aliceDb.collection("players").doc(ALICE_UID).set(validPlayerPayload(ALICE_UID, createdAt)));

  await assertSucceeds(aliceDb.collection("players").doc(ALICE_UID).update({
    countryCode: "BD",
    countryName: "Bangladesh",
    timeZoneRegion: "Asia/Dhaka",
    appVersion: "1.0",
    unlockedLevel: 12,
    coins: 480,
    activeDayKey: "2026-12-17",
    lastSeenAt: new Date(Date.now() - 500),
  }));

  // Immutable createdAt mutation must fail
  await assertFails(aliceDb.collection("players").doc(ALICE_UID).update({
    createdAt: new Date(Date.now() - 200),
    lastSeenAt: new Date(Date.now() - 200),
  }));

  // Future timestamp tampering must fail
  await assertFails(aliceDb.collection("players").doc(ALICE_UID).update({
    lastSeenAt: new Date(Date.now() + 60000),
  }));

  // Ghost field shadow update must fail
  await assertFails(aliceDb.collection("players").doc("ghost_doc").set({
    ...validPlayerPayload("ghost_doc", createdAt),
    userId: ALICE_UID,
    isAdmin: true,
  }));

  // Cross-user write must fail
  await assertFails(aliceDb.collection("players").doc(BOB_UID).set(validPlayerPayload(ALICE_UID, createdAt)));
});

// --- 4. LEADERBOARD QUERIES & VALIDATION ---

test("Leaderboard entries: signed-in create/update & dayKey query succeed; invalid avatar or cross-user update fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("leaderboard_entries").doc(ALICE_UID).set(validLeaderboardPayload(ALICE_UID))
  );

  await assertSucceeds(
    aliceDb.collection("leaderboard_entries").doc(ALICE_UID).update({
      playerName: "AquaPanda",
      avatarId: "cat",
      currentLevel: 8,
      dailyCoinsEarned: 325,
      dayKey: "2026-12-17",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Query matching Kotlin Leaderboard listener
  await assertSucceeds(
    bobDb.collection("leaderboard_entries").where("dayKey", "==", "2026-12-17").limit(100).get()
  );

  // Unfiltered query rejected
  await assertFails(
    bobDb.collection("leaderboard_entries").get()
  );

  // Invalid avatar enum rejected
  await assertFails(
    aliceDb.collection("leaderboard_entries").doc(ALICE_UID).update({
      avatarId: "dragon",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user tamper rejected
  await assertFails(
    bobDb.collection("leaderboard_entries").doc(ALICE_UID).update({
      dailyCoinsEarned: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
