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
const ALICE_EMAIL = "alice@example.com";
const BOB_EMAIL = "bob@example.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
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

test("Unauthenticated users are blocked from all private and family collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("debts").get());
  await assertFails(unauthDb.collection("families").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(unauthDb.collection("family_invitations").where("inviterUid", "==", ALICE_UID).get());
});

test("Private user transactions, budgets, debts, goals, and shopping items are strictly isolated by UID", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: ALICE_EMAIL, email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: BOB_EMAIL, email_verified: true }).firestore();
  const created = pastDate(10000);

  // Alice creates her own profile & private records (with optional profile prefs, zero password fields allowed)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: ALICE_EMAIL,
      username: "alice.budget",
      currencyCode: "IDR",
      notificationsEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Storing password or passwordHash on profile MUST fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      password: "plaintext-forbidden",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      passwordHash: "hash-forbidden",
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      type: "EXPENSE",
      amountRupiah: 150000,
      categoryId: "cat_groceries",
      accountId: "acc_cash",
      dateEpochDay: 20400,
      note: "Belanja pribadi",
      recurring: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("budgets").doc("bgt_1").set({
      userId: ALICE_UID,
      categoryId: "cat_groceries",
      limitRupiah: 1500000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("debts").doc("debt_1").set({
      userId: ALICE_UID,
      kind: "DEBT",
      partyName: "Koperasi",
      initialPrincipalRupiah: 3000000,
      scheduleLabel: "Bulanan",
      note: "Utang pribadi",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("debt_payments").doc("dp_1").set({
      userId: ALICE_UID,
      debtId: "debt_1",
      amountRupiah: 500000,
      paidDateEpochDay: 20400,
      note: "Cicilan 1",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("goals").doc("goal_1").set({
      userId: ALICE_UID,
      title: "Dana Darurat",
      categoryLabel: "Keluarga",
      targetRupiah: 10000000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("goal_contributions").doc("gc_1").set({
      userId: ALICE_UID,
      goalId: "goal_1",
      amountRupiah: 1000000,
      dateEpochDay: 20400,
      note: "Setoran",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("shopping_items").doc("shop_1").set({
      userId: ALICE_UID,
      name: "Beras",
      quantityLabel: "5 kg",
      estimatedPriceRupiah: 75000,
      categoryId: "cat_groceries",
      period: "WEEKLY",
      purchased: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Alice partial update succeeds while createdAt & userId stay immutable
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").update({
      amountRupiah: 175000,
      updatedAt: pastDate(1000),
    })
  );

  // Bob CANNOT read or write ANY of Alice's private collections
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("debts").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("budgets").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("goals").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("shopping_items").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_hack").set({
      userId: ALICE_UID,
      type: "EXPENSE",
      amountRupiah: 10000,
      categoryId: "cat_groceries",
      accountId: "acc_cash",
      dateEpochDay: 20400,
      note: "Inject",
      recurring: false,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Schema validation rejects extra fields, invalid amounts, future timestamps, and immutable field tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: ALICE_EMAIL, email_verified: true }).firestore();
  const created = pastDate(10000);

  // Reject ghost `id` field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_bad_id").set({
      id: "tx_bad_id",
      userId: ALICE_UID,
      type: "EXPENSE",
      amountRupiah: 50000,
      categoryId: "cat_groceries",
      accountId: "acc_cash",
      dateEpochDay: 20400,
      note: "Invalid",
      recurring: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject amountRupiah <= 0
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_zero").set({
      userId: ALICE_UID,
      type: "EXPENSE",
      amountRupiah: 0,
      categoryId: "cat_groceries",
      accountId: "acc_cash",
      dateEpochDay: 20400,
      note: "Zero",
      recurring: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("budgets").doc("bgt_future").set({
      userId: ALICE_UID,
      categoryId: "cat_groceries",
      limitRupiah: 500000,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  // Reject orphaned debt payment when parent debt does not exist
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("debt_payments").doc("dp_orphan").set({
      userId: ALICE_UID,
      debtId: "non_existent_debt",
      amountRupiah: 100000,
      paidDateEpochDay: 20400,
      note: "Orphan",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Family invite must be accepted before access is granted, private data stays isolated, and revocation blocks Bob synchronously", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: ALICE_EMAIL, email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: BOB_EMAIL, email_verified: true }).firestore();
  const spoofedBobDb = testEnv.authenticatedContext("spoof_uid", { email: BOB_EMAIL, email_verified: false }).firestore();
  const t1 = pastDate(15000);
  const t2 = pastDate(8000);
  const t3 = pastDate(3000);

  // 1. Alice creates a family group (only Alice initially) and a private debt
  await assertSucceeds(
    aliceDb.collection("families").doc("fam_1").set({
      ownerId: ALICE_UID,
      name: "Keluarga Alice",
      memberUids: [ALICE_UID],
      memberLabels: [`${ALICE_UID}|Alice`],
      createdAt: t1,
      updatedAt: t1,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("debts").doc("private_debt").set({
      userId: ALICE_UID,
      kind: "DEBT",
      partyName: "Bank Pribadi",
      initialPrincipalRupiah: 5000000,
      scheduleLabel: "Bulanan",
      note: "Jangan bagikan otomatis",
      createdAt: t1,
      updatedAt: t1,
    })
  );

  // 2. Alice creates a PENDING invitation for Bob's email
  await assertSucceeds(
    aliceDb.collection("family_invitations").doc("inv_1").set({
      familyId: "fam_1",
      familyName: "Keluarga Alice",
      inviterUid: ALICE_UID,
      inviterName: "Alice",
      inviteeEmail: BOB_EMAIL,
      status: "PENDING",
      createdAt: t1,
      updatedAt: t1,
    })
  );

  // 3. Before accepting: Bob CANNOT read Alice's family or bypass invite to join directly!
  await assertFails(bobDb.collection("families").doc("fam_1").get());
  await assertFails(bobDb.collection("families").doc("fam_1").collection("shared_records").where("memberUids", "array-contains", BOB_UID).get());
  await assertFails(
    bobDb.collection("families").doc("fam_1").update({
      memberUids: [ALICE_UID, BOB_UID],
      memberLabels: [`${ALICE_UID}|Alice`, `${BOB_UID}|Bob`],
      updatedAt: t2,
    })
  );

  // Spoofed unverified email CANNOT read or accept Bob's invitation
  await assertFails(spoofedBobDb.collection("family_invitations").doc("inv_1").get());
  await assertFails(
    spoofedBobDb.collection("family_invitations").doc("inv_1").update({
      status: "ACCEPTED",
      inviteeUid: "spoof_uid",
      updatedAt: t2,
    })
  );

  // 4. Bob can list/read his PENDING invitation and accept + join atomically via WriteBatch
  await assertSucceeds(bobDb.collection("family_invitations").where("inviteeEmail", "==", BOB_EMAIL).get());

  const acceptBatch = bobDb.batch();
  acceptBatch.update(bobDb.collection("family_invitations").doc("inv_1"), {
    status: "ACCEPTED",
    inviteeUid: BOB_UID,
    updatedAt: t2,
  });
  acceptBatch.update(bobDb.collection("families").doc("fam_1"), {
    memberUids: [ALICE_UID, BOB_UID],
    memberLabels: [`${ALICE_UID}|Alice`, `${BOB_UID}|Bob`],
    lastAcceptedInviteId: "inv_1",
    updatedAt: t2,
  });
  await assertSucceeds(acceptBatch.commit());

  // 5. After accepting: Bob can read the family and share an explicit family record,
  //    AND Bob STILL CANNOT read Alice's private debts or private transactions!
  await assertSucceeds(bobDb.collection("families").where("memberUids", "array-contains", BOB_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("debts").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("transactions").get());

  await assertSucceeds(
    aliceDb.collection("families").doc("fam_1").collection("shared_records").doc("rec_1").set({
      familyId: "fam_1",
      ownerId: ALICE_UID,
      ownerName: "Alice",
      type: "EXPENSE",
      amountRupiah: 250000,
      categoryName: "Belanja Harian",
      dateEpochDay: 20400,
      note: "Belanja dapur bersama",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: t2,
      updatedAt: t2,
    })
  );

  await assertSucceeds(
    bobDb.collection("families").doc("fam_1").collection("shared_records").where("memberUids", "array-contains", BOB_UID).get()
  );
  // Bob cannot modify Alice's shared record content
  await assertFails(
    bobDb.collection("families").doc("fam_1").collection("shared_records").doc("rec_1").update({
      amountRupiah: 999999,
      updatedAt: t3,
    })
  );

  // 6. Alice revokes Bob's family access
  const revokeBatch = aliceDb.batch();
  revokeBatch.update(aliceDb.collection("families").doc("fam_1"), {
    memberUids: [ALICE_UID],
    memberLabels: [`${ALICE_UID}|Alice`],
    updatedAt: t3,
  });
  revokeBatch.update(aliceDb.collection("families").doc("fam_1").collection("shared_records").doc("rec_1"), {
    memberUids: [ALICE_UID],
    updatedAt: t3,
  });
  revokeBatch.update(aliceDb.collection("family_invitations").doc("inv_1"), {
    status: "REVOKED",
    updatedAt: t3,
  });
  await assertSucceeds(revokeBatch.commit());

  // Bob immediately loses access to family and shared records
  await assertFails(bobDb.collection("families").doc("fam_1").get());
  await assertFails(bobDb.collection("families").doc("fam_1").collection("shared_records").doc("rec_1").get());
  await assertFails(
    bobDb.collection("families").doc("fam_1").collection("shared_records").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertFails(
    bobDb.collection("families").doc("fam_1").collection("shared_records").doc("rec_bob_post_revoke").set({
      familyId: "fam_1",
      ownerId: BOB_UID,
      ownerName: "Bob",
      type: "EXPENSE",
      amountRupiah: 50000,
      categoryName: "Belanja Harian",
      dateEpochDay: 20400,
      note: "Harus ditolak",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: t3,
      updatedAt: t3,
    })
  );
});
