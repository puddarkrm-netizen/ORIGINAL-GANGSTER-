const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const CHARLIE_UID = "charlie_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function past(ms = 5000) {
  return new Date(Date.now() - ms);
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

// --- 1. PRIVATE USER ACCOUNT (PII ISOLATION) ---

test("Private user doc: owner-only CRUD, cross-user & unauth denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = past(10000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      regionFilter: "All",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ regionFilter: "Europe", updatedAt: past(1000) })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: past(1000),
    })
  );
});

// --- 2. PUBLIC PROFILES & FOLLOWS ---

test("Public profiles: create/update/list align with Kotlin queries & block spoofing", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = past(10000);

  const aliceProfile = {
    userId: ALICE_UID,
    displayName: "Alice Kim",
    handle: "alice_kim",
    bio: "Coffee & sunset photos.",
    city: "Seoul",
    countryCode: "KR",
    region: "Asia-Pacific",
    photoData: "",
    statusNote: "Listening to city pop",
    visibility: "public",
    online: true,
    postsCount: 0,
    followersCount: 0,
    followingCount: 0,
    createdAt: ts,
    updatedAt: ts,
  };

  await assertSucceeds(aliceDb.collection("profiles").doc(ALICE_UID).set(aliceProfile));
  await assertFails(unauthDb.collection("profiles").doc(ALICE_UID).get());

  // Cannot include @DocumentId `id` field
  await assertFails(
    bobDb.collection("profiles").doc(BOB_UID).set({
      ...aliceProfile,
      id: BOB_UID,
      userId: BOB_UID,
      handle: "bob_id",
    })
  );

  // Filtered query matching Kotlin OrbitRepository.observePublicProfiles
  await assertSucceeds(
    bobDb.collection("profiles").where("visibility", "==", "public").get()
  );
  // Unfiltered query must fail
  await assertFails(bobDb.collection("profiles").get());

  // Bob can increment followersCount by 1 on Alice, NOT spoof displayName
  await assertSucceeds(
    bobDb.collection("profiles").doc(ALICE_UID).update({
      followersCount: 1,
      updatedAt: past(1000),
    })
  );
  await assertFails(
    bobDb.collection("profiles").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: past(1000),
    })
  );
  await assertFails(
    bobDb.collection("profiles").doc(ALICE_UID).update({
      followersCount: 99,
      updatedAt: past(1000),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("profiles").doc(ALICE_UID).update({
      bio: "Future edit",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("profiles").doc(ALICE_UID).update({
      nicknameClaimed: true,
      handle: "alice_kim",
      updatedAt: past(1000),
    })
  );

  // Follow edges
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("following").doc(ALICE_UID).set({
      followerId: BOB_UID,
      targetId: ALICE_UID,
      createdAt: past(1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("profiles").doc(ALICE_UID).collection("followers").doc(BOB_UID).set({
      followerId: BOB_UID,
      targetId: ALICE_UID,
      createdAt: past(1000),
    })
  );
  await assertFails(
    charlieDb().collection("users").doc(BOB_UID).collection("following").doc(ALICE_UID).get()
  );
});

function charlieDb() {
  return testEnv.authenticatedContext(CHARLIE_UID).firestore();
}

// --- 2B. UNIQUE NICKNAME REGISTRY ---

test("Nicknames: unique claim, format enforcement, public query & owner lifecycle", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = past(10000);

  const claimDoc = {
    userId: ALICE_UID,
    handle: "alice_world",
    displayName: "alice_world",
    city: "Seoul",
    countryCode: "KR",
    photoData: "",
    visibility: "public",
    createdAt: ts,
    updatedAt: ts,
  };

  await assertFails(unauthDb.collection("nicknames").doc("alice_world").get());
  await assertSucceeds(aliceDb.collection("nicknames").doc("alice_world").set(claimDoc));

  // Invalid format (uppercase / too short / symbol) rejected
  await assertFails(
    bobDb.collection("nicknames").doc("Bob!").set({
      ...claimDoc,
      userId: BOB_UID,
      handle: "Bob!",
    })
  );
  await assertFails(
    bobDb.collection("nicknames").doc("ab").set({
      ...claimDoc,
      userId: BOB_UID,
      handle: "ab",
    })
  );

  // Another user cannot overwrite or steal Alice's claimed handle
  await assertFails(
    bobDb.collection("nicknames").doc("alice_world").set({
      ...claimDoc,
      userId: BOB_UID,
    })
  );
  await assertFails(
    bobDb.collection("nicknames").doc("alice_world").update({
      city: "Fake",
      updatedAt: past(1000),
    })
  );
  await assertFails(bobDb.collection("nicknames").doc("alice_world").delete());

  // Filtered public list succeeds; unfiltered fails
  await assertSucceeds(bobDb.collection("nicknames").where("visibility", "==", "public").get());
  await assertFails(bobDb.collection("nicknames").get());
  await assertSucceeds(bobDb.collection("nicknames").doc("alice_world").get());

  // Owner can update metadata and release (delete) claim
  await assertSucceeds(
    aliceDb.collection("nicknames").doc("alice_world").update({
      city: "Busan",
      updatedAt: past(500),
    })
  );
  await assertSucceeds(aliceDb.collection("nicknames").doc("alice_world").delete());
});

// --- 3. GLOBAL WORLD CHAT ROOM ---

test("World messages: text/image/video allowed, reactions only on update, limits enforced", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = past(10000);

  const baseMsg = {
    senderId: ALICE_UID,
    senderNickname: "alice_world",
    senderCity: "Seoul",
    senderCountry: "KR",
    senderPhoto: "",
    text: "Hello everyone from Seoul!",
    visibility: "public",
    createdAt: ts,
    updatedAt: ts,
  };

  await assertSucceeds(aliceDb.collection("world_messages").doc("wm_text").set(baseMsg));
  await assertSucceeds(
    aliceDb.collection("world_messages").doc("wm_image").set({
      ...baseMsg,
      text: "",
      imageData: "data:image/jpeg;base64,abc123",
    })
  );
  await assertSucceeds(
    aliceDb.collection("world_messages").doc("wm_video_clip").set({
      ...baseMsg,
      text: "Quick wave!",
      videoData: "data:video/mp4;base64,AAAA",
      videoThumbData: "data:image/jpeg;base64,thumb",
      videoDurationMs: 4200,
    })
  );
  await assertSucceeds(
    aliceDb.collection("world_messages").doc("wm_video_url").set({
      ...baseMsg,
      text: "",
      videoUrl: "https://example.com/clip.mp4",
    })
  );

  // Empty payload rejected
  await assertFails(
    aliceDb.collection("world_messages").doc("wm_empty").set({
      ...baseMsg,
      text: "",
    })
  );

  // Oversized videoData rejected (> 450,000)
  await assertFails(
    aliceDb.collection("world_messages").doc("wm_huge_video").set({
      ...baseMsg,
      text: "",
      videoData: "x".repeat(450001),
    })
  );

  // Query rules
  await assertFails(unauthDb.collection("world_messages").where("visibility", "==", "public").get());
  await assertSucceeds(bobDb.collection("world_messages").where("visibility", "==", "public").get());
  await assertFails(bobDb.collection("world_messages").get());

  // Reaction-only update succeeds; rewriting text fails
  await assertSucceeds(
    bobDb.collection("world_messages").doc("wm_text").update({
      reaction: "🔥",
      updatedAt: past(1000),
    })
  );
  await assertFails(
    bobDb.collection("world_messages").doc("wm_text").update({
      text: "Spoofed!",
      updatedAt: past(1000),
    })
  );

  // Delete restricted to sender
  await assertFails(bobDb.collection("world_messages").doc("wm_text").delete());
  await assertSucceeds(aliceDb.collection("world_messages").doc("wm_text").delete());
});

// --- 4. GLOBAL POSTS, LIKES & COMMENTS ---

test("Posts, likes, comments: Kotlin payloads & filtered queries succeed; tampering fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = past(10000);

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Alice Kim",
      authorHandle: "alice_kim",
      authorPhoto: "",
      authorCity: "Seoul",
      authorCountry: "KR",
      region: "Asia-Pacific",
      caption: "Golden hour from Namsan!",
      imageData: "",
      gradientKey: "coral_dusk",
      visibility: "public",
      likesCount: 0,
      commentsCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Query aligned with Kotlin
  await assertSucceeds(
    bobDb.collection("posts").where("visibility", "==", "public").get()
  );
  await assertFails(bobDb.collection("posts").get());

  // Bob likes post
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("likes").doc(BOB_UID).set({
      userId: BOB_UID,
      postVisibility: "public",
      createdAt: past(2000),
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({
      likesCount: 1,
      updatedAt: past(1000),
    })
  );

  // Bob cannot delete Alice's post or edit caption
  await assertFails(bobDb.collection("posts").doc("post_1").delete());
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({ caption: "Tampered", updatedAt: past(500) })
  );

  // Comments
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").doc("c_1").set({
      authorId: BOB_UID,
      authorName: "Bob",
      authorHandle: "bob_dev",
      authorPhoto: "",
      text: "Amazing view!",
      postVisibility: "public",
      createdAt: past(1000),
    })
  );
  await assertSucceeds(
    aliceDb
      .collection("posts")
      .doc("post_1")
      .collection("comments")
      .where("postVisibility", "==", "public")
      .get()
  );
  await assertFails(
    aliceDb.collection("posts").doc("post_1").collection("comments").doc("c_1").delete()
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").doc("c_1").delete()
  );
});

// --- 5. STORIES ---

test("Stories: owner create/delete & public filtered query work", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = past(10000);

  await assertSucceeds(
    aliceDb.collection("stories").doc("story_1").set({
      authorId: ALICE_UID,
      authorName: "Alice Kim",
      authorHandle: "alice_kim",
      authorPhoto: "",
      authorCity: "Seoul",
      note: "Grabbing matcha!",
      imageData: "",
      gradientKey: "kyoto_moss",
      visibility: "public",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("stories").where("visibility", "==", "public").get()
  );
  await assertFails(bobDb.collection("stories").doc("story_1").delete());
  await assertSucceeds(aliceDb.collection("stories").doc("story_1").delete());
});

// --- 6. DIRECT MESSAGE CHATS (STRICT 2-MEMBER ISOLATION + VIDEO) ---

test("Direct chats & messages: strictly isolated to the 2 participants", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const cDb = charlieDb();
  const chatId = `${ALICE_UID}_${BOB_UID}`;
  const ts = past(10000);

  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).set({
      memberUids: [ALICE_UID, BOB_UID],
      participantAId: ALICE_UID,
      participantAName: "Alice Kim",
      participantAHandle: "alice_kim",
      participantAPhoto: "",
      participantACity: "Seoul",
      participantBId: BOB_UID,
      participantBName: "Bob",
      participantBHandle: "bob_dev",
      participantBPhoto: "",
      participantBCity: "Lisbon",
      lastMessageText: "",
      lastMessageSenderId: ALICE_UID,
      lastMessageAt: ts,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Outsider Charlie cannot read thread or list Alice's chats
  await assertFails(cDb.collection("chats").doc(chatId).get());
  await assertFails(cDb.collection("chats").where("memberUids", "array-contains", ALICE_UID).get());

  // Kotlin aligned thread query succeeds for Alice & Bob
  await assertSucceeds(
    bobDb.collection("chats").where("memberUids", "array-contains", BOB_UID).get()
  );

  // Send text, video clip, and video URL messages
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("m_1").set({
      memberUids: [ALICE_UID, BOB_UID],
      senderId: ALICE_UID,
      text: "Hey Bob from Seoul!",
      createdAt: past(2000),
      updatedAt: past(2000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("m_video").set({
      memberUids: [ALICE_UID, BOB_UID],
      senderId: ALICE_UID,
      text: "",
      videoData: "data:video/mp4;base64,BBBB",
      videoThumbData: "data:image/jpeg;base64,thumb",
      videoDurationMs: 5500,
      createdAt: past(1800),
      updatedAt: past(1800),
    })
  );
  await assertSucceeds(
    bobDb.collection("chats").doc(chatId).collection("messages").doc("m_url").set({
      memberUids: [ALICE_UID, BOB_UID],
      senderId: BOB_UID,
      text: "Watch this sunset!",
      videoUrl: "https://example.com/sunset.mp4",
      createdAt: past(1500),
      updatedAt: past(1500),
    })
  );
  await assertFails(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("m_empty").set({
      memberUids: [ALICE_UID, BOB_UID],
      senderId: ALICE_UID,
      text: "",
      createdAt: past(1400),
      updatedAt: past(1400),
    })
  );

  // Bob can read messages & react, Charlie cannot read or send
  await assertSucceeds(
    bobDb.collection("chats").doc(chatId).collection("messages")
      .where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("chats").doc(chatId).collection("messages").doc("m_1").update({
      reaction: "❤️",
      updatedAt: past(1000),
    })
  );
  await assertFails(
    bobDb.collection("chats").doc(chatId).collection("messages").doc("m_1").update({
      text: "Rewritten!",
      updatedAt: past(1000),
    })
  );
  await assertFails(
    cDb.collection("chats").doc(chatId).collection("messages").doc("m_1").get()
  );
  await assertFails(
    cDb.collection("chats").doc(chatId).collection("messages").doc("m_hack").set({
      memberUids: [ALICE_UID, BOB_UID],
      senderId: CHARLIE_UID,
      text: "Intruder!",
      createdAt: past(500),
      updatedAt: past(500),
    })
  );
});
