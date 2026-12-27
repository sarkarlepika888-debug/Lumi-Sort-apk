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

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validAdminControlsPayload(now = new Date(Date.now() - 1000)) {
  return {
    ads_on: true,
    banner_ads_on: true,
    interstitial_ads_on: true,
    rewarded_ads_on: true,
    admob_enabled: true,
    monetag_enabled: false,
    adsterra_enabled: false,
    banner_ad_unit_id: "ca-app-pub-3940256099942544/6300978111",
    interstitial_ad_unit_id: "ca-app-pub-3940256099942544/1033173712",
    rewarded_ad_unit_id: "ca-app-pub-3940256099942544/5224354917",
    monetag_zone_id: "",
    adsterra_key: "",
    interstitial_after_level: 3,
    level_win_coins: 25,
    daily_bonus_coins: 10,
    double_coin_multiplier: 2,
    special_offer_coins: 100,
    free_coins_bonus: 25,
    tournament_prize_pool: 5000,
    store_discount_percent: 0,
    daily_bonus_enabled: true,
    store_enabled: true,
    leaderboard_enabled: true,
    special_offer_enabled: true,
    hints_enabled: true,
    extra_glass_enabled: true,
    skip_level_enabled: true,
    maintenance_mode: false,
    maintenance_message: "LumiSort 3D is updating with exciting new features. Back soon!",
    home_notice_enabled: false,
    home_notice_banner: "",
    updatedAt: now,
  };
}

function validPlayerPayload(uid, now = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    playerName: "LumiDrop101",
    level: 5,
    unlockedLevel: 5,
    coins: 250,
    online: true,
    lastActive: now,
    lastSeenAt: now,
    city: "Kolkata",
    countryCode: "IN",
    countryName: "India",
    timeZoneRegion: "Asia/Kolkata",
    installSource: "Play Store",
    appVersion: "1.0",
    activeDayKey: "2026-12-18",
    firstActiveDayKey: "2026-12-18",
    sessionsCount: 1,
    cameBack: false,
    banned: false,
    adminCoinBalance: 250,
    adminCoinSyncId: 0,
    createdAt: now,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users: can read adminControls/global and app_config/global only; denied elsewhere", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauthDb.collection("adminControls").doc("global").get());
  await assertSucceeds(unauthDb.collection("app_config").doc("global").get());
  await assertFails(unauthDb.collection("adminControls").get());
  await assertFails(unauthDb.collection("adminControls").doc("global").set(validAdminControlsPayload()));
  await assertFails(unauthDb.collection("players").get());
  await assertFails(unauthDb.collection("reports").get());
  await assertFails(unauthDb.collection("notifications").get());
  await assertFails(unauthDb.collection("ad_earnings").doc("summary").get());
});

test("Verified owner can write adminControls, manage bans/coins, notifications, auto_posts, and ad_earnings", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(ownerDb.collection("adminControls").doc("global").set(validAdminControlsPayload()));
  await assertSucceeds(ownerDb.collection("admin_private").doc("security").set({
    passwordHash: VALID_SHA256_HASH,
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertSucceeds(ownerDb.collection("notifications").doc("n1").set({
    title: "Double Coins!",
    message: "Play now",
    target: "all",
    active: true,
    createdAt: new Date(Date.now() - 1000),
  }));
  await assertSucceeds(ownerDb.collection("ad_earnings").doc("summary").set({
    admobRevenueUsd: 0,
    admobImpressions: 0,
    monetagRevenueUsd: 0,
    monetagImpressions: 0,
    adsterraRevenueUsd: 0,
    adsterraImpressions: 0,
    updatedAt: new Date(Date.now() - 1000),
  }));
});

test("Player cannot self-ban, spoof coin override, or write adminControls; admin can adjust coins & ban", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("players").doc(ALICE_UID).set(validPlayerPayload(ALICE_UID, now)));
  await assertFails(aliceDb.collection("players").doc(ALICE_UID).update({ banned: true }));
  await assertFails(aliceDb.collection("players").doc(ALICE_UID).update({ adminCoinSyncId: 5 }));
  await assertFails(aliceDb.collection("adminControls").doc("global").set(validAdminControlsPayload()));

  await assertSucceeds(ownerDb.collection("players").doc(ALICE_UID).update({
    coins: 900,
    adminCoinBalance: 900,
    adminCoinSyncId: 1,
    banned: true,
    banReason: "Cheating",
  }));
});

test("Admin-only level_override is blocked for regular and unauthenticated users", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("admin_private").doc("level_override").get());
  await assertFails(aliceDb.collection("admin_private").doc("level_override").get());
  await assertFails(aliceDb.collection("admin_private").doc("level_override").set({
    targetLevel: 12,
    syncId: 1,
    updatedAt: now,
  }));

  await assertSucceeds(ownerDb.collection("admin_private").doc("level_override").set({
    targetLevel: 12,
    syncId: 1,
    updatedAt: now,
  }));
  await assertFails(ownerDb.collection("admin_private").doc("level_override").update({
    targetLevel: 105,
    syncId: 2,
    updatedAt: now,
  }));
  await assertSucceeds(ownerDb.collection("admin_private").doc("level_override").update({
    targetLevel: 25,
    syncId: 2,
    updatedAt: now,
  }));
  await assertSucceeds(ownerDb.collection("admin_private").doc("level_override").get());
  await assertFails(aliceDb.collection("admin_private").doc("level_override").get());
});

test("adminControls update popup fields validate https link and allow public read", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(ownerDb.collection("adminControls").doc("global").set({
    ...validAdminControlsPayload(now),
    new_update_enabled: true,
    update_version: "1.0.4",
    update_message: "New update!",
    update_link: "javascript:alert(1)",
  }));

  await assertSucceeds(ownerDb.collection("adminControls").doc("global").set({
    ...validAdminControlsPayload(now),
    new_update_enabled: true,
    update_version: "1.0.4",
    update_message: "New features are ready!",
    update_link: "https://sarkarlepika888-debug.github.io/Lumi-Sort-apk/release-apk/app-debug.apk",
  }));

  await assertSucceeds(unauthDb.collection("adminControls").doc("global").get());
});

test("app_broadcasts/latest is public-read, admin-write; active notifications readable by signed-in users", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(aliceDb.collection("app_broadcasts").doc("latest").set({
    notifId: "n1",
    title: "Fake",
    message: "Spoof",
    active: true,
    sentAt: now,
  }));
  await assertSucceeds(ownerDb.collection("app_broadcasts").doc("latest").set({
    notifId: "n1",
    title: "Bonus Event",
    message: "Play now for extra coins!",
    active: true,
    sentAt: now,
  }));
  await assertSucceeds(unauthDb.collection("app_broadcasts").doc("latest").get());

  await assertSucceeds(ownerDb.collection("notifications").doc("n1").set({
    title: "Bonus Event",
    message: "Play now!",
    target: "all",
    active: true,
    autoSent: true,
    createdAt: now,
  }));
  await assertSucceeds(aliceDb.collection("notifications").where("active", "==", true).get());
  await assertFails(aliceDb.collection("notifications").get());
});

test("player_saves accepts optional playerBanner and keeps strict owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);
  const savePayload = {
    userId: ALICE_UID,
    playerName: "Alice",
    playerAvatar: "cat",
    playerBanner: "sunset_gold",
    coins: 500,
    currentLevel: 10,
    unlockedLevel: 10,
    completedLevels: [1, 2, 3],
    skippedLevels: [],
    unlockedShapes: ["classic"],
    activeShape: "classic",
    unlockedThemes: ["midnight"],
    activeTheme: "midnight",
    undos: 3,
    hints: 2,
    extraGlasses: 1,
    soundOn: true,
    tutorialDone: true,
    bonusDayIndex: 2,
    lastBonusClaimDayStr: "2026-12-26",
    lastClaimedDayIndex: 1,
    dailyTournamentDayKey: "2026-12-26",
    dailyCoinsEarned: 120,
    lastClaimedTournamentDayKey: "",
    lastWinnerName: "",
    lastWinnerCoins: 0,
    lastWinnerPrize: 0,
    leaderboardAdCounter: 0,
    updatedAt: now,
  };

  await assertSucceeds(aliceDb.collection("player_saves").doc(ALICE_UID).set(savePayload));
  await assertSucceeds(aliceDb.collection("player_saves").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("player_saves").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("player_saves").doc(ALICE_UID).set(savePayload));
});

test("website_country_counts enforces real country names and atomic +1 increment", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("website_country_counts").doc("ZZ").set({
    countryCode: "ZZ",
    countryName: "Unknown",
    count: 1,
    updatedAt: now,
  }));
  await assertFails(unauthDb.collection("website_country_counts").doc("IN").set({
    countryCode: "IN",
    countryName: "India",
    count: 50,
    updatedAt: now,
  }));
  await assertSucceeds(unauthDb.collection("website_country_counts").doc("IN").set({
    countryCode: "IN",
    countryName: "India",
    count: 1,
    updatedAt: now,
  }));
  await assertFails(unauthDb.collection("website_country_counts").doc("IN").update({
    count: 10,
    updatedAt: now,
  }));
  await assertSucceeds(unauthDb.collection("website_country_counts").doc("IN").update({
    count: 2,
    updatedAt: now,
  }));
  await assertSucceeds(unauthDb.collection("website_country_counts").get());
  await assertFails(unauthDb.collection("website_country_counts").doc("IN").delete());
  await assertSucceeds(ownerDb.collection("website_country_counts").doc("IN").delete());
});

test("fcm_tokens: owner registers/deletes own token; admin reads/lists; others denied", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);
  const validTokenDoc = {
    userId: ALICE_UID,
    token: "fcm_sample_token_value_1234567890_abcdefghijklmnopqrstuvwxyz",
    platform: "android",
    topic: "lumisort_all",
    enabled: true,
    appVersion: "1.0.5",
    updatedAt: now,
  };

  await assertFails(unauthDb.collection("fcm_tokens").doc("tok_alice_1").set(validTokenDoc));
  await assertSucceeds(aliceDb.collection("fcm_tokens").doc("tok_alice_1").set(validTokenDoc));
  await assertFails(aliceDb.collection("fcm_tokens").doc("tok_alice_1").get());
  await assertFails(aliceDb.collection("fcm_tokens").get());
  await assertFails(bobDb.collection("fcm_tokens").doc("tok_alice_1").delete());
  await assertFails(bobDb.collection("fcm_tokens").doc("tok_alice_1").update({ enabled: false }));
  await assertSucceeds(aliceDb.collection("fcm_tokens").doc("tok_alice_1").update({ enabled: false, updatedAt: now }));
  await assertSucceeds(ownerDb.collection("fcm_tokens").get());
  await assertSucceeds(ownerDb.collection("fcm_tokens").doc("tok_alice_1").get());
  await assertSucceeds(aliceDb.collection("fcm_tokens").doc("tok_alice_1").delete());
});

test("notifications support expiresAt & fcmStatus and admin delete removes notifications and app_broadcasts/latest", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);
  const expires = new Date(Date.now() + 86400 * 1000);

  await assertSucceeds(ownerDb.collection("notifications").doc("notif_del_1").set({
    title: "Flash Coins",
    message: "Claim your coins now!",
    target: "all",
    active: true,
    autoSent: false,
    expiresAt: expires,
    fcmStatus: "queued",
    createdAt: now,
  }));
  await assertSucceeds(ownerDb.collection("app_broadcasts").doc("latest").set({
    notifId: "notif_del_1",
    title: "Flash Coins",
    message: "Claim your coins now!",
    active: true,
    sentAt: now,
  }));

  await assertFails(aliceDb.collection("notifications").doc("notif_del_1").delete());
  await assertFails(aliceDb.collection("app_broadcasts").doc("latest").delete());
  await assertSucceeds(ownerDb.collection("notifications").doc("notif_del_1").delete());
  await assertSucceeds(ownerDb.collection("app_broadcasts").doc("latest").delete());
});


