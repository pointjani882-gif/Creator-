const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_creator_1";
const BOB_UID = "bob_creator_2";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

test("Unauthenticated users cannot read or write CreatorPilot collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).collection("scheduledPosts").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("profile").doc("settings").set({
      userId: ALICE_UID,
      channelName: "Hack",
      niche: "Tech",
      assistantLanguage: "hinglish",
      autonomyMode: "ask_first",
      defaultVisibility: "public",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create, update, and list profile, social accounts, posts, audits, and chat", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Channel profile
  const profileRef = aliceDb.collection("users").doc(ALICE_UID).collection("profile").doc("settings");
  await assertSucceeds(
    profileRef.set({
      userId: ALICE_UID,
      channelName: "AJ Tech Studio",
      niche: "Tech Reviews",
      targetAudience: "Urdu and Hindi creators",
      assistantLanguage: "hinglish",
      autonomyMode: "ask_first",
      defaultVisibility: "public",
      defaultCategory: "Science & Technology",
      autoOptimizeTags: true,
      autoCrossPostCopy: true,
      youtubeChannelId: "@ajtechstudio",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    profileRef.update({
      autonomyMode: "auto_apply",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Social account
  const ytRef = aliceDb.collection("users").doc(ALICE_UID).collection("socialAccounts").doc("youtube");
  await assertSucceeds(
    ytRef.set({
      userId: ALICE_UID,
      platform: "youtube",
      handle: "@ajtechstudio",
      displayName: "AJ Tech Studio",
      followersCount: 1200,
      totalViews: 45000,
      videoCount: 28,
      connectionStatus: "studio_linked",
      autoPostEnabled: true,
      bestPostWindow: "Fri & Sun 7:00 PM",
      bioNotes: "Tech tutorials & AI apps",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    ytRef.update({
      connectionStatus: "live_api",
      followersCount: 1500,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Scheduled post
  const postRef = aliceDb.collection("users").doc(ALICE_UID).collection("scheduledPosts").doc("post_1");
  await assertSucceeds(
    postRef.set({
      userId: ALICE_UID,
      title: "Best Free AI Apps 2027",
      description: "Full Urdu guide to creator AI apps",
      tags: ["ai", "youtube", "tech"],
      platform: "all",
      tiktokCaption: "Top 3 AI apps!",
      instagramCaption: "Save this reel for later",
      thumbnailPrompt: "Glowing neon smartphone with AI sparkles",
      scheduledFor: "Tomorrow, 7:00 PM",
      status: "scheduled",
      createdByAi: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    postRef.update({
      status: "published",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("scheduledPosts").get()
  );

  // Audit suggestion
  const auditRef = aliceDb.collection("users").doc(ALICE_UID).collection("auditSuggestions").doc("audit_1");
  await assertSucceeds(
    auditRef.set({
      userId: ALICE_UID,
      title: "Enable Auto SEO Tags",
      message: "Sir, auto tags enable karne se discovery 2x better hogi.",
      category: "tags",
      severity: "high",
      proposedFix: "Turn on autoOptimizeTags in studio settings",
      expectedImpact: "+25% Search Impressions",
      targetField: "autoOptimizeTags",
      targetValue: "true",
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    auditRef.update({
      status: "applied",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Chat message
  const msgRef = aliceDb.collection("users").doc(ALICE_UID).collection("chatMessages").doc("msg_1");
  await assertSucceeds(
    msgRef.set({
      userId: ALICE_UID,
      sender: "assistant",
      content: "Sir, aapka post schedule karne ke liye ready hai!",
      actionSummary: "Schedule post for tomorrow",
      actionType: "CREATE_SCHEDULED_POST",
      actionPayload: "{}",
      actionStatus: "pending",
      createdAt: ts,
    })
  );
  await assertSucceeds(
    msgRef.update({
      actionStatus: "executed",
      actionSummary: "Post scheduled successfully",
    })
  );
});

test("Cross-user access and schema/ghost-field tampering are denied", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).collection("scheduledPosts").doc("bob_post").set({
      userId: BOB_UID,
      title: "Bob Video",
      description: "Private",
      platform: "youtube",
      status: "draft",
      scheduledFor: "Later",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // Cross-user read/update denied
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("scheduledPosts").doc("bob_post").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("scheduledPosts").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("scheduledPosts").doc("bob_post").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ghost field & extra `id` field denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("scheduledPosts").doc("bad_post").set({
      id: "bad_post",
      userId: ALICE_UID,
      title: "Bad",
      description: "Extra id",
      platform: "youtube",
      status: "draft",
      scheduledFor: "Soon",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Future timestamp denied
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).collection("chatMessages").doc("future_msg").set({
      userId: BOB_UID,
      sender: "user",
      content: "Hi",
      actionStatus: "none",
      createdAt: new Date(Date.now() + 120000),
    })
  );
});
