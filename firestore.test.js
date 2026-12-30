const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const HOST_UID = "host_alice";
const GUEST_UID = "guest_bob";
const THIRD_UID = "guest_carol";
const ROOM_CODE = "ASD742";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validRoomPayload(overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    roomCode: ROOM_CODE,
    roomName: "Late Night Vibes",
    hostUid: HOST_UID,
    hostName: "Alice",
    memberUids: [HOST_UID],
    currentTrackTitle: "Midnight Drive",
    currentTrackArtist: "ASD Audio",
    currentTrackUrl: "https://example.com/audio.mp3",
    playing: true,
    positionMs: 12000,
    trackChangedAtMs: Date.now() - 2000,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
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

test("Unauthenticated users cannot read, list, create, or delete rooms", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("rooms").doc(ROOM_CODE).get());
  await assertFails(unauthDb.collection("rooms").where("memberUids", "array-contains", HOST_UID).get());
  await assertFails(unauthDb.collection("rooms").doc(ROOM_CODE).set(validRoomPayload()));
});

test("Host can create a valid room and query their joined rooms", async () => {
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  await assertSucceeds(hostDb.collection("rooms").doc(ROOM_CODE).set(validRoomPayload()));

  // Matches Kotlin query: db.collection("rooms").whereArrayContains("memberUids", uid)
  await assertSucceeds(
    hostDb.collection("rooms").where("memberUids", "array-contains", HOST_UID).get()
  );

  // Unfiltered list query MUST fail
  await assertFails(hostDb.collection("rooms").get());
});

test("Reject invalid room ID, extra @DocumentId id field, future timestamp, and host spoofing", async () => {
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();

  // Bad room code format (lowercase / short)
  await assertFails(hostDb.collection("rooms").doc("asd1").set(validRoomPayload({ roomCode: "asd1" })));

  // Mismatched roomCode vs document ID
  await assertFails(hostDb.collection("rooms").doc(ROOM_CODE).set(validRoomPayload({ roomCode: "ZZZ999" })));

  // Extra id field forbidden when using @DocumentId
  await assertFails(hostDb.collection("rooms").doc(ROOM_CODE).set(validRoomPayload({ id: ROOM_CODE })));

  // Ghost field forbidden
  await assertFails(hostDb.collection("rooms").doc(ROOM_CODE).set(validRoomPayload({ isAdmin: true })));

  // Spoofed hostUid
  await assertFails(hostDb.collection("rooms").doc(ROOM_CODE).set(validRoomPayload({ hostUid: GUEST_UID })));

  // Future timestamp rejected
  await assertFails(
    hostDb.collection("rooms").doc(ROOM_CODE).set(validRoomPayload({ createdAt: new Date(Date.now() + 60000) }))
  );

  // Non-http(s) URL rejected
  await assertFails(
    hostDb.collection("rooms").doc(ROOM_CODE).set(validRoomPayload({ currentTrackUrl: "javascript:alert(1)" }))
  );
});

test("Guest can fetch room by code, join room, and leave room without modifying playback or host", async () => {
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const guestDb = testEnv.authenticatedContext(GUEST_UID).firestore();
  const thirdDb = testEnv.authenticatedContext(THIRD_UID).firestore();

  await assertSucceeds(hostDb.collection("rooms").doc(ROOM_CODE).set(validRoomPayload()));

  // Guest gets room by code
  await assertSucceeds(guestDb.collection("rooms").doc(ROOM_CODE).get());

  // Guest joins room
  await assertSucceeds(
    guestDb.collection("rooms").doc(ROOM_CODE).update({
      memberUids: [HOST_UID, GUEST_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Guest cannot hijack playback controls
  await assertFails(
    guestDb.collection("rooms").doc(ROOM_CODE).update({
      playing: false,
      currentTrackTitle: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Guest cannot kick the host when leaving
  await assertFails(
    guestDb.collection("rooms").doc(ROOM_CODE).update({
      memberUids: [],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Third user cannot remove guest while joining
  await assertFails(
    thirdDb.collection("rooms").doc(ROOM_CODE).update({
      memberUids: [HOST_UID, THIRD_UID],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Guest cannot delete the room
  await assertFails(guestDb.collection("rooms").doc(ROOM_CODE).delete());

  // Guest leaves room cleanly
  await assertSucceeds(
    guestDb.collection("rooms").doc(ROOM_CODE).update({
      memberUids: [HOST_UID],
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Host can update playback state, rename room, and delete room; immutable fields locked", async () => {
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  await assertSucceeds(hostDb.collection("rooms").doc(ROOM_CODE).set(validRoomPayload()));

  // Host updates playback state
  await assertSucceeds(
    hostDb.collection("rooms").doc(ROOM_CODE).update({
      currentTrackTitle: "Sunrise Echo",
      currentTrackArtist: "DJ Sky",
      currentTrackUrl: "",
      playing: false,
      positionMs: 45000,
      trackChangedAtMs: Date.now() - 500,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Host renames room
  await assertSucceeds(
    hostDb.collection("rooms").doc(ROOM_CODE).update({
      roomName: "Morning Chill",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Host cannot mutate createdAt
  await assertFails(
    hostDb.collection("rooms").doc(ROOM_CODE).update({
      createdAt: new Date(Date.now() - 300),
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Host cannot mutate hostUid
  await assertFails(
    hostDb.collection("rooms").doc(ROOM_CODE).update({
      hostUid: GUEST_UID,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Host deletes room
  await assertSucceeds(hostDb.collection("rooms").doc(ROOM_CODE).delete());
});
