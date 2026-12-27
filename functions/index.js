const { onDocumentCreated, onDocumentDeleted, onDocumentUpdated } = require("firebase-functions/v2/firestore");
const { onSchedule } = require("firebase-functions/v2/scheduler");
const admin = require("firebase-admin");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");

admin.initializeApp();

const DATABASE_ID = "ai-studio-android-lumisort-4101078d-7e60-4a86-8ca4-8057160ea376";
const REGION = "us-central1";
const FCM_TOPIC_ALL = "lumisort_all";
const PUSH_CHANNEL_ID = "lumisort_push_channel";

const db = getFirestore(DATABASE_ID);

function getExpiresAtMs(data) {
  if (!data || !data.expiresAt) return 0;
  if (typeof data.expiresAt.toMillis === "function") return data.expiresAt.toMillis();
  if (data.expiresAt instanceof Date) return data.expiresAt.getTime();
  return 0;
}

function getTodayKey(date = new Date()) {
  const y = date.getUTCFullYear();
  const m = String(date.getUTCMonth() + 1).padStart(2, "0");
  const d = String(date.getUTCDate()).padStart(2, "0");
  return `${y}-${m}-${d}`;
}

async function sendDeleteSignal(notifId) {
  if (!notifId) return;
  try {
    await admin.messaging().send({
      topic: FCM_TOPIC_ALL,
      data: {
        action: "delete_notification",
        notifId: String(notifId),
      },
      android: {
        priority: "high",
      },
    });
  } catch (err) {
    console.error("Failed to send delete signal for", notifId, err);
  }
}

async function clearBroadcastIfMatching(notifId) {
  try {
    const ref = db.collection("app_broadcasts").doc("latest");
    const snap = await ref.get();
    if (snap.exists && snap.data()?.notifId === notifId) {
      await ref.delete();
    }
  } catch (err) {
    console.error("Failed to clear app_broadcasts/latest:", err);
  }
}

/**
 * Triggered whenever Admin Panel creates a document in `notifications/{notifId}`.
 * Sends a REAL high-priority FCM push notification with sound to all Android phones
 * subscribed to `lumisort_all` — delivered even when the app is fully closed.
 */
exports.onNotificationCreated = onDocumentCreated(
  {
    document: "notifications/{notifId}",
    database: DATABASE_ID,
    region: REGION,
  },
  async (event) => {
    const snap = event.data;
    if (!snap) return;
    const notifId = event.params.notifId;
    const data = snap.data() || {};

    if (data.active !== true) return;
    const title = String(data.title || "").trim().slice(0, 80);
    const message = String(data.message || "").trim().slice(0, 240);
    if (!title || !message) return;

    const expiresAtMs = getExpiresAtMs(data);
    if (expiresAtMs > 0 && Date.now() > expiresAtMs) {
      await snap.ref.update({ fcmStatus: "expired" });
      return;
    }

    const ttlMs =
      expiresAtMs > 0
        ? Math.max(60_000, Math.min(28 * 86_400_000, expiresAtMs - Date.now()))
        : 24 * 60 * 60 * 1000;

    try {
      const fcmMessageId = await admin.messaging().send({
        topic: FCM_TOPIC_ALL,
        notification: {
          title,
          body: message,
        },
        data: {
          action: "show_notification",
          notifId: String(notifId),
          title,
          message,
          target: String(data.target || "all"),
          expiresAtMs: String(expiresAtMs),
        },
        android: {
          priority: "high",
          ttl: ttlMs,
          notification: {
            channelId: PUSH_CHANNEL_ID,
            sound: "default",
            defaultSound: true,
            defaultVibrateTimings: true,
            tag: String(notifId),
            priority: "HIGH",
          },
        },
      });

      await snap.ref.update({
        fcmStatus: "sent",
        fcmMessageId: String(fcmMessageId || "").slice(0, 160),
        fcmError: "",
      });
    } catch (err) {
      console.error("FCM send failed for", notifId, err);
      await snap.ref.update({
        fcmStatus: "failed",
        fcmError: String(err?.message || err || "Unknown FCM error").slice(0, 240),
      });
    }
  }
);

/**
 * Triggered when Admin Panel deletes a notification from `notifications/{notifId}`.
 * Clears `app_broadcasts/latest` (if matching) and broadcasts a silent data-only FCM
 * delete signal so phones cancel it from the notification bar and never re-show it.
 */
exports.onNotificationDeleted = onDocumentDeleted(
  {
    document: "notifications/{notifId}",
    database: DATABASE_ID,
    region: REGION,
  },
  async (event) => {
    const notifId = event.params.notifId;
    await clearBroadcastIfMatching(notifId);
    await sendDeleteSignal(notifId);
  }
);

/**
 * Triggered if an Admin disables or expires a notification (`active: true -> false`).
 */
exports.onNotificationUpdated = onDocumentUpdated(
  {
    document: "notifications/{notifId}",
    database: DATABASE_ID,
    region: REGION,
  },
  async (event) => {
    const before = event.data?.before?.data();
    const after = event.data?.after?.data();
    if (before?.active === true && after?.active === false) {
      const notifId = event.params.notifId;
      await clearBroadcastIfMatching(notifId);
      await sendDeleteSignal(notifId);
    }
  }
);

/**
 * Runs every minute on Google Cloud so scheduled Auto Posts send real FCM push
 * notifications automatically even when the Admin Panel browser is completely closed.
 */
exports.dispatchScheduledAutoPosts = onSchedule(
  {
    schedule: "every 1 minutes",
    region: REGION,
    timeZone: "UTC",
  },
  async () => {
    const now = new Date();
    const todayKey = getTodayKey(now);
    const nowHHMM = `${String(now.getUTCHours()).padStart(2, "0")}:${String(now.getUTCMinutes()).padStart(2, "0")}`;

    const snap = await db.collection("auto_posts").where("enabled", "==", true).get();
    for (const docSnap of snap.docs) {
      const post = docSnap.data() || {};
      const schedTime = String(post.scheduledTimeHHMM || "").trim();
      if (!/^([01]\d|2[0-3]):[0-5]\d$/.test(schedTime)) continue;
      if (post.lastSentDayKey === todayKey) continue;
      const freq = post.frequency === "once" ? "once" : "daily";
      if (freq === "once" && post.scheduledDate && post.scheduledDate !== todayKey) continue;
      if (nowHHMM < schedTime) continue;

      const title = String(post.title || "").trim().slice(0, 80);
      const message = String(post.message || "").trim().slice(0, 240);
      if (!title || !message) continue;

      const notifRef = await db.collection("notifications").add({
        title,
        message,
        target: "all",
        active: true,
        autoSent: true,
        fcmStatus: "queued",
        createdAt: FieldValue.serverTimestamp(),
      });
      await db.collection("app_broadcasts").doc("latest").set({
        notifId: notifRef.id,
        title,
        message,
        active: true,
        sentAt: FieldValue.serverTimestamp(),
      });
      const patch = {
        lastSentDayKey: todayKey,
        updatedAt: FieldValue.serverTimestamp(),
      };
      if (freq === "once") patch.enabled = false;
      await docSnap.ref.update(patch);
    }
  }
);
