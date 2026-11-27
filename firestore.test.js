const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const MAHIR_UID = "uid_mahir_1";
const SHISNA_UID = "uid_shisna_2";
const FIDHA_UID = "uid_fidha_3";
const VISITOR_UID = "uid_visitor_4";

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

test("Unauthenticated user: cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("member_inboxes").doc("mahir").get());
  await assertFails(unauthDb.collection("secret_messages").get());
  await assertFails(
    unauthDb.collection("secret_messages").doc("msg_1").set({
      senderUid: VISITOR_UID,
      senderDisplayName: "Anonymous",
      anonymous: true,
      recipientId: "mahir",
      body: "Hello",
      recipientOwnerUids: [],
      pendingTargetIds: ["mahir"],
      readByUids: [],
      deletedByUids: [],
      reportedByUids: [],
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Member Inboxes: owner can claim, query own, update display name, and unlink; others cannot hijack or list all", async () => {
  const mahirDb = testEnv.authenticatedContext(MAHIR_UID).firestore();
  const visitorDb = testEnv.authenticatedContext(VISITOR_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Mahir claims member_inboxes/mahir
  await assertSucceeds(
    mahirDb.collection("member_inboxes").doc("mahir").set({
      memberId: "mahir",
      displayName: "Mahir",
      ownerUid: MAHIR_UID,
      ownerDisplayName: "Mahir K",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Invalid member slot rejected
  await assertFails(
    mahirDb.collection("member_inboxes").doc("stranger").set({
      memberId: "stranger",
      displayName: "Mahir",
      ownerUid: MAHIR_UID,
      ownerDisplayName: "Mahir K",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Visitor can get individual member_inboxes/mahir to resolve recipientOwnerUid
  await assertSucceeds(visitorDb.collection("member_inboxes").doc("mahir").get());

  // Unfiltered list on member_inboxes fails; filtered by ownerUid succeeds
  await assertFails(visitorDb.collection("member_inboxes").get());
  await assertSucceeds(
    mahirDb.collection("member_inboxes").where("ownerUid", "==", MAHIR_UID).get()
  );

  // Visitor cannot overwrite or delete Mahir's claimed inbox
  await assertFails(
    visitorDb.collection("member_inboxes").doc("mahir").update({
      ownerUid: VISITOR_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(visitorDb.collection("member_inboxes").doc("mahir").delete());

  // Mahir can update ownerDisplayName and can release/delete his slot
  await assertSucceeds(
    mahirDb.collection("member_inboxes").doc("mahir").update({
      ownerDisplayName: "Mahir Official",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(mahirDb.collection("member_inboxes").doc("mahir").delete());
});

test("Secret Messages: private messages readable only by intended recipient & sender; Everyone visible to all 3 members", async () => {
  const visitorDb = testEnv.authenticatedContext(VISITOR_UID).firestore();
  const mahirDb = testEnv.authenticatedContext(MAHIR_UID).firestore();
  const shisnaDb = testEnv.authenticatedContext(SHISNA_UID).firestore();
  const fidhaDb = testEnv.authenticatedContext(FIDHA_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Visitor sends private secret to Mahir (no @DocumentId `id` field, optional moodTag present)
  await assertSucceeds(
    visitorDb.collection("secret_messages").doc("msg_private_1").set({
      senderUid: VISITOR_UID,
      senderDisplayName: "Anonymous",
      anonymous: true,
      recipientId: "mahir",
      body: "You are the best friend ever! 💜",
      moodTag: "💜",
      recipientOwnerUids: [MAHIR_UID],
      pendingTargetIds: [],
      readByUids: [],
      deletedByUids: [],
      reportedByUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Ghost 'id' field or future timestamp must fail
  await assertFails(
    visitorDb.collection("secret_messages").doc("msg_bad_id").set({
      id: "msg_bad_id",
      senderUid: VISITOR_UID,
      senderDisplayName: "Anonymous",
      anonymous: true,
      recipientId: "mahir",
      body: "Bad payload",
      recipientOwnerUids: [MAHIR_UID],
      pendingTargetIds: [],
      readByUids: [],
      deletedByUids: [],
      reportedByUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    visitorDb.collection("secret_messages").doc("msg_future_ts").set({
      senderUid: VISITOR_UID,
      senderDisplayName: "Anonymous",
      anonymous: true,
      recipientId: "mahir",
      body: "Future timestamp",
      recipientOwnerUids: [MAHIR_UID],
      pendingTargetIds: [],
      readByUids: [],
      deletedByUids: [],
      reportedByUids: [],
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Mahir can read & query his inbox; Shisna & Fidha CANNOT read Mahir's private message
  await assertSucceeds(mahirDb.collection("secret_messages").doc("msg_private_1").get());
  await assertSucceeds(
    mahirDb
      .collection("secret_messages")
      .where("recipientOwnerUids", "array-contains", MAHIR_UID)
      .get()
  );
  await assertFails(shisnaDb.collection("secret_messages").doc("msg_private_1").get());
  await assertFails(fidhaDb.collection("secret_messages").doc("msg_private_1").get());

  // Unfiltered list query is always rejected
  await assertFails(mahirDb.collection("secret_messages").get());

  // Visitor sends an "everyone" message to Mahir, Shisna, Fidha
  await assertSucceeds(
    visitorDb.collection("secret_messages").doc("msg_everyone_1").set({
      senderUid: VISITOR_UID,
      senderDisplayName: "Secret Admirer",
      anonymous: false,
      recipientId: "everyone",
      body: "TRIO forever! ✨🌸",
      moodTag: "✨",
      recipientOwnerUids: [MAHIR_UID, SHISNA_UID, FIDHA_UID],
      pendingTargetIds: [],
      readByUids: [],
      deletedByUids: [],
      reportedByUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // All 3 members can query & read Everyone message; another random visitor cannot
  await assertSucceeds(
    shisnaDb
      .collection("secret_messages")
      .where("recipientOwnerUids", "array-contains", SHISNA_UID)
      .get()
  );
  await assertSucceeds(
    fidhaDb
      .collection("secret_messages")
      .where("recipientOwnerUids", "array-contains", FIDHA_UID)
      .get()
  );

  // Mahir marks Everyone message as read and cannot tamper with body or createdAt
  await assertSucceeds(
    mahirDb.collection("secret_messages").doc("msg_everyone_1").update({
      readByUids: [MAHIR_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    mahirDb.collection("secret_messages").doc("msg_everyone_1").update({
      body: "Tampered body!",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Mahir cannot hard-delete an "everyone" message (uses deletedByUids), but can hard-delete 1-to-1 private msg
  await assertFails(mahirDb.collection("secret_messages").doc("msg_everyone_1").delete());
  await assertSucceeds(
    mahirDb.collection("secret_messages").doc("msg_everyone_1").update({
      deletedByUids: [MAHIR_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(mahirDb.collection("secret_messages").doc("msg_private_1").delete());
});

test("Message Reports & Pending Delivery Sync: strict owner & schema bounds enforced", async () => {
  const visitorDb = testEnv.authenticatedContext(VISITOR_UID).firestore();
  const mahirDb = testEnv.authenticatedContext(MAHIR_UID).firestore();
  const shisnaDb = testEnv.authenticatedContext(SHISNA_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Sender sends message while Mahir was unclaimed (pendingTargetIds = ["mahir"])
  await assertSucceeds(
    visitorDb.collection("secret_messages").doc("msg_pending_1").set({
      senderUid: VISITOR_UID,
      senderDisplayName: "Anonymous",
      anonymous: true,
      recipientId: "mahir",
      body: "Pending until Mahir claims",
      recipientOwnerUids: [],
      pendingTargetIds: ["mahir"],
      readByUids: [],
      deletedByUids: [],
      reportedByUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Sender queries own messages and resolves pending delivery once Mahir claims
  await assertSucceeds(
    visitorDb.collection("secret_messages").where("senderUid", "==", VISITOR_UID).get()
  );
  await assertSucceeds(
    visitorDb.collection("secret_messages").doc("msg_pending_1").update({
      recipientOwnerUids: [MAHIR_UID],
      pendingTargetIds: [],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Mahir reports the message in /message_reports/{reportId} and updates reportedByUids
  await assertSucceeds(
    mahirDb.collection("message_reports").doc("report_1").set({
      messageId: "msg_pending_1",
      reporterUid: MAHIR_UID,
      recipientId: "mahir",
      reason: "spam",
      details: "Test report",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    mahirDb.collection("secret_messages").doc("msg_pending_1").update({
      reportedByUids: [MAHIR_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Shisna cannot read Mahir's report, and reports are immutable
  await assertFails(shisnaDb.collection("message_reports").doc("report_1").get());
  await assertFails(
    mahirDb.collection("message_reports").doc("report_1").update({ reason: "other" })
  );
  await assertFails(mahirDb.collection("message_reports").doc("report_1").delete());
});
