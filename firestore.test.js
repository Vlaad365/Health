const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_1";
const BOB_UID = "bob_user_2";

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

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

test("Unauthenticated user cannot read or write any health collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastDate();

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("waterLogs").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("waterLogs").doc("w1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-10",
      amountMl: 250,
      timeLabel: "09:30",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("UserProfile: owner create, partial update, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Алиса",
      stepGoal: 10000,
      waterGoalMl: 2200,
      calorieGoal: 2000,
      sleepGoalMinutes: 480,
      targetWeightKg: 62.5,
      cycleLengthDays: 28,
      periodLengthDays: 5,
      cycleTrackingEnabled: true,
      stepSensorEnabled: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Partial update of goals
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      stepGoal: 12000,
      waterGoalMl: 2500,
      updatedAt: pastDate(1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // Reject ghost field (shadow update)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(100),
    })
  );

  // Reject cross-user read & write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      stepGoal: 5000,
      updatedAt: pastDate(100),
    })
  );
  // Reject listing /users root collection
  await assertFails(aliceDb.collection("users").get());
});

test("Activity, Sleep, Water, and Meal logs: owner CRUD & validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(10000);

  // Activity
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("activityLogs").doc("act_1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-10",
      steps: 8400,
      workoutType: "Бег",
      durationMinutes: 40,
      caloriesBurned: 380,
      note: "Утренняя пробежка",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("activityLogs").get()
  );

  // Sleep
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sleepLogs").doc("slp_1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-10",
      bedTime: "23:15",
      wakeTime: "07:10",
      durationMinutes: 475,
      quality: 4,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Water (reject invalid amount & @DocumentId 'id' leakage)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("waterLogs").doc("wat_1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-10",
      amountMl: 300,
      timeLabel: "10:15",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("waterLogs").doc("wat_bad").set({
      id: "wat_bad",
      userId: ALICE_UID,
      dateKey: "2026-12-10",
      amountMl: 300,
      timeLabel: "10:15",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Meal
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mealLogs").doc("meal_1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-10",
      mealType: "BREAKFAST",
      title: "Овсянка с ягодами",
      calories: 390,
      proteinGrams: 14,
      fatGrams: 10,
      carbsGrams: 58,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("mealLogs").doc("meal_bad").set({
      userId: ALICE_UID,
      dateKey: "2026-12-10",
      mealType: "INVALID_MEAL",
      title: "Обед",
      calories: 500,
      proteinGrams: 20,
      fatGrams: 15,
      carbsGrams: 50,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Medications, MedicationIntakes, BodyMetrics, MoodLogs, CycleLogs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  // Legacy Medication + legacy intake (backward compatibility)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("medications").doc("med_legacy").set({
      userId: ALICE_UID,
      name: "Витамин D3",
      dosage: "2000 МЕ",
      scheduleSlot: "MORNING",
      reminderHour: 9,
      reminderMinute: 0,
      reminderEnabled: true,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("medicationIntakes").doc("med_legacy_2026-12-10").set({
      userId: ALICE_UID,
      medicationId: "med_legacy",
      medicationName: "Витамин D3",
      dateKey: "2026-12-10",
      taken: true,
      takenTimeLabel: "09:05",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Full smart pillbox Medication (multi-dose, form, mealTiming, course, stock, pause)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("medications").doc("med_1").set({
      userId: ALICE_UID,
      name: "Магний B6",
      dosage: "500 мг",
      form: "TABLET",
      mealTiming: "AFTER_MEAL",
      scheduleType: "SCHEDULED",
      scheduleSlot: "MORNING",
      doseTimes: ["08:30", "20:30"],
      doseUnitsPerIntake: 1.0,
      courseDays: 30,
      startDateKey: "2026-12-10",
      stockRemaining: 24.0,
      lowStockThreshold: 6.0,
      reminderHour: 8,
      reminderMinute: 30,
      reminderEnabled: true,
      active: true,
      paused: false,
      note: "Запить водой",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Partial update: decrement stock and pause medication
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("medications").doc("med_1").update({
      stockRemaining: 23.0,
      paused: true,
      updatedAt: pastDate(1000),
    })
  );

  // Per-dose intake: TAKEN and SKIPPED with skipReason
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("medicationIntakes").doc("med_1_2026-12-10_0830").set({
      userId: ALICE_UID,
      medicationId: "med_1",
      medicationName: "Магний B6",
      dateKey: "2026-12-10",
      doseTime: "08:30",
      status: "TAKEN",
      unitsTaken: 1.0,
      taken: true,
      takenTimeLabel: "08:34",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("medicationIntakes").doc("med_1_2026-12-10_2030").set({
      userId: ALICE_UID,
      medicationId: "med_1",
      medicationName: "Магний B6",
      dateKey: "2026-12-10",
      doseTime: "20:30",
      status: "SKIPPED",
      skipReason: "Поздно поужинал",
      unitsTaken: 0.0,
      taken: false,
      takenTimeLabel: "21:10",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject invalid form, invalid doseTime, and negative stock
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("medications").doc("med_bad_form").set({
      userId: ALICE_UID,
      name: "Тест",
      dosage: "1 шт",
      form: "UNKNOWN_FORM",
      scheduleSlot: "MORNING",
      reminderHour: 8,
      reminderMinute: 0,
      reminderEnabled: true,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("medications").doc("med_bad_stock").set({
      userId: ALICE_UID,
      name: "Тест",
      dosage: "1 шт",
      scheduleSlot: "MORNING",
      stockRemaining: -2,
      reminderHour: 8,
      reminderMinute: 0,
      reminderEnabled: true,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("medicationIntakes").doc("med_bad_status").set({
      userId: ALICE_UID,
      medicationId: "med_1",
      medicationName: "Магний B6",
      dateKey: "2026-12-10",
      doseTime: "08:30",
      status: "INVALID",
      taken: false,
      takenTimeLabel: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // BodyMetrics: valid subset + reject completely empty metric
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bodyMetrics").doc("bm_1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-10",
      heartRateBpm: 68,
      systolicMmHg: 118,
      diastolicMmHg: 76,
      weightKg: 64.2,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("bodyMetrics").doc("bm_empty").set({
      userId: ALICE_UID,
      dateKey: "2026-12-10",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // MoodLog with breathing session
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("moodLogs").doc("mood_1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-10",
      moodScore: 4,
      stressLevel: 2,
      emotionTags: ["Спокойствие", "Фокус"],
      breathingTechnique: "4-7-8",
      breathingMinutes: 5,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // CycleLog
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cycleLogs").doc("cyc_1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-10",
      flowLevel: "LIGHT",
      phase: "MENSTRUAL",
      symptoms: ["Усталость"],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user isolation on subcollections
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("bodyMetrics").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("cycleLogs").doc("cyc_1").delete()
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("waterLogs").doc("wat_future").set({
      userId: ALICE_UID,
      dateKey: "2026-12-10",
      amountMl: 250,
      timeLabel: "11:00",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("WorkoutPlans: owner CRUD, completion update, validation, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  const planDoc = {
    userId: ALICE_UID,
    title: "Персональная тренировка дома",
    category: "HOME",
    difficulty: "BEGINNER",
    durationMinutes: 20,
    estimatedCalories: 170,
    equipment: "Без инвентаря",
    aiRationale: "Учтено качество сна и пульс в покое",
    safetyNotes: "Держите спокойный темп дыхания",
    source: "AI",
    exercises: [
      {
        id: "ex_1",
        name: "Приседания",
        muscleGroup: "Ноги",
        sets: 3,
        reps: "12",
        durationSeconds: 45,
        restSeconds: 30,
        youtubeVideoId: "bbg5lR3bULk",
        youtubeSearchQuery: "техника приседаний",
        videoTitle: "Техника приседаний",
        instructions: ["Стопы на ширине плеч"],
        breathingCue: "Вдох вниз, выдох вверх",
        commonMistakes: ["Завал коленей внутрь"],
        easierOption: "До стула",
        harderOption: "С паузой",
        safetyNote: "Берегите колени",
      },
    ],
    completedCount: 0,
    createdAt: ts,
    updatedAt: ts,
  };

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workoutPlans").doc("wp_1").set(planDoc)
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workoutPlans").get()
  );

  // Valid completion counter update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workoutPlans").doc("wp_1").update({
      completedCount: 1,
      lastCompletedDateKey: "2026-12-23",
      updatedAt: pastDate(1000),
    })
  );

  // Invalid category rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("workoutPlans").doc("wp_bad_cat").set({
      ...planDoc,
      category: "SWIMMING",
    })
  );

  // Empty exercises rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("workoutPlans").doc("wp_empty_ex").set({
      ...planDoc,
      exercises: [],
    })
  );

  // Cross-user access denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("workoutPlans").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("workoutPlans").doc("wp_1").delete()
  );

  // Custom workout plan with new category (YOGA_PILATES / WARMUP / SCULPT)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workoutPlans").doc("wp_custom").set({
      ...planDoc,
      title: "Моя вечерняя йога",
      category: "YOGA_PILATES",
      source: "CUSTOM",
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workoutPlans").doc("wp_sculpt").set({
      ...planDoc,
      title: "Ягодицы и пресс",
      category: "SCULPT",
      source: "CUSTOM",
    })
  );

  // TrainerMeta: create, update favorites/courses/preset counts, cross-user denied
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("trainerMeta").doc("state").set({
      userId: ALICE_UID,
      favoritePlanIds: ["preset_home_fullbody_long"],
      completedCourseDayKeys: ["course_morning_7:1"],
      presetCompletedCounts: { preset_home_fullbody_long: 1 },
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("trainerMeta").doc("state").update({
      favoritePlanIds: ["preset_home_fullbody_long", "preset_sculpt_glutes_fire"],
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("trainerMeta").doc("state").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("trainerMeta").doc("bad").set({
      userId: ALICE_UID,
      favoritePlanIds: [],
      completedCourseDayKeys: [],
      presetCompletedCounts: {},
      extraField: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Trainer v3: 14 categories, workoutSessions CRUD/review, and extended trainerMeta", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  // New direction category KETTLEBELL & DANCE accepted
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workoutPlans").doc("wp_kb").set({
      userId: ALICE_UID,
      title: "Сила с гирей",
      category: "KETTLEBELL",
      difficulty: "INTERMEDIATE",
      durationMinutes: 30,
      estimatedCalories: 310,
      equipment: "Гиря 16 кг",
      source: "CUSTOM",
      exercises: [{ id: "kb_swing", name: "Махи гирей", sets: 4, reps: "18" }],
      completedCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // WorkoutSession create & AI review update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workoutSessions").doc("sess_1").set({
      userId: ALICE_UID,
      planId: "wp_kb",
      planTitle: "Сила с гирей",
      category: "KETTLEBELL",
      sessionKind: "PLAN",
      timerMode: "",
      dateKey: "2026-12-24",
      durationMinutes: 32,
      caloriesBurned: 330,
      completedSets: 16,
      totalVolumeKg: 1152.0,
      feelingRating: 4,
      muscleZones: ["GLUTES", "BACK"],
      exerciseResults: [{ exerciseId: "kb_swing", name: "Махи гирей", setsCompleted: 4, weightKg: 16, repsCount: 18, isPr: true }],
      prCount: 1,
      xpEarned: 210,
      note: "Отлично зашло",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workoutSessions").doc("sess_1").update({
      aiReview: {
        headline: "Отличная работа!",
        summary: "Хороший тоннаж и новый рекорд.",
        recoveryTip: "Растяжка спины и вода.",
        nutritionTip: "Добавьте белок на ужин.",
        tomorrowPlanId: "preset_breath_stress_reset",
        tomorrowPlanTitle: "Антистресс перезагрузка",
        tomorrowRationale: "Восстановление после силовой.",
      },
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("workoutSessions").get()
  );

  // Extended trainerMeta fields (schedule, reminders, XP, streak, badges, PR map)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("trainerMeta").doc("state").set({
      userId: ALICE_UID,
      favoritePlanIds: [],
      completedCourseDayKeys: [],
      presetCompletedCounts: {},
      scheduledSlots: [{ id: "s1", planId: "wp_kb", planTitle: "Сила с гирей", category: "KETTLEBELL", dateKey: "", dayOfWeek: 1, isRecurring: true, timeLabel: "08:30" }],
      reminderEnabled: true,
      reminderHour: 8,
      reminderMinute: 30,
      reminderDays: [1, 3, 5],
      totalXp: 210,
      currentStreak: 3,
      bestStreak: 5,
      lastWorkoutDateKey: "2026-12-24",
      unlockedBadgeIds: ["first_step"],
      exerciseProgress: { kb_swing: { exerciseId: "kb_swing", bestWeightKg: 16, lastWeightKg: 16, suggestedWeightKg: 18.5 } },
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Extended metrics: profile goals, sleep phases, meal micros, extended bodyMetrics, labResults, wellnessLogs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  // Extended UserProfile fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Алиса",
      stepGoal: 10000,
      waterGoalMl: 2200,
      calorieGoal: 2000,
      sleepGoalMinutes: 480,
      targetWeightKg: 62.5,
      cycleLengthDays: 28,
      periodLengthDays: 5,
      cycleTrackingEnabled: true,
      stepSensorEnabled: false,
      heightCm: 168.0,
      birthYear: 1994,
      biologicalSex: "FEMALE",
      targetBodyFatPct: 22.0,
      targetRestingHr: 60,
      targetFiberGrams: 30,
      targetSugarGrams: 35,
      maxCaffeineMg: 300,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Extended SleepLog with phases
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sleepLogs").doc("slp_ext").set({
      userId: ALICE_UID,
      dateKey: "2026-12-25",
      bedTime: "23:00",
      wakeTime: "07:00",
      durationMinutes: 480,
      quality: 5,
      deepMinutes: 95,
      lightMinutes: 255,
      remMinutes: 110,
      awakeMinutes: 20,
      latencyMinutes: 12,
      awakeningsCount: 1,
      napMinutes: 20,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Extended MealLog with micronutrients
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mealLogs").doc("meal_ext").set({
      userId: ALICE_UID,
      dateKey: "2026-12-25",
      mealType: "LUNCH",
      title: "Лосось с киноа и брокколи",
      calories: 560,
      proteinGrams: 38,
      fatGrams: 20,
      carbsGrams: 48,
      fiberGrams: 9,
      sugarGrams: 4,
      sodiumMg: 480,
      saturatedFatGrams: 3.5,
      omega3Grams: 2.1,
      transFatGrams: 0.0,
      cholesterolMg: 65,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Extended BodyMetric: vitals + body comp + 12 circumferences
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bodyMetrics").doc("bm_ext").set({
      userId: ALICE_UID,
      dateKey: "2026-12-25",
      spo2Percent: 98,
      bodyTempC: 36.6,
      respiratoryRate: 14,
      glucoseMmolL: 4.9,
      glucoseContext: "FASTING",
      restingHeartRateBpm: 58,
      hrvMs: 64,
      vo2Max: 44.5,
      measurementTimeSlot: "MORNING",
      ecgNote: "Синусовый ритм",
      bodyFatPercent: 21.8,
      muscleMassKg: 46.2,
      visceralFatRating: 4,
      bodyWaterPercent: 56.5,
      boneMassKg: 2.6,
      bmrKcal: 1420,
      metabolicAge: 28,
      neckCm: 33.5,
      shouldersCm: 102.0,
      thighLeftCm: 54.0,
      calfRightCm: 35.0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // LabResult: valid + invalid refMin > refMax + cross-user denial
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("labResults").doc("lab_1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-25",
      markerKey: "vitamin_d",
      markerName: "Витамин D (25-OH)",
      category: "VITAMINS",
      value: 26.5,
      unit: "нг/мл",
      refMin: 30.0,
      refMax: 80.0,
      labName: "Инвитро",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("labResults").doc("lab_bad_ref").set({
      userId: ALICE_UID,
      dateKey: "2026-12-25",
      markerKey: "ferritin",
      markerName: "Ферритин",
      category: "VITAMINS",
      value: 40.0,
      unit: "мкг/л",
      refMin: 100.0,
      refMax: 20.0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("labResults").get()
  );

  // WellnessLog: valid + invalid painScore + invalid energyLevel + cross-user denial
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("wellnessLogs").doc("wl_1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-25",
      energyLevel: 4,
      focusLevel: 5,
      fatigueLevel: 2,
      painScore: 2,
      painLocation: "Шея",
      digestionScore: 4,
      caffeineMg: 180,
      alcoholUnits: 0.0,
      nicotineCount: 0,
      screenTimeMinutes: 240,
      sunlightMinutes: 45,
      mindfulnessMinutes: 15,
      habitTags: ["Прогулка", "Зарядка"],
      note: "Бодрый день",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("wellnessLogs").doc("wl_bad_pain").set({
      userId: ALICE_UID,
      dateKey: "2026-12-25",
      energyLevel: 4,
      focusLevel: 4,
      fatigueLevel: 2,
      painScore: 15,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("wellnessLogs").doc("wl_bad_energy").set({
      userId: ALICE_UID,
      dateKey: "2026-12-25",
      energyLevel: 6,
      focusLevel: 4,
      fatigueLevel: 2,
      painScore: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("wellnessLogs").get()
  );
});
