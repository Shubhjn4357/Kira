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
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

function buildRecord(uid, clientKey, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    userId: uid,
    clientKey,
    kind: "NFC",
    title: "NTAG215 Office Badge",
    subtitle: "ISO/IEC 14443-A",
    identifier: "04 A1 B2 C3 D4 E5 F6",
    details: "504 bytes NDEF writable",
    signalDbm: -48,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated user cannot read, list, or write records", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ref = unauthDb.collection("users").doc(ALICE_UID).collection("records").doc("rec_1");
  await assertFails(ref.get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("records").get());
  await assertFails(ref.set(buildRecord(ALICE_UID, "rec_1")));
});

test("Owner can create, list, read, update, and delete valid records", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("records");
  const ref = col.doc("rec_alpha_1");

  await assertSucceeds(ref.set(buildRecord(ALICE_UID, "rec_alpha_1")));
  await assertSucceeds(col.get());
  await assertSucceeds(ref.get());

  // Partial update mirroring Kotlin repository (createdAt preserved)
  await assertSucceeds(
    ref.update({
      title: "Updated Office Badge",
      details: "Re-scanned with NDEF text",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Without optional signalDbm
  await assertSucceeds(
    col.doc("rec_note_2").set({
      userId: ALICE_UID,
      clientKey: "rec_note_2",
      kind: "NOTE",
      title: "Lab Channel Check",
      subtitle: "Field Note",
      identifier: "",
      details: "Channel 36 cleanest in studio",
      createdAt: new Date(Date.now() - 4000),
      updatedAt: new Date(Date.now() - 4000),
    })
  );

  await assertSucceeds(ref.delete());
});

test("Cross-user access and privilege/schema violations are rejected", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("records")
      .doc("bob_rec")
      .set(buildRecord(BOB_UID, "bob_rec"));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobRef = aliceDb.collection("users").doc(BOB_UID).collection("records").doc("bob_rec");
  await assertFails(bobRef.get());
  await assertFails(bobRef.update({ title: "Hijacked", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bobRef.delete());

  const aliceCol = aliceDb.collection("users").doc(ALICE_UID).collection("records");
  // Unexpected @DocumentId `id` field must fail
  await assertFails(aliceCol.doc("rec_bad_id").set({ ...buildRecord(ALICE_UID, "rec_bad_id"), id: "rec_bad_id" }));
  // Ghost field must fail
  await assertFails(aliceCol.doc("rec_ghost").set({ ...buildRecord(ALICE_UID, "rec_ghost"), isAdmin: true }));
  // Future timestamp must fail
  await assertFails(
    aliceCol.doc("rec_future").set(
      buildRecord(ALICE_UID, "rec_future", { createdAt: new Date(Date.now() + 60000) })
    )
  );
  // Invalid kind enum must fail
  await assertFails(aliceCol.doc("rec_enum").set(buildRecord(ALICE_UID, "rec_enum", { kind: "EXPLOIT" })));
  // Immutable createdAt mutation must fail
  await assertSucceeds(aliceCol.doc("rec_imm").set(buildRecord(ALICE_UID, "rec_imm")));
  await assertFails(
    aliceCol.doc("rec_imm").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
