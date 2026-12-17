const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";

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

function validFolioPayload(uid, now) {
  return {
    userId: uid,
    name: "Architecture & Craft",
    description: "Monographs, essays, and spatial theory.",
    accentColorHex: "#1E4D3B",
    iconKey: "compass",
    createdAt: now,
    updatedAt: now,
  };
}

function validEntryPayload(uid, folioId, now) {
  return {
    userId: uid,
    folioId,
    title: "The Poetics of Space",
    author: "Gaston Bachelard",
    format: "BOOK",
    status: "READING",
    currentPage: 84,
    totalPages: 241,
    rating: 5,
    favorite: true,
    notes: "Notes on intimate immensity and corners.",
    tags: ["architecture", "philosophy"],
    createdAt: now,
    updatedAt: now,
  };
}

function validExcerptPayload(uid, entryId, now) {
  return {
    userId: uid,
    entryId,
    entryTitle: "The Poetics of Space",
    quoteText: "A house that has been experienced is not an inert box.",
    reflection: "Lived memory transforms geometry into shelter.",
    pageNumber: 47,
    pinned: true,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated requests are denied across folios, entries, and excerpts", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection(`users/${ALICE_UID}/folios`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/entries`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/excerpts`).get());

  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/folios/folio_1`).set(validFolioPayload(ALICE_UID, past))
  );
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/entries/entry_1`).set(validEntryPayload(ALICE_UID, "", past))
  );
});

test("Cross-user isolation denies reading or modifying another user's library", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc(`users/${BOB_UID}/folios/folio_bob`).set(validFolioPayload(BOB_UID, past));
    await db.doc(`users/${BOB_UID}/entries/entry_bob`).set(validEntryPayload(BOB_UID, "folio_bob", past));
    await db.doc(`users/${BOB_UID}/excerpts/excerpt_bob`).set(validExcerptPayload(BOB_UID, "entry_bob", past));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection(`users/${BOB_UID}/folios`).get());
  await assertFails(aliceDb.doc(`users/${BOB_UID}/entries/entry_bob`).get());
  await assertFails(aliceDb.doc(`users/${BOB_UID}/excerpts/excerpt_bob`).get());
  await assertFails(
    aliceDb.doc(`users/${BOB_UID}/entries/entry_bob`).update({
      favorite: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceDb.doc(`users/${BOB_UID}/folios/folio_bob`).delete());
});

test("Owner can create, list, partially update, and delete folios, entries, and excerpts", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  // Create Folio
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/folios/folio_1`).set(validFolioPayload(ALICE_UID, created))
  );
  // Create Entry linked to Folio
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/entries/entry_1`).set(validEntryPayload(ALICE_UID, "folio_1", created))
  );
  // Create Unfiled Entry (folioId = "")
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/entries/entry_2`).set(validEntryPayload(ALICE_UID, "", created))
  );
  // Create Excerpt linked to entry_1
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/excerpts/excerpt_1`).set(validExcerptPayload(ALICE_UID, "entry_1", created))
  );

  // List subcollections (mirrors Kotlin Flow queries)
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/folios`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/entries`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/excerpts`).get());

  // Partial update: progress & status
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/entries/entry_1`).update({
      currentPage: 241,
      status: "FINISHED",
      updatedAt: updated,
    })
  );

  // Partial update: favorite toggle
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/entries/entry_1`).update({
      favorite: false,
      updatedAt: updated,
    })
  );

  // Partial update: excerpt pin toggle
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/excerpts/excerpt_1`).update({
      pinned: false,
      updatedAt: updated,
    })
  );

  // Delete
  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/excerpts/excerpt_1`).delete());
  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/entries/entry_1`).delete());
  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/folios/folio_1`).delete());
});

test("Rejects @DocumentId 'id' injection, orphaned references, future timestamps, and invalid bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const future = new Date(Date.now() + 120000);

  // Reject 'id' field in payload
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/folios/folio_bad_id`).set({
      id: "folio_bad_id",
      ...validFolioPayload(ALICE_UID, created),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/folios/folio_ghost`).set({
      ...validFolioPayload(ALICE_UID, created),
      isAdmin: true,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/folios/folio_future`).set(validFolioPayload(ALICE_UID, future))
  );

  // Reject entry referencing non-existent folioId
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/entries/entry_orphan`).set(
      validEntryPayload(ALICE_UID, "missing_folio_999", created)
    )
  );

  // Reject excerpt referencing non-existent entryId
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/excerpts/excerpt_orphan`).set(
      validExcerptPayload(ALICE_UID, "missing_entry_999", created)
    )
  );

  // Reject currentPage > totalPages
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/entries/entry_bad_pages`).set({
      ...validEntryPayload(ALICE_UID, "", created),
      currentPage: 500,
      totalPages: 200,
    })
  );

  // Reject mutating immutable createdAt on update
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/folios/folio_imm`).set(validFolioPayload(ALICE_UID, created))
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/folios/folio_imm`).update({
      name: "Renamed",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
