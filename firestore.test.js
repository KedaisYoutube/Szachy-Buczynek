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
const ADMIN_UID = "admin_kedais";
const ADMIN_EMAIL = "kedais591@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const INITIAL_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";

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

function makeUserPayload(uid, nickname, now = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    nickname,
    avatarKey: "KNIGHT",
    elo: 1000,
    bulletElo: 1000,
    blitzElo: 1000,
    rapidElo: 1000,
    rank: "NONE",
    isRankManual: false,
    wins: 0,
    losses: 0,
    draws: 0,
    boardTheme: "WALNUT",
    pieceStyle: "CLASSIC",
    banned: false,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").get());
  await assertFails(unauthDb.collection("matches").where("status", "==", "WAITING").get());
  await assertFails(unauthDb.collection("tournaments").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "Alice"))
  );
});

test("Users: valid initial profile creation at 1000 Elo & NONE rank succeeds; self-spoofing fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "Alicja"))
  );

  // Cannot create profile with inflated Elo or GM rank
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set({
      ...makeUserPayload(BOB_UID, "Hacker"),
      elo: 1800,
      rank: "GM",
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID + "_2").set({
      ...makeUserPayload(ALICE_UID + "_2", "Fake"),
      userId: ALICE_UID, // mismatch
    })
  );

  // Owner can update nickname, avatar, and board/piece customization
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      nickname: "ArcymistrzAlicja",
      avatarKey: "CROWN",
      boardTheme: "OBSIDIAN",
      pieceStyle: "ROYAL_GOLD",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner CANNOT self-modify Elo, rank, or add ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      elo: 1750,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      rank: "GM",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      nickname: "Alicja2",
      ghostField: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Admin Dev Console: verified kedais591@gmail.com can edit Elo/ranks & log IRL; unverified email fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "Alicja"))
  );

  // Spoofed unverified email must fail
  const spoofAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(
    spoofAdminDb.collection("users").doc(ALICE_UID).update({
      elo: 1500,
      rank: "IM",
      isRankManual: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Verified admin succeeds
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      elo: 1320,
      rank: "GM",
      isRankManual: true,
      wins: 10,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  await assertSucceeds(
    adminDb.collection("irl_logs").doc("log_1").set({
      type: "RANK_EDIT",
      actorId: ADMIN_UID,
      actorName: "Admin",
      targetId: ALICE_UID,
      targetName: "Alicja",
      delta: 320,
      note: "Ranga GM nadana w konsoli",
      createdAt: new Date(Date.now() - 300),
    })
  );

  // Non-admin cannot write irl_logs
  await assertFails(
    aliceDb.collection("irl_logs").doc("log_2").set({
      type: "ELO_EDIT",
      actorId: ALICE_UID,
      actorName: "Alicja",
      targetId: ALICE_UID,
      targetName: "Alicja",
      delta: 500,
      note: "Hack",
      createdAt: new Date(Date.now() - 300),
    })
  );

  // Filtered Kotlin queries succeed; unfiltered list queries fail
  await assertSucceeds(
    aliceDb.collection("users").where("elo", ">=", 0).orderBy("elo", "desc").get()
  );
  await assertFails(aliceDb.collection("users").get());
  await assertSucceeds(
    adminDb.collection("irl_logs").where("createdAt", ">", new Date(0)).orderBy("createdAt", "desc").limit(50).get()
  );
  await assertFails(adminDb.collection("irl_logs").get());
});

test("Online Matches & Atomic Elo Settlement (+9/-6/0 and auto-rank CM at 1200)", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      ...makeUserPayload(ALICE_UID, "Alicja", now),
      elo: 1195, // 1195 + 9 = 1204 -> auto-rank CM!
    });
    await db.collection("users").doc(BOB_UID).set({
      ...makeUserPayload(BOB_UID, "Bartek", now),
      elo: 1000, // 1000 - 6 = 994 -> NONE
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // Alice creates a WAITING match as White
  await assertSucceeds(
    aliceDb.collection("matches").doc("match_1").set({
      inviteCode: "SZ4K92",
      createdBy: ALICE_UID,
      whiteId: ALICE_UID,
      blackId: "",
      whiteName: "Alicja",
      blackName: "Oczekiwanie...",
      whiteElo: 1195,
      blackElo: 1000,
      whiteRank: "NONE",
      blackRank: "NONE",
      participantUids: [ALICE_UID],
      status: "WAITING",
      fen: INITIAL_FEN,
      turn: "w",
      moves: [],
      lastMove: "",
      timeControlMinutes: 5,
      whiteTimeMs: 300000,
      blackTimeMs: 300000,
      result: "NONE",
      resultReason: "NONE",
      eloApplied: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob lists waiting matches
  await assertSucceeds(bobDb.collection("matches").where("status", "==", "WAITING").get());

  // Bob joins match_1
  await assertSucceeds(
    bobDb.collection("matches").doc("match_1").update({
      blackId: BOB_UID,
      blackName: "Bartek",
      blackElo: 1000,
      blackRank: "NONE",
      participantUids: [ALICE_UID, BOB_UID],
      status: "ACTIVE",
      lastMoveAt: new Date(Date.now() - 2000),
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Charlie (non-participant) cannot make moves
  await assertFails(
    charlieDb.collection("matches").doc("match_1").update({
      turn: "b",
      moves: ["e4"],
      lastMove: "e2e4",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice delivers checkmate and atomically settles Elo (+9 -> 1204 CM, -6 -> 994 NONE) in a batch
  const settleTime = new Date(Date.now() - 500);
  const batch = aliceDb.batch();
  batch.update(aliceDb.collection("matches").doc("match_1"), {
    fen: "rnb1kbnr/pppp1ppp/8/4p3/6Pq/5P2/PPPPP2P/RNBQKBNR w KQkq - 1 3",
    turn: "b",
    moves: ["e4", "e5", "Qh5#"],
    lastMove: "d1h5",
    status: "FINISHED",
    result: "WHITE_WIN",
    resultReason: "CHECKMATE",
    eloApplied: true,
    updatedAt: settleTime,
  });
  batch.update(aliceDb.collection("users").doc(ALICE_UID), {
    elo: 1204,
    blitzElo: 1009,
    rank: "CM",
    wins: 1,
    losses: 0,
    draws: 0,
    lastMatchId: "match_1",
    updatedAt: settleTime,
  });
  batch.update(aliceDb.collection("users").doc(BOB_UID), {
    elo: 994,
    blitzElo: 994,
    rank: "NONE",
    wins: 0,
    losses: 1,
    draws: 0,
    lastMatchId: "match_1",
    updatedAt: settleTime,
  });
  await assertSucceeds(batch.commit());

  // Re-settling the same match again must fail (terminal lock)
  const replayBatch = aliceDb.batch();
  replayBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    elo: 1213,
    rank: "CM",
    wins: 2,
    losses: 0,
    draws: 0,
    lastMatchId: "match_1",
    updatedAt: new Date(Date.now() - 200),
  });
  await assertFails(replayBatch.commit());
});

test("Tournaments: admin-only creation, join, start, query standings & pairings", async () => {
  const now = new Date(Date.now() - 3000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Regular player CANNOT create a tournament
  await assertFails(
    aliceDb.collection("tournaments").doc("tour_unauth").set({
      name: "Nielegalny Turniej",
      code: "TR0000",
      creatorId: ALICE_UID,
      creatorName: "Alicja",
      format: "ROUND_ROBIN",
      timeControlMinutes: 5,
      maxPlayers: 8,
      status: "REGISTRATION",
      currentRound: 0,
      totalRounds: 0,
      participantUids: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin CAN create a tournament
  const createBatch = adminDb.batch();
  createBatch.set(adminDb.collection("tournaments").doc("tour_1"), {
    name: "Turniej Piątkowy",
    code: "TR84KP",
    creatorId: ADMIN_UID,
    creatorName: "Admin",
    format: "ROUND_ROBIN",
    timeControlMinutes: 5,
    maxPlayers: 8,
    status: "REGISTRATION",
    currentRound: 0,
    totalRounds: 0,
    participantUids: [ADMIN_UID],
    createdAt: now,
    updatedAt: now,
  });
  createBatch.set(
    adminDb.collection("tournaments").doc("tour_1").collection("standings").doc(ADMIN_UID),
    {
      tournamentId: "tour_1",
      userId: ADMIN_UID,
      nickname: "Admin",
      avatarKey: "CROWN",
      eloSnapshot: 1500,
      rankSnapshot: "IM",
      pointsHalf: 0,
      wins: 0,
      draws: 0,
      losses: 0,
      eliminated: false,
      createdAt: now,
      updatedAt: now,
    }
  );
  await assertSucceeds(createBatch.commit());

  // Bob joins tournament
  const joinBatch = bobDb.batch();
  joinBatch.update(bobDb.collection("tournaments").doc("tour_1"), {
    participantUids: [ADMIN_UID, BOB_UID],
    updatedAt: new Date(Date.now() - 2000),
  });
  joinBatch.set(
    bobDb.collection("tournaments").doc("tour_1").collection("standings").doc(BOB_UID),
    {
      tournamentId: "tour_1",
      userId: BOB_UID,
      nickname: "Bartek",
      avatarKey: "ROOK",
      eloSnapshot: 1000,
      rankSnapshot: "NONE",
      pointsHalf: 0,
      wins: 0,
      draws: 0,
      losses: 0,
      eliminated: false,
      createdAt: new Date(Date.now() - 2000),
      updatedAt: new Date(Date.now() - 2000),
    }
  );
  await assertSucceeds(joinBatch.commit());

  // Filtered queries matching Kotlin repository
  await assertSucceeds(
    aliceDb.collection("tournaments").where("maxPlayers", ">=", 2).get()
  );
  await assertSucceeds(
    aliceDb.collection("tournaments").where("code", "==", "TR84KP").limit(1).get()
  );
  await assertFails(aliceDb.collection("tournaments").get());
  await assertSucceeds(
    aliceDb.collection("tournaments").doc("tour_1").collection("standings")
      .where("tournamentId", "==", "tour_1").get()
  );
  await assertSucceeds(
    aliceDb.collection("tournaments").doc("tour_1").collection("pairings")
      .where("tournamentId", "==", "tour_1").get()
  );

  // Unfiltered subcollection list fails
  await assertFails(
    aliceDb.collection("tournaments").doc("tour_1").collection("standings").get()
  );

  // Admin starts tournament + creates pairing
  const startBatch = adminDb.batch();
  startBatch.update(adminDb.collection("tournaments").doc("tour_1"), {
    status: "ACTIVE",
    currentRound: 1,
    totalRounds: 1,
    updatedAt: new Date(Date.now() - 1000),
  });
  startBatch.set(
    adminDb.collection("tournaments").doc("tour_1").collection("pairings").doc("pair_1"),
    {
      tournamentId: "tour_1",
      round: 1,
      whiteId: ADMIN_UID,
      whiteName: "Admin",
      blackId: BOB_UID,
      blackName: "Bartek",
      status: "PENDING",
      result: "NONE",
      participantUids: [ADMIN_UID, BOB_UID],
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    }
  );
  await assertSucceeds(startBatch.commit());
});

test("Admin Moderation: grant/revoke co-admin, ban enforcement, nick moderation, stats reset, legacy profile compat", async () => {
  const now = new Date(Date.now() - 3000);
  // Seed a legacy user WITHOUT banned field & Bob with banned: false
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      nickname: "LegacyAlicja",
      avatarKey: "KNIGHT",
      elo: 1100,
      rank: "NONE",
      isRankManual: false,
      wins: 2,
      losses: 1,
      draws: 0,
      boardTheme: "WALNUT",
      pieceStyle: "CLASSIC",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(BOB_UID).set(makeUserPayload(BOB_UID, "Bartek", now));
  });

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Legacy user without banned field can still update her nickname
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      nickname: "Alicja2",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Admin grants co-admin to Bob, lists admins, then Bob creates a tournament & revokes not allowed for non-admin
  await assertSucceeds(
    adminDb.collection("admins").doc(BOB_UID).set({
      userId: BOB_UID,
      grantedBy: ADMIN_UID,
      createdAt: new Date(Date.now() - 1500),
    })
  );
  await assertSucceeds(
    adminDb.collection("admins").where("createdAt", ">", new Date(0)).get()
  );

  // Admin bans Alice + resets stats + edits nickname
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      banned: true,
      banReason: "Naruszenie zasad klubu",
      nickname: "Zbanowana",
      elo: 1000,
      rank: "NONE",
      isRankManual: false,
      wins: 0,
      losses: 0,
      draws: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Banned Alice cannot update profile or create a match
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      nickname: "Próba",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("matches").doc("match_banned").set({
      inviteCode: "SZ9999",
      createdBy: ALICE_UID,
      whiteId: ALICE_UID,
      blackId: "",
      whiteName: "Zbanowana",
      blackName: "Oczekiwanie...",
      whiteElo: 1000,
      blackElo: 1000,
      whiteRank: "NONE",
      blackRank: "NONE",
      participantUids: [ALICE_UID],
      status: "WAITING",
      fen: INITIAL_FEN,
      turn: "w",
      moves: [],
      lastMove: "",
      timeControlMinutes: 5,
      whiteTimeMs: 300000,
      blackTimeMs: 300000,
      result: "NONE",
      resultReason: "NONE",
      eloApplied: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin revokes co-admin from Bob
  await assertSucceeds(adminDb.collection("admins").doc(BOB_UID).delete());
  await assertFails(bobDb.collection("admins").where("createdAt", ">", new Date(0)).get());
});

test("New Piece Skins, Puzzles Counter, Direct 1v1 Challenges, and Match Chat", async () => {
  const now = new Date(Date.now() - 3000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "Alicja", now));
    await db.collection("users").doc(BOB_UID).set(makeUserPayload(BOB_UID, "Bartek", now));
    await db.collection("users").doc(CHARLIE_UID).set(makeUserPayload(CHARLIE_UID, "Karol", now));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // New piece skin + puzzle increment (+1 allowed, +5 rejected)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      pieceStyle: "EMERALD_JADE",
      puzzlesSolved: 1,
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      puzzlesSolved: 10,
      updatedAt: new Date(Date.now() - 1900),
    })
  );

  // Alice directly challenges Bob with 5+3 increment
  await assertSucceeds(
    aliceDb.collection("matches").doc("challenge_1").set({
      inviteCode: "CH1234",
      createdBy: ALICE_UID,
      whiteId: ALICE_UID,
      blackId: "",
      whiteName: "Alicja",
      blackName: "Wyzwany: Bartek",
      whiteElo: 1000,
      blackElo: 1000,
      whiteRank: "NONE",
      blackRank: "NONE",
      participantUids: [ALICE_UID],
      status: "WAITING",
      fen: INITIAL_FEN,
      turn: "w",
      moves: [],
      lastMove: "",
      timeControlMinutes: 5,
      incrementSeconds: 3,
      whiteTimeMs: 300000,
      blackTimeMs: 300000,
      challengedUid: BOB_UID,
      challengedName: "Bartek",
      result: "NONE",
      resultReason: "NONE",
      eloApplied: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Charlie cannot hijack Bob's direct challenge
  await assertFails(
    charlieDb.collection("matches").doc("challenge_1").update({
      blackId: CHARLIE_UID,
      blackName: "Karol",
      blackElo: 1000,
      blackRank: "NONE",
      participantUids: [ALICE_UID, CHARLIE_UID],
      status: "ACTIVE",
      lastMoveAt: new Date(Date.now() - 1500),
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Bob accepts the challenge
  await assertSucceeds(
    bobDb.collection("matches").doc("challenge_1").update({
      blackId: BOB_UID,
      blackName: "Bartek",
      blackElo: 1000,
      blackRank: "NONE",
      participantUids: [ALICE_UID, BOB_UID],
      status: "ACTIVE",
      lastMoveAt: new Date(Date.now() - 1400),
      updatedAt: new Date(Date.now() - 1400),
    })
  );

  // Match chat: participants can post & read; Charlie (non-participant) cannot
  await assertSucceeds(
    aliceDb.collection("matches").doc("challenge_1").collection("chat").doc("msg_1").set({
      matchId: "challenge_1",
      senderId: ALICE_UID,
      senderName: "Alicja",
      text: "Powodzenia!",
      participantUids: [ALICE_UID, BOB_UID],
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("matches").doc("challenge_1").collection("chat")
      .where("participantUids", "array-contains", BOB_UID)
      .get()
  );
  await assertFails(
    charlieDb.collection("matches").doc("challenge_1").collection("chat").doc("msg_2").set({
      matchId: "challenge_1",
      senderId: CHARLIE_UID,
      senderName: "Karol",
      text: "Spam",
      participantUids: [ALICE_UID, BOB_UID],
      createdAt: new Date(Date.now() - 900),
    })
  );
  await assertFails(
    charlieDb.collection("matches").doc("challenge_1").collection("chat")
      .where("participantUids", "array-contains", BOB_UID)
      .get()
  );
});

test("Separate Bullet (1m), Blitz (3m), Rapid (10m) Elo & CBURNETT_INK / NEO_SATIN skins", async () => {
  const now = new Date(Date.now() - 5000);
  // Seed legacy Alice WITHOUT bulletElo/blitzElo/rapidElo fields and modern Bob
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      nickname: "Alicja",
      avatarKey: "KNIGHT",
      elo: 1000,
      rank: "NONE",
      isRankManual: false,
      wins: 0,
      losses: 0,
      draws: 0,
      boardTheme: "WALNUT",
      pieceStyle: "CLASSIC",
      banned: false,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(BOB_UID).set(makeUserPayload(BOB_UID, "Bartek", now));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // New photo-inspired skins + board theme allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      pieceStyle: "CBURNETT_INK",
      boardTheme: "CLASSIC_WOOD",
      updatedAt: new Date(Date.now() - 4000),
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).update({
      pieceStyle: "NEO_SATIN",
      updatedAt: new Date(Date.now() - 4000),
    })
  );

  // Alice creates a BULLET (1 min) match directly active against Bob or waiting -> Bob joins
  await assertSucceeds(
    aliceDb.collection("matches").doc("bullet_1").set({
      inviteCode: "BLT101",
      createdBy: ALICE_UID,
      whiteId: ALICE_UID,
      blackId: "",
      whiteName: "Alicja",
      blackName: "Oczekiwanie...",
      whiteElo: 1000,
      blackElo: 1000,
      whiteRank: "NONE",
      blackRank: "NONE",
      participantUids: [ALICE_UID],
      status: "WAITING",
      fen: INITIAL_FEN,
      turn: "w",
      moves: [],
      lastMove: "",
      timeCategory: "BULLET",
      timeControlMinutes: 1,
      incrementSeconds: 0,
      whiteTimeMs: 60000,
      blackTimeMs: 60000,
      result: "NONE",
      resultReason: "NONE",
      eloApplied: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("matches").doc("bullet_1").update({
      blackId: BOB_UID,
      blackName: "Bartek",
      blackElo: 1000,
      blackRank: "NONE",
      participantUids: [ALICE_UID, BOB_UID],
      status: "ACTIVE",
      lastMoveAt: new Date(Date.now() - 2000),
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Cheating by modifying rapidElo during a BULLET match fails!
  const cheatBatch = aliceDb.batch();
  cheatBatch.update(aliceDb.collection("matches").doc("bullet_1"), {
    status: "FINISHED",
    result: "WHITE_WIN",
    resultReason: "RESIGN",
    eloApplied: true,
    updatedAt: new Date(Date.now() - 1000),
  });
  cheatBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    elo: 1009,
    rapidElo: 1009,
    rank: "NONE",
    wins: 1,
    losses: 0,
    draws: 0,
    lastMatchId: "bullet_1",
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertFails(cheatBatch.commit());

  // Proper BULLET settlement: only bulletElo + elo change (+9/-6), blitzElo/rapidElo untouched!
  const bulletBatch = aliceDb.batch();
  bulletBatch.update(aliceDb.collection("matches").doc("bullet_1"), {
    status: "FINISHED",
    result: "WHITE_WIN",
    resultReason: "RESIGN",
    eloApplied: true,
    updatedAt: new Date(Date.now() - 900),
  });
  bulletBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    elo: 1009,
    bulletElo: 1009,
    rank: "NONE",
    wins: 1,
    losses: 0,
    draws: 0,
    lastMatchId: "bullet_1",
    updatedAt: new Date(Date.now() - 900),
  });
  bulletBatch.update(aliceDb.collection("users").doc(BOB_UID), {
    elo: 994,
    bulletElo: 994,
    rank: "NONE",
    wins: 0,
    losses: 1,
    draws: 0,
    lastMatchId: "bullet_1",
    updatedAt: new Date(Date.now() - 900),
  });
  await assertSucceeds(bulletBatch.commit());

  // RAPID (10 min) match settles rapidElo without touching bulletElo or blitzElo
  await assertSucceeds(
    bobDb.collection("matches").doc("rapid_1").set({
      inviteCode: "RPD202",
      createdBy: BOB_UID,
      whiteId: BOB_UID,
      blackId: ALICE_UID,
      whiteName: "Bartek",
      blackName: "Alicja",
      whiteElo: 1000,
      blackElo: 1000,
      whiteRank: "NONE",
      blackRank: "NONE",
      participantUids: [BOB_UID, ALICE_UID],
      status: "ACTIVE",
      fen: INITIAL_FEN,
      turn: "w",
      moves: [],
      lastMove: "",
      timeCategory: "RAPID",
      timeControlMinutes: 10,
      incrementSeconds: 0,
      whiteTimeMs: 600000,
      blackTimeMs: 600000,
      result: "NONE",
      resultReason: "NONE",
      eloApplied: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  const rapidBatch = bobDb.batch();
  rapidBatch.update(bobDb.collection("matches").doc("rapid_1"), {
    status: "FINISHED",
    result: "WHITE_WIN",
    resultReason: "CHECKMATE",
    eloApplied: true,
    updatedAt: new Date(Date.now() - 500),
  });
  rapidBatch.update(bobDb.collection("users").doc(BOB_UID), {
    elo: 1003,
    rapidElo: 1009,
    rank: "NONE",
    wins: 1,
    losses: 1,
    draws: 0,
    lastMatchId: "rapid_1",
    updatedAt: new Date(Date.now() - 500),
  });
  rapidBatch.update(bobDb.collection("users").doc(ALICE_UID), {
    elo: 1003,
    rapidElo: 994,
    rank: "NONE",
    wins: 1,
    losses: 1,
    draws: 0,
    lastMatchId: "rapid_1",
    updatedAt: new Date(Date.now() - 500),
  });
  await assertSucceeds(rapidBatch.commit());

  // Admin can edit category Elos
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      elo: 1200,
      bulletElo: 1250,
      blitzElo: 1180,
      rapidElo: 1210,
      rank: "CM",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});


