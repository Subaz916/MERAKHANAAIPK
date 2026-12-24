const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid_123";
const BOB = "bob_uid_456";
const ADMIN_EMAIL = "subhantrader734@gmail.com";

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

test("Unauthenticated users cannot read or write user profiles or food diary", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE).get());
  await assertFails(db.collection("users").doc(ALICE).collection("food_diary").get());
  await assertFails(db.collection("subscription_plans").get());
});

test("User profile create, partial update, and subscriptionTier lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).set({
      userId: ALICE,
      fullName: "Ayesha Khan",
      email: "ayesha@example.com",
      dietaryPreferences: "Halal, Balanced Pakistani",
      foodPreferences: "",
      dailyCalorieTarget: 2000,
      dailyProteinTargetG: 90,
      dailyCarbsTargetG: 240,
      dailyFatTargetG: 65,
      dailyWaterTargetMl: 2500,
      ramadanModeEnabled: false,
      city: "Lahore",
      prayerMethod: 1,
      subscriptionTier: "STARTER",
      referralCode: "MKALICE1",
      referredByCode: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).update({
      dailyWaterTargetMl: 3000,
      city: "Karachi",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot self-upgrade subscriptionTier
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({
      subscriptionTier: "PRO",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read denied
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE).get());
});

test("Food diary CRUD isolation and @DocumentId absence", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("food_diary").doc("entry1").set({
      userId: ALICE,
      foodName: "Chicken Biryani",
      category: "Pakistani Main",
      mealCategory: "LUNCH",
      dateKey: "2026-12-23",
      quantityAmount: 1,
      quantityUnit: "PLATE",
      estimatedGrams: 320,
      calories: 560,
      proteinG: 26,
      carbsG: 68,
      fatG: 18,
      fiberG: 3,
      sugarG: 2,
      ingredients: "Basmati rice, chicken, spices, yogurt",
      source: "AI_SCAN",
      confidence: "HIGH",
      notes: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject extra `id` field
  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("food_diary").doc("entry2").set({
      id: "entry2",
      userId: ALICE,
      foodName: "Roti",
      mealCategory: "LUNCH",
      dateKey: "2026-12-23",
      quantityAmount: 1,
      quantityUnit: "PIECE",
      estimatedGrams: 80,
      calories: 180,
      proteinG: 6,
      carbsG: 34,
      fatG: 2,
      fiberG: 4,
      sugarG: 1,
      source: "MANUAL",
      confidence: "HIGH",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("food_diary").orderBy("createdAt", "desc").get()
  );

  // Cross-user access denied
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE).collection("food_diary").get());
});

test("Wallet idempotent PKR 10 signup bonus allowed once; arbitrary credit denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("wallet_transactions").doc("signup_bonus").set({
      userId: ALICE,
      amountPkr: 10,
      type: "SIGNUP_BONUS",
      status: "COMPLETED",
      description: "Welcome signup credit",
      createdAt: now,
    })
  );

  // Cannot mint arbitrary wallet bonus
  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("wallet_transactions").doc("fake_bonus").set({
      userId: ALICE,
      amountPkr: 5000,
      type: "WALLET_CREDIT",
      status: "COMPLETED",
      description: "Hack",
      createdAt: now,
    })
  );

  // Cannot update or delete ledger entries
  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("wallet_transactions").doc("signup_bonus").delete()
  );
});

test("Referrals block self-referral and enforce owner-scoped list query", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("referral_codes").doc("MKALICE1").set({
      code: "MKALICE1",
      ownerUid: ALICE,
      ownerName: "Ayesha",
      createdAt: now,
    })
  );

  // Self-referral denied
  await assertFails(
    aliceDb.collection("referrals").doc(ALICE).set({
      referrerUid: ALICE,
      referredUid: ALICE,
      referredName: "Self",
      referralCode: "MKALICE1",
      status: "pending_verification",
      rewardAmountPkr: 30,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob refers from Alice succeeds as pending_verification
  await assertSucceeds(
    bobDb.collection("referrals").doc(BOB).set({
      referrerUid: ALICE,
      referredUid: BOB,
      referredName: "Bilal",
      referralCode: "MKALICE1",
      status: "pending_verification",
      rewardAmountPkr: 30,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Scoped list succeeds; unfiltered list fails
  await assertSucceeds(aliceDb.collection("referrals").where("referrerUid", "==", ALICE).get());
  await assertFails(aliceDb.collection("referrals").get());
});

test("Admin role enforces verified email; unverified spoof blocked", async () => {
  const spoofDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const adminDb = testEnv
    .authenticatedContext("admin_uid", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(
    spoofDb.collection("subscription_plans").doc("plus").set({
      tier: "PLUS",
      title: "Plus",
      subtitle: "Tampered",
      monthlyPricePkr: 0,
      dailyScanLimit: 999,
      active: true,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("subscription_plans").doc("plus").set({
      tier: "PLUS",
      title: "Plus",
      subtitle: "Multi-food detection & AI Coach",
      monthlyPricePkr: 599,
      dailyScanLimit: 100,
      active: true,
      updatedAt: now,
    })
  );
});

test("Weekly meal plan CRUD, bounds validation, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("meal_plan").doc("plan1").set({
      userId: ALICE,
      dayOfWeek: "MON",
      mealCategory: "LUNCH",
      dishName: "Chicken Karahi & 1 Whole Wheat Roti",
      portionText: "1 bowl + 1 roti",
      calories: 520,
      proteinG: 34,
      carbsG: 42,
      fatG: 22,
      notes: "Less oil, add kachumber salad",
      aiGenerated: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update allowed for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("meal_plan").doc("plan1").update({
      dishName: "Daal Chawal & Salad",
      calories: 450,
      aiGenerated: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid dayOfWeek rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("meal_plan").doc("plan2").set({
      userId: ALICE,
      dayOfWeek: "FUND",
      mealCategory: "LUNCH",
      dishName: "Invalid Day Meal",
      portionText: "1 plate",
      calories: 400,
      proteinG: 20,
      carbsG: 50,
      fatG: 10,
      aiGenerated: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE).collection("meal_plan").get());
  await assertFails(bobDb.collection("users").doc(ALICE).collection("meal_plan").doc("plan1").delete());

  // Owner list & delete succeed
  await assertSucceeds(aliceDb.collection("users").doc(ALICE).collection("meal_plan").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE).collection("meal_plan").doc("plan1").delete());
});

test("Manual Pakistani payment requests: JazzCash pending creation, no self-approve, instant cancel", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("payment_requests").doc("pay1").set({
      userId: ALICE,
      userName: "Ayesha",
      userEmail: "ayesha@example.com",
      purpose: "PLAN_PURCHASE",
      planTier: "PLUS",
      paymentMethod: "JAZZCASH",
      amountPkr: 599,
      senderAccount: "03001234567",
      transactionId: "TID123456",
      status: "PENDING_VERIFICATION",
      notes: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cannot self-approve
  await assertFails(
    aliceDb.collection("payment_requests").doc("pay1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read denied
  await assertFails(bobDb.collection("payment_requests").doc("pay1").get());

  // Scoped list succeeds
  await assertSucceeds(aliceDb.collection("payment_requests").where("userId", "==", ALICE).get());

  // Instant cancel by owner succeeds
  await assertSucceeds(
    aliceDb.collection("payment_requests").doc("pay1").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Payment request accepts screenshot with optional empty TID and LIFETIME billingCycle", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const now = new Date(Date.now() - 2000);
  const fakeShot = "data:image/jpeg;base64," + "A".repeat(120);

  await assertSucceeds(
    aliceDb.collection("payment_requests").doc("pay_shot").set({
      userId: ALICE,
      purpose: "PLAN_PURCHASE",
      planTier: "LIFETIME",
      billingCycle: "LIFETIME",
      paymentMethod: "EASYPAISA",
      amountPkr: 10000,
      senderAccount: "03451234567",
      transactionId: "",
      screenshotBase64: fakeShot,
      status: "PENDING_VERIFICATION",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Neither TID nor screenshot provided must fail
  await assertFails(
    aliceDb.collection("payment_requests").doc("pay_empty").set({
      userId: ALICE,
      purpose: "PLAN_PURCHASE",
      planTier: "STARTER",
      billingCycle: "WEEKLY",
      paymentMethod: "SADAPAY",
      amountPkr: 99,
      senderAccount: "03001234567",
      transactionId: "",
      screenshotBase64: "",
      status: "PENDING_VERIFICATION",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Gym partner stores owner CNIC, bank details, and cheque photo securely", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const now = new Date(Date.now() - 2000);
  const fakeCheque = "C".repeat(120);

  await assertSucceeds(
    aliceDb.collection("gym_partners").doc(ALICE).set({
      ownerUid: ALICE,
      gymName: "Iron House Gym",
      city: "Lahore",
      contactPhone: "03009876543",
      ownerCnic: "35202-1234567-1",
      bankName: "Meezan Bank",
      bankAccountTitle: "Ayesha Khan",
      bankAccountNumber: "PK36MEZN0001234567890123",
      chequePhotoBase64: fakeCheque,
      referralCode: "GYMALICE",
      status: "pending",
      commissionRatePct: 50,
      referredUsersCount: 0,
      payingCustomersCount: 0,
      pendingCommissionPkr: 0,
      approvedCommissionPkr: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner can update bank details while pending
  await assertSucceeds(
    aliceDb.collection("gym_partners").doc(ALICE).update({
      bankName: "HBL",
      bankAccountNumber: "PK12HABB0009998887776665",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner cannot self-approve partner status
  await assertFails(
    aliceDb.collection("gym_partners").doc(ALICE).update({
      status: "approved",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User onboarding and routine fields save and validate bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).set({
      userId: ALICE,
      fullName: "Subhan",
      dailyCalorieTarget: 2000,
      dailyProteinTargetG: 90,
      dailyCarbsTargetG: 240,
      dailyFatTargetG: 65,
      dailyWaterTargetMl: 2500,
      subscriptionTier: "STARTER",
      planStatus: "TRIAL",
      onboardingCompleted: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).update({
      heightCm: 175.5,
      weightKg: 72.0,
      age: 23,
      gender: "Male",
      goal: "LOSE_WEIGHT",
      occupation: "Student",
      wakeHour: 7,
      wakeMinute: 0,
      sleepHour: 23,
      sleepMinute: 0,
      breakfastHour: 8,
      breakfastMinute: 0,
      lunchHour: 13,
      lunchMinute: 30,
      dinnerHour: 20,
      dinnerMinute: 0,
      dailyCalorieTarget: 1850,
      dailyWaterTargetMl: 2800,
      onboardingCompleted: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid goal rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({
      goal: "SUPER_HUMAN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Out-of-range wakeHour rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({
      wakeHour: 29,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
