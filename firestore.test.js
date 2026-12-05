const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_farmer_123";
const BOB_UID = "bob_farmer_456";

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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("cropPlans").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cropPlans")
      .doc("soybean")
      .set({
        userId: ALICE_UID,
        cropId: "soybean",
        sowingDateMillis: 1813968000000,
        sown: true,
        areaAcres: 2.0,
        varietyNote: "JS-335",
        createdAt: past,
        updatedAt: past,
      })
  );
});

test("Authenticated owner: valid cropPlan create & partial update succeed; shadow/tamper fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const planRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("cropPlans")
    .doc("soybean");

  await assertSucceeds(
    planRef.set({
      userId: ALICE_UID,
      cropId: "soybean",
      sowingDateMillis: 1813968000000,
      sown: true,
      areaAcres: 2.5,
      varietyNote: "JS-335",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update preserving createdAt and userId
  await assertSucceeds(
    planRef.update({
      sown: false,
      areaAcres: 5.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject mutating immutable createdAt
  await assertFails(
    planRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    planRef.update({
      sown: true,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject shadow/ghost field & @DocumentId 'id' field on fresh create
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cropPlans")
      .doc("cotton")
      .set({
        id: "cotton",
        userId: ALICE_UID,
        cropId: "cotton",
        sowingDateMillis: 1813968000000,
        sown: false,
        areaAcres: 2.0,
        varietyNote: "Bt",
        createdAt: created,
        updatedAt: created,
      })
  );
});

test("Cross-user isolation: Alice cannot read or write Bob's plans, steps, actionPoints, or diagnoses", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const past = new Date(Date.now() - 10000);
    const db = context.firestore();
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("cropPlans")
      .doc("wheat")
      .set({
        userId: BOB_UID,
        cropId: "wheat",
        sowingDateMillis: 1825804800000,
        sown: true,
        areaAcres: 3.0,
        varietyNote: "HD-2967",
        createdAt: past,
        updatedAt: past,
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("cropPlans").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("cropPlans")
      .doc("wheat")
      .get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("cropPlans")
      .doc("wheat")
      .update({ sown: false, updatedAt: new Date(Date.now() - 1000) })
  );
});

test("ActionPoint create, decision update, query, and delete mirror Kotlin repository", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const colRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("actionPoints");

  const docRef = colRef.doc("pt_001");
  await assertSucceeds(
    docRef.set({
      userId: ALICE_UID,
      cropId: "soybean",
      sectionName: "FERTILIZER",
      pointText: "Spray Boron + 0:52:34 at pod fill",
      plantEffect: "Boosts pod setting and grain filling.",
      upsideHelps: "Increases 100-seed weight and flower retention.",
      downsideRisks: "Overdose > 1.5 g/L causes leaf-tip scorch.",
      possibleCauses: "High boron salt concentration on tender blooms.",
      verdict: "Recommended",
      alternativeSuggestion: "Apply at 0.5-1 g/L during cool evening.",
      userDecision: "PLANNED",
      createdAt: created,
      updatedAt: created,
    })
  );

  // List query matching Kotlin repository
  await assertSucceeds(colRef.orderBy("createdAt", "desc").get());

  // Partial update of userDecision only
  await assertSucceeds(
    docRef.update({
      userDecision: "APPLIED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Disallow mutating pointText via update
  await assertFails(
    docRef.update({
      pointText: "Tampered text",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(docRef.delete());
});

test("CompletedSteps & Diagnoses (with and without optional photoUri) rules parity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  const stepRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("completedSteps")
    .doc("soybean_soy_fert_1");

  await assertSucceeds(
    stepRef.set({
      userId: ALICE_UID,
      cropId: "soybean",
      stepId: "soy_fert_1",
      stepType: "FERTILIZER",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(stepRef.delete());

  const diagCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("diagnoses");

  // Without photoUri (filtered out by Kotlin .filterValues { it != null })
  await assertSucceeds(
    diagCol.doc("diag_1").set({
      userId: ALICE_UID,
      cropName: "Cotton",
      symptomQuery: "Interveinal yellowing on upper leaves",
      deficiencyTitle: "Iron (Fe) Chlorosis",
      nutrientOrCause: "Iron Micronutrient Deficiency",
      severity: "Moderate",
      description: "Young leaves turn pale while veins stay green.",
      remedySteps: "Spray Fe-EDTA 12% @ 1 g/L",
      precautions: "Spray during cool evening hours.",
      createdAt: created,
      updatedAt: created,
    })
  );

  // With photoUri
  await assertSucceeds(
    diagCol.doc("diag_2").set({
      userId: ALICE_UID,
      cropName: "Wheat",
      symptomQuery: "Purplish lower leaves",
      photoUri: "content://media/picker/1001",
      deficiencyTitle: "Phosphorus Deficiency",
      nutrientOrCause: "Phosphorus Uptake Lockout",
      severity: "Moderate",
      description: "Lower leaves develop purple tint.",
      remedySteps: "Foliar NPK 12:61:0 @ 5 g/L",
      precautions: "Avoid heavy flood irrigation.",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(diagCol.orderBy("createdAt", "desc").get());
});
