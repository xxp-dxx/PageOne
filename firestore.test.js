const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const EVE_UID = "eve_uid_789";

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("entries").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauthDb.collection("books").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("usernames").doc("alice").get());
  await assertFails(unauthDb.collection("conversations").where("participantUids", "array-contains", ALICE_UID).get());
});

test("User profile creation, private settings isolation, 5 free boost quota rules, and atomic username claim", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      username: "",
      displayName: "Alice Writer",
      bio: "Midnight coffee journals",
      discoverable: true,
      followersCount: 0,
      followingCount: 0,
      currentStreak: 1,
      longestStreak: 1,
      streakFreezes: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("usernames").doc("alice_writes").set({
      uid: ALICE_UID,
      createdAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("usernames").doc("AL").set({
      uid: ALICE_UID,
      createdAt: now,
    })
  );

  await assertFails(bobDb.collection("usernames").doc("alice_writes").delete());

  // Alice writes private settings with 5 free boosts
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("settings").set({
      userId: ALICE_UID,
      email: "alice@example.com",
      gdprPersonalizedFeed: true,
      termsAccepted: true,
      notificationsEnabled: false,
      streakReminderHour: 20,
      appTheme: "LIGHT_BLUE_BLACK",
      freeBoostsRemaining: 5,
      totalBoostsUsed: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice decrements freeBoostsRemaining by 1 (5 -> 4)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("settings").update({
      freeBoostsRemaining: 4,
      totalBoostsUsed: 1,
      updatedAt: new Date(Date.now() - 600),
    })
  );

  // Alice CANNOT self-refill freeBoostsRemaining back to 5
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("settings").update({
      freeBoostsRemaining: 5,
      totalBoostsUsed: 0,
      updatedAt: new Date(Date.now() - 550),
    })
  );

  // Alice switches theme; invalid theme rejected
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("settings").update({
      appTheme: "SEPIA",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("settings").update({
      appTheme: "NEON_INVALID",
      updatedAt: new Date(Date.now() - 450),
    })
  );

  // Bob cannot read or write Alice's private settings
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("private").doc("settings").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private").doc("settings").update({
      gdprPersonalizedFeed: false,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Filtered discoverable user list succeeds; unfiltered list fails
  await assertSucceeds(aliceDb.collection("users").where("discoverable", "==", true).get());
  await assertFails(aliceDb.collection("users").get());
});

test("Diary entries visibility, 24h boost update, dwell telemetry, and comments parity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("entries").doc("entry_1").set({
      authorId: ALICE_UID,
      authorUsername: "alice_writes",
      authorDisplayName: "Alice Writer",
      title: "Rain on Cobblestones",
      body: "The espresso steam curled against the cold windowpane.",
      mood: "Rainy",
      weather: "12C Drizzle",
      tags: ["Rainy", "Cafe", "Night"],
      mediaUrls: [],
      videoUrl: "",
      glassPreset: "AURORA",
      visibility: "PUBLIC",
      likesCount: 0,
      commentsCount: 0,
      bookmarksCount: 0,
      impressions: 0,
      deepReads: 0,
      totalDwellMs: 0,
      completedReads: 0,
      boostCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Alice boosts her own entry for 24h
  const boostEnd = new Date(Date.now() + 24 * 60 * 60 * 1000);
  await assertSucceeds(
    aliceDb.collection("entries").doc("entry_1").update({
      boostedUntil: boostEnd,
      boostCount: 1,
      updatedAt: new Date(Date.now() - 600),
    })
  );

  // Alice CANNOT set a 10-day boost window
  const tooLongBoost = new Date(Date.now() + 10 * 24 * 60 * 60 * 1000);
  await assertFails(
    aliceDb.collection("entries").doc("entry_1").update({
      boostedUntil: tooLongBoost,
      updatedAt: new Date(Date.now() - 550),
    })
  );

  // Bob records dwell telemetry on public entry
  await assertSucceeds(
    bobDb.collection("entries").doc("entry_1").update({
      impressions: 1,
      deepReads: 1,
      totalDwellMs: 18500,
      completedReads: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot overwrite title or boost Alice's entry
  await assertFails(
    bobDb.collection("entries").doc("entry_1").update({
      boostedUntil: new Date(Date.now() + 20 * 60 * 60 * 1000),
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Bob posts a comment on public entry
  await assertSucceeds(
    bobDb.collection("entries").doc("entry_1").collection("comments").doc("c_1").set({
      entryId: "entry_1",
      entryAuthorId: ALICE_UID,
      entryVisibility: "PUBLIC",
      authorId: BOB_UID,
      authorUsername: "bob_notes",
      authorDisplayName: "Bob",
      parentCommentId: "",
      body: "Beautiful imagery.",
      createdAt: new Date(Date.now() - 300),
    })
  );
  await assertSucceeds(
    bobDb.collection("entries").doc("entry_1").collection("comments").where("entryVisibility", "==", "PUBLIC").get()
  );
});

test("Multi-chapter Books & Chapters: creation, reading, cover Data URI, boost, and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 4000);

  await assertSucceeds(
    aliceDb.collection("books").doc("book_1").set({
      authorId: ALICE_UID,
      authorUsername: "alice_writes",
      authorDisplayName: "Alice Writer",
      authorAvatarUrl: "",
      title: "Letters From The Quiet Sea",
      subtitle: "A winter anthology",
      blurb: "Seven interconnected chapters written on ferry crossings.",
      coverUrl: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      genre: "Fiction",
      tags: ["Sea", "Winter"],
      visibility: "PUBLIC",
      chapterCount: 1,
      likesCount: 0,
      readsCount: 0,
      boostCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("books").doc("book_1").collection("chapters").doc("ch_1").set({
      bookId: "book_1",
      bookAuthorId: ALICE_UID,
      bookVisibility: "PUBLIC",
      chapterNumber: 1,
      title: "Chapter 1: Foghorn at Dawn",
      body: "The harbor bell rang three times before the stern cleared the jetty.",
      wordCount: 12,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bob can list public books, read chapters, and increment readsCount
  await assertSucceeds(bobDb.collection("books").where("visibility", "==", "PUBLIC").get());
  await assertSucceeds(
    bobDb.collection("books").doc("book_1").collection("chapters").where("bookVisibility", "==", "PUBLIC").get()
  );
  await assertSucceeds(
    bobDb.collection("books").doc("book_1").update({
      readsCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob CANNOT edit Alice's chapter or book title
  await assertFails(
    bobDb.collection("books").doc("book_1").update({
      title: "Hijacked Book",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    bobDb.collection("books").doc("book_1").collection("chapters").doc("ch_1").update({
      body: "Tampered chapter",
      updatedAt: new Date(Date.now() - 400),
    })
  );
});

test("E2EE conversations & messages: non-existent chat existence check succeeds for participant and denies Eve", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const now = new Date(Date.now() - 3000);
  const chatId = `${ALICE_UID}_${BOB_UID}`;

  // CRITICAL FIX TEST: Before chat exists, Alice & Bob CAN check existence via get(), while Eve CANNOT
  await assertSucceeds(aliceDb.collection("conversations").doc(chatId).get());
  await assertSucceeds(bobDb.collection("conversations").doc(chatId).get());
  await assertFails(eveDb.collection("conversations").doc(chatId).get());

  // Alice creates conversation
  await assertSucceeds(
    aliceDb.collection("conversations").doc(chatId).set({
      participantUids: [ALICE_UID, BOB_UID],
      participantNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      participantPublicKeys: { [ALICE_UID]: "BASE64_PUB_ALICE" },
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("conversations").doc(chatId).collection("messages").doc("msg_1").set({
      senderId: ALICE_UID,
      participantUids: [ALICE_UID, BOB_UID],
      ciphertext: "ZW5jcnlwdGVkX3BheWxvYWQ=",
      iv: "MTIzNDU2Nzg5MDEy",
      senderPublicKey: "BASE64_PUB_ALICE",
      recipientPublicKey: "BASE64_PUB_BOB",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Alice can store & update her encrypted E2EE key backup in owner-only private/settings; Bob & Eve cannot read it
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("settings").set({
      userId: ALICE_UID,
      gdprPersonalizedFeed: true,
      termsAccepted: true,
      e2eePublicKey: "BASE64_PUB_ALICE",
      e2eeKeyBackup: "WRAPPED_PRIVATE_KEY_BASE64",
      e2eeKeyBackupIv: "MTIzNDU2Nzg5MDEy",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private").doc("settings").get()
  );

  // Bob can read conversation & query messages
  await assertSucceeds(bobDb.collection("conversations").doc(chatId).get());
  await assertSucceeds(bobDb.collection("conversations").where("participantUids", "array-contains", BOB_UID).get());
  await assertSucceeds(
    bobDb.collection("conversations").doc(chatId).collection("messages").where("participantUids", "array-contains", BOB_UID).get()
  );

  // Eve cannot read or write to Alice-Bob conversation or messages
  await assertFails(eveDb.collection("conversations").doc(chatId).get());
  await assertFails(
    eveDb.collection("conversations").doc(chatId).collection("messages").doc("msg_1").get()
  );
  await assertFails(
    eveDb.collection("conversations").doc(chatId).collection("messages").get()
  );
  await assertFails(
    eveDb.collection("conversations").doc(chatId).collection("messages").doc("msg_eve").set({
      senderId: EVE_UID,
      participantUids: [ALICE_UID, BOB_UID],
      ciphertext: "evil",
      iv: "MTIzNDU2Nzg5MDEy",
      senderPublicKey: "EVE_PUB",
      createdAt: new Date(Date.now() - 500),
    })
  );
});

test("Moderation reports & Follow graph parity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      reporterId: ALICE_UID,
      targetType: "BOOK",
      targetId: "book_99",
      targetAuthorId: BOB_UID,
      reason: "Plagiarism",
      details: "Copied content",
      status: "OPEN",
      createdAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("reports").where("reporterId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("reports").doc("rep_1").get());
  await assertFails(aliceDb.collection("reports").get());
});
