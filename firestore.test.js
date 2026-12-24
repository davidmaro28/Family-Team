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
const MALLORY_UID = "mallory_uid_789";
const HH_ID = "household_001";
const INVITE_CODE = "INVITE_TOKEN_1234";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function validHouseholdPayload(ownerUid) {
  const ts = new Date(Date.now() - 2000);
  return {
    name: "Casa de Marta y Alex",
    ownerUid,
    memberUids: [ownerUid],
    memberProfiles: {
      [ownerUid]: { uid: ownerUid, name: "Marta", photoInitial: "M", colorHex: "#2B6B62" },
    },
    inviteCode: INVITE_CODE,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write households or invites", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("households").doc(HH_ID).get());
  await assertFails(unauth.collection("households").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(unauth.collection("households").doc(HH_ID).set(validHouseholdPayload(ALICE_UID)));
  await assertFails(unauth.collection("householdInvites").doc(INVITE_CODE).get());
});

test("Private household isolation: non-members cannot read, list, or write", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const mallory = testEnv.authenticatedContext(MALLORY_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(alice.collection("households").doc(HH_ID).set(validHouseholdPayload(ALICE_UID)));
  await assertSucceeds(
    alice.collection("householdInvites").doc(INVITE_CODE).set({
      householdId: HH_ID,
      householdName: "Casa de Marta y Alex",
      createdByUid: ALICE_UID,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice can query her own households
  await assertSucceeds(alice.collection("households").where("memberUids", "array-contains", ALICE_UID).get());

  // Mallory cannot read household, cannot list invites, cannot list unfiltered households
  await assertFails(mallory.collection("households").doc(HH_ID).get());
  await assertFails(mallory.collection("households").get());
  await assertFails(mallory.collection("householdInvites").get());
  await assertFails(mallory.collection("households").doc(HH_ID).collection("tasks").get());

  // Mallory cannot join without valid invite token
  await assertFails(
    mallory.collection("households").doc(HH_ID).update({
      memberUids: [ALICE_UID, MALLORY_UID],
      [`memberProfiles.${MALLORY_UID}`]: { uid: MALLORY_UID, name: "Mallory", photoInitial: "M", colorHex: "#D47353" },
      pendingInviteCode: "WRONG_CODE_99999",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Invited member can look up exact invite token and join atomically", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(alice.collection("households").doc(HH_ID).set(validHouseholdPayload(ALICE_UID)));
  await assertSucceeds(
    alice.collection("householdInvites").doc(INVITE_CODE).set({
      householdId: HH_ID,
      householdName: "Casa de Marta y Alex",
      createdByUid: ALICE_UID,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob can GET by exact token, NOT LIST
  await assertSucceeds(bob.collection("householdInvites").doc(INVITE_CODE).get());
  await assertFails(bob.collection("householdInvites").get());

  // Bob joins with valid pendingInviteCode
  await assertSucceeds(
    bob.collection("households").doc(HH_ID).update({
      memberUids: [ALICE_UID, BOB_UID],
      [`memberProfiles.${BOB_UID}`]: { uid: BOB_UID, name: "Alex", photoInitial: "A", colorHex: "#D47353" },
      pendingInviteCode: INVITE_CODE,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Now Bob can read household and create chores/neutral logs/favor redemptions/kids
  await assertSucceeds(bob.collection("households").doc(HH_ID).get());
  await assertSucceeds(
    bob.collection("households").doc(HH_ID).collection("tasks").doc("task_cocina").set({
      name: "Limpiar cocina",
      category: "COCINA",
      iconName: "cleaning",
      pointsPerHour: 2.0,
      neutral: false,
      custom: false,
      archived: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bob.collection("households").doc(HH_ID).collection("taskLogs").doc("log_1").set({
      taskId: "task_cocina",
      taskName: "Limpiar cocina",
      category: "COCINA",
      memberUid: BOB_UID,
      dateKey: "2026-12-23",
      dayOfWeek: 3,
      minutes: 30,
      pointsPerHourSnapshot: 2.0,
      pointsAwarded: 1.0,
      neutral: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bob.collection("households").doc(HH_ID).collection("favorRedemptions").doc("fav_1").set({
      rewardId: "fav_dia_libre",
      rewardName: "Día libre completo",
      requesterUid: BOB_UID,
      providerUid: ALICE_UID,
      pointsCostSnapshot: 8.0,
      status: "PENDIENTE",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bob.collection("households").doc(HH_ID).collection("kids").doc("kid_1").set({
      name: "Noa",
      pronounLabel: "NINE",
      colorHex: "#D99B38",
      avatarIcon: "star",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Shadow fields and future timestamps are rejected by security rules", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const badTs = new Date(Date.now() + 120000);

  await assertFails(
    alice.collection("households").doc(HH_ID).set({
      ...validHouseholdPayload(ALICE_UID),
      createdAt: badTs,
    })
  );
  await assertFails(
    alice.collection("households").doc(HH_ID).set({
      ...validHouseholdPayload(ALICE_UID),
      id: HH_ID, // @DocumentId must never be written
    })
  );
  await assertFails(
    alice.collection("households").doc(HH_ID).set({
      ...validHouseholdPayload(ALICE_UID),
      isAdmin: true,
    })
  );
});

test("Members can customize categoryColors and non-members cannot", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const mallory = testEnv.authenticatedContext(MALLORY_UID).firestore();

  await assertSucceeds(alice.collection("households").doc(HH_ID).set(validHouseholdPayload(ALICE_UID)));

  await assertSucceeds(
    alice.collection("households").doc(HH_ID).update({
      categoryColors: {
        TRABAJO: "#6B7280",
        COCINA: "#2E7D6F",
      },
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    mallory.collection("households").doc(HH_ID).update({
      categoryColors: {
        TRABAJO: "#B56245",
      },
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Members can create and complete extraordinaryTasks; non-members are denied", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const mallory = testEnv.authenticatedContext(MALLORY_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(alice.collection("households").doc(HH_ID).set(validHouseholdPayload(ALICE_UID)));

  const extraRef = alice.collection("households").doc(HH_ID).collection("extraordinaryTasks").doc("extra_1");
  await assertSucceeds(
    extraRef.set({
      title: "Llevar el coche al taller",
      category: "COMPRAS_GESTION",
      estimatedMinutes: 90,
      pointsPerHour: 1.5,
      neutral: false,
      status: "PENDIENTE",
      createdByUid: ALICE_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Non-member cannot read or create
  await assertFails(mallory.collection("households").doc(HH_ID).collection("extraordinaryTasks").doc("extra_1").get());
  await assertFails(
    mallory.collection("households").doc(HH_ID).collection("extraordinaryTasks").doc("extra_bad").set({
      title: "Colarse",
      category: "LIMPIEZA",
      estimatedMinutes: 30,
      pointsPerHour: 1.0,
      neutral: false,
      status: "PENDIENTE",
      createdByUid: MALLORY_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Member marks as completed
  await assertSucceeds(
    extraRef.update({
      status: "COMPLETADA",
      completedByUid: ALICE_UID,
      completedLogId: "log_extra_1",
      completedAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Joining user cannot overwrite existing memberProfiles keys", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(alice.collection("households").doc(HH_ID).set(validHouseholdPayload(ALICE_UID)));
  await assertSucceeds(
    alice.collection("householdInvites").doc(INVITE_CODE).set({
      householdId: HH_ID,
      householdName: "Casa de Marta y Alex",
      createdByUid: ALICE_UID,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob attempts to join AND tamper with Alice's profile
  await assertFails(
    bob.collection("households").doc(HH_ID).update({
      memberUids: [ALICE_UID, BOB_UID],
      [`memberProfiles.${BOB_UID}`]: { uid: BOB_UID, name: "Bob", photoInitial: "B", colorHex: "#D47353" },
      [`memberProfiles.${ALICE_UID}`]: { uid: ALICE_UID, name: "Hacked", photoInitial: "H", colorHex: "#000000" },
      pendingInviteCode: INVITE_CODE,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Only recipient can respond to suggestions and only provider can accept favorRedemptions", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const mallory = testEnv.authenticatedContext(MALLORY_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(alice.collection("households").doc(HH_ID).set(validHouseholdPayload(ALICE_UID)));
  await assertSucceeds(
    alice.collection("householdInvites").doc(INVITE_CODE).set({
      householdId: HH_ID,
      householdName: "Casa de Marta y Alex",
      createdByUid: ALICE_UID,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bob.collection("households").doc(HH_ID).update({
      memberUids: [ALICE_UID, BOB_UID],
      [`memberProfiles.${BOB_UID}`]: { uid: BOB_UID, name: "Alex", photoInitial: "A", colorHex: "#D47353" },
      pendingInviteCode: INVITE_CODE,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    mallory.collection("households").doc(HH_ID).update({
      memberUids: [ALICE_UID, BOB_UID, MALLORY_UID],
      [`memberProfiles.${MALLORY_UID}`]: { uid: MALLORY_UID, name: "Otro", photoInitial: "O", colorHex: "#6B7280" },
      pendingInviteCode: INVITE_CODE,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice sends suggestion to Bob
  const sugRef = alice.collection("households").doc(HH_ID).collection("suggestions").doc("sug_1");
  await assertSucceeds(
    sugRef.set({
      taskName: "Fregar",
      fromUid: ALICE_UID,
      toUid: BOB_UID,
      reason: "Esta semana vas con menos carga",
      status: "PENDIENTE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice (sender) and Mallory (unrelated) cannot accept on Bob's behalf
  await assertFails(sugRef.update({ status: "ACEPTADA", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(
    mallory.collection("households").doc(HH_ID).collection("suggestions").doc("sug_1").update({
      status: "ACEPTADA",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Bob (recipient) can accept
  await assertSucceeds(
    bob.collection("households").doc(HH_ID).collection("suggestions").doc("sug_1").update({
      status: "ACEPTADA",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob requests a favor from Alice
  const favRefBob = bob.collection("households").doc(HH_ID).collection("favorRedemptions").doc("fav_role_1");
  await assertSucceeds(
    favRefBob.set({
      rewardId: "fav_dia_libre",
      rewardName: "Tarde libre",
      requesterUid: BOB_UID,
      providerUid: ALICE_UID,
      pointsCostSnapshot: 4.0,
      status: "PENDIENTE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob (requester) cannot self-accept; Mallory (unrelated) cannot accept or cancel
  await assertFails(favRefBob.update({ status: "ACEPTADO", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(
    mallory.collection("households").doc(HH_ID).collection("favorRedemptions").doc("fav_role_1").update({
      status: "CANCELADO",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice (provider) can accept
  await assertSucceeds(
    alice.collection("households").doc(HH_ID).collection("favorRedemptions").doc("fav_role_1").update({
      status: "ACEPTADO",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Once accepted, Bob (requester) can mark it as enjoyed
  await assertSucceeds(favRefBob.update({ status: "DISFRUTADO", updatedAt: new Date(Date.now() - 1000) }));
});



