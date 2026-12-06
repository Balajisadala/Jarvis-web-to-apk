const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_shiva_123";
const BOB_UID = "bob_other_456";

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

function basePrefs(uid, now) {
  return {
    userId: uid,
    preferredName: "Shiva sir",
    languageCode: "en",
    greetingEnabled: true,
    friendlyModeEnabled: true,
    backgroundShortcutEnabled: true,
    lockScreenCompanionEnabled: true,
    lockScreenHidePrivate: true,
    requireBiometricForSensitive: true,
    suggestionsEnabled: true,
    suggestionFrequency: "BALANCED",
    quietHoursEnabled: true,
    quietStartHour: 22,
    quietEndHour: 7,
    dndRespectEnabled: true,
    weatherCity: "Hyderabad",
    ttsVoiceName: "",
    ttsSpeed: 1.0,
    ttsPitch: 1.0,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user: denied across all JARVIS collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/preferences`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/chats`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/contacts`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/suggestions`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/voiceProfiles`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/preferences`).doc("main").set(basePrefs(ALICE_UID, now))
  );
});

test("Cross-user isolation: Bob cannot read or write Alice's data", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection(`users/${ALICE_UID}/contacts`)
      .doc("contact_1")
      .set({
        userId: ALICE_UID,
        displayName: "Rahul",
        approvedNote: "Project teammate",
        consentGranted: true,
        preferredLanguage: "en",
        createdAt: now,
        updatedAt: now,
      });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/contacts`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/contacts`).doc("contact_1").get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/contacts`).doc("contact_1").update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection(`users/${ALICE_UID}/contacts`).doc("contact_1").delete());
});

test("Preferences: valid create & partial update succeed; ghost field & future timestamp fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/preferences`).doc("main").set(basePrefs(ALICE_UID, created))
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/preferences`).doc("main").update({
      languageCode: "te",
      preferredName: "Shiva sir",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/preferences`).doc("main").update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/preferences`).doc("main").update({
      preferredName: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Contacts: requires explicit consentGranted == true; allows edit & delete by owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Must fail when consentGranted is false
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/contacts`).doc("c_no_consent").set({
      userId: ALICE_UID,
      displayName: "Rahul",
      approvedNote: "Unconsented",
      consentGranted: false,
      preferredLanguage: "en",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Succeeds when consentGranted is true
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/contacts`).doc("c_rahul").set({
      userId: ALICE_UID,
      displayName: "Rahul",
      approvedNote: "Colleague",
      consentGranted: true,
      preferredLanguage: "hi",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/contacts`).doc("c_rahul").update({
      approvedNote: "Design lead",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/contacts`).doc("c_rahul").delete());
});

test("Chats, Suggestions, VoiceProfiles: valid CRUD and @DocumentId `id` rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/chats`).doc("msg_1").set({
      userId: ALICE_UID,
      role: "user",
      text: "Hello JARVIS",
      languageCode: "en",
      sessionTag: "friendly",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject redundant id field
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/chats`).doc("msg_2").set({
      id: "msg_2",
      userId: ALICE_UID,
      role: "model",
      text: "Hello Shiva sir!",
      languageCode: "en",
      sessionTag: "friendly",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/suggestions`).doc("sug_1").set({
      userId: ALICE_UID,
      category: "STUDY",
      title: "Review Kotlin Coroutines",
      body: "15-minute focused study block at 7 PM.",
      contextTag: "daily",
      completed: false,
      dismissed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/voiceProfiles`).doc("vp_1").set({
      userId: ALICE_UID,
      label: "Owner Greeting Sample",
      languageCode: "en",
      sourceType: "RECORDED",
      consentConfirmed: true,
      localFileName: "voice_sample_1.m4a",
      durationMs: 4200,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Unconsented voice profile must fail
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/voiceProfiles`).doc("vp_2").set({
      userId: ALICE_UID,
      label: "Unauthorized",
      languageCode: "en",
      sourceType: "UPLOADED",
      consentConfirmed: false,
      localFileName: "other.m4a",
      durationMs: 3000,
      createdAt: created,
      updatedAt: created,
    })
  );
});
