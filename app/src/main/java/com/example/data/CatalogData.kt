package com.example.data

data class ExerciseDefinition(
    val name: String,
    val muscleGroup: String,
    val equipment: String,
    val difficulty: String,
    val instructions: String,
    val alternative: String,
    val defaultSets: Int = 3,
    val defaultReps: Int = 10,
    val restSeconds: Int = 60
)

data class LocalFoodReference(
    val name: String,
    val category: String,
    val servingSize: String,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Double,
    val estimatedPriceEtb: Double,
    val marketHint: String,
    val dietaryTags: List<String>,
    val benefits: String,
    val prepMethod: String,
    val region: String = "Ethiopia"
)

data class WorkoutTemplate(
    val title: String,
    val focusArea: String,
    val location: String,
    val durationMin: Int,
    val warmUp: List<String>,
    val cooldown: List<String>,
    val exercises: List<ExerciseDefinition>
)

object CatalogData {
    val fitnessGoals = listOf(
        "Muscle gain",
        "Weight loss",
        "Fat loss",
        "Strength development",
        "Muscle definition",
        "General fitness",
        "Endurance",
        "Maintaining current weight"
    )

    val experienceLevels = listOf("Beginner", "Intermediate", "Advanced")
    val workoutLocations = listOf("Gym", "Home", "Hybrid")
    val activityLevels = listOf(
        "Sedentary",
        "Lightly Active",
        "Moderately Active",
        "Very Active",
        "Athlete"
    )
    val budgetOptions = listOf("Very tight", "Budget-friendly", "Moderate", "Flexible")
    val dietaryOptions = listOf(
        "Balanced / Local foods",
        "High Protein",
        "Plant-based / Fasting",
        "Vegetarian",
        "Low Carb"
    )

    val exercises = listOf(
        ExerciseDefinition("Barbell Back Squat", "Legs", "Barbell", "Intermediate", "Keep chest tall, brace core, descend until thighs are parallel, drive through mid-foot.", "Goblet Squat", 4, 8, 90),
        ExerciseDefinition("Push-Ups", "Chest", "Bodyweight", "Beginner", "Hands slightly wider than shoulders, maintain straight plank line, lower chest with control.", "Incline Push-Ups", 3, 15, 60),
        ExerciseDefinition("Dumbbell Bench Press", "Chest", "Dumbbells", "Intermediate", "Plant feet, retract shoulder blades, press dumbbells evenly until soft lockout.", "Push-Ups", 4, 10, 75),
        ExerciseDefinition("Incline Dumbbell Press", "Chest", "Dumbbells", "Intermediate", "Set bench to 30 degrees, lower dumbbells to upper chest, press cleanly.", "Decline Push-Ups", 3, 10, 75),
        ExerciseDefinition("Pull-Ups", "Back", "Pull-up bar", "Advanced", "Initiate by pulling shoulder blades down, drive elbows toward ribs until chin clears bar.", "Inverted Row", 3, 8, 90),
        ExerciseDefinition("Dumbbell Bent-Over Row", "Back", "Dumbbells", "Beginner", "Hinge at hips with flat back, pull weights to lower ribs, squeeze lats.", "Backpack Row", 4, 10, 60),
        ExerciseDefinition("Romanian Deadlift", "Legs", "Dumbbells", "Intermediate", "Soft knee bend, push hips back while keeping weights close to legs, feel hamstring stretch.", "Single-Leg Glute Bridge", 3, 10, 75),
        ExerciseDefinition("Walking Lunges", "Legs", "Bodyweight", "Beginner", "Step forward cleanly, drop rear knee near floor, push through front heel.", "Split Squat", 3, 12, 60),
        ExerciseDefinition("Bulgarian Split Squat", "Legs", "Dumbbells", "Advanced", "Rear foot elevated on bench, lower hips straight down, drive up evenly.", "Reverse Lunge", 3, 10, 75),
        ExerciseDefinition("Overhead Dumbbell Press", "Shoulders", "Dumbbells", "Beginner", "Brace abs, press dumbbells overhead without arching lower back.", "Pike Push-Ups", 3, 10, 75),
        ExerciseDefinition("Lateral Raises", "Shoulders", "Dumbbells", "Beginner", "Lift weights out to sides to shoulder height with slight elbow bend.", "Resistance Band Raise", 3, 15, 45),
        ExerciseDefinition("Barbell Deadlift", "Back", "Barbell", "Advanced", "Bar over mid-foot, brace core tightly, push the floor away keeping bar close.", "Dumbbell RDL", 3, 5, 120),
        ExerciseDefinition("Plank Hold", "Core", "Bodyweight", "Beginner", "Forearms under shoulders, squeeze glutes and abs, breathe steadily.", "Dead Bug", 3, 45, 45),
        ExerciseDefinition("Hanging Knee Raises", "Core", "Pull-up bar", "Intermediate", "Control swing, curl pelvis upward bringing knees toward chest.", "Reverse Crunch", 3, 12, 45),
        ExerciseDefinition("Dumbbell Bicep Curl", "Arms", "Dumbbells", "Beginner", "Elbows tucked, curl smoothly to shoulder level, lower slowly.", "Chin-Up Hold", 3, 12, 45),
        ExerciseDefinition("Tricep Dips", "Arms", "Bodyweight", "Intermediate", "Use sturdy chair or parallel bars, lower until elbows reach 90 degrees, press up.", "Diamond Push-Ups", 3, 12, 60),
        ExerciseDefinition("Goblet Squat", "Legs", "Dumbbells", "Beginner", "Hold one dumbbell or kettlebell at chest, sit hips between knees.", "Bodyweight Squat", 3, 12, 60),
        ExerciseDefinition("Glute Bridge", "Legs", "Bodyweight", "Beginner", "Drive heels into floor, squeeze glutes strongly at top for 1 second.", "Hip Thrust", 3, 15, 45),
        ExerciseDefinition("Mountain Climbers", "Cardio", "Bodyweight", "Beginner", "Keep shoulders over wrists, drive knees toward chest at brisk steady pace.", "High Knees", 3, 30, 45),
        ExerciseDefinition("Burpees", "Cardio", "Bodyweight", "Intermediate", "Drop to plank, perform chest touch or push-up, jump feet in and explode upward.", "Step-back Burpee", 3, 12, 60),
        ExerciseDefinition("Hip Flexor Stretch", "Mobility", "Bodyweight", "Beginner", "Half-kneeling stance, tuck pelvis slightly, glide forward gently for 45 seconds per side.", "World's Greatest Stretch", 2, 1, 30),
        ExerciseDefinition("Cat-Cow Spinal Flow", "Mobility", "Bodyweight", "Beginner", "Slowly alternate arching and rounding spine synced with breath.", "Child's Pose", 2, 10, 30),
        ExerciseDefinition("Inverted Row", "Back", "Bodyweight", "Beginner", "Use sturdy bar or TRX straps, pull chest up with straight body line.", "Band Pull-Apart", 3, 10, 60),
        ExerciseDefinition("Farmer's Carry", "Core", "Dumbbells", "Beginner", "Hold heavy weights at sides, stand tall and walk 30 seconds bracing core.", "Suitcase Hold", 3, 30, 60)
    )

    val workoutTemplates = listOf(
        WorkoutTemplate(
            title = "Upper Body Strength",
            focusArea = "Chest, Back & Shoulders",
            location = "Gym",
            durationMin = 45,
            warmUp = listOf("Arm circles (30s forward/back)", "Band or bodyweight scapular squeezes (15 reps)", "Easy incline push-ups (2x8)"),
            cooldown = listOf("Doorway chest stretch (45s)", "Cross-body shoulder stretch (30s/side)", "Child's pose lat reach (45s)"),
            exercises = listOf(
                exercises[2], exercises[5], exercises[9], exercises[10], exercises[14], exercises[15]
            )
        ),
        WorkoutTemplate(
            title = "Lower Body & Power",
            focusArea = "Quads, Hamstrings & Glutes",
            location = "Gym",
            durationMin = 50,
            warmUp = listOf("Leg swings front/side (12/leg)", "Bodyweight squats (2x10)", "Glute bridges (2x10)"),
            cooldown = listOf("Standing quad stretch (40s/side)", "Hamstring fold (45s)", "Hip flexor stretch (45s/side)"),
            exercises = listOf(
                exercises[0], exercises[6], exercises[7], exercises[17], exercises[12]
            )
        ),
        WorkoutTemplate(
            title = "Home Full Body",
            focusArea = "Full Body — Minimal Equipment",
            location = "Home",
            durationMin = 35,
            warmUp = listOf("Jumping jacks (45s)", "Cat-Cow flow (10 reps)", "Bodyweight lunges (8/leg)"),
            cooldown = listOf("Deep squat hold (30s)", "Chest opener stretch (40s)", "Supine twist (30s/side)"),
            exercises = listOf(
                exercises[1], exercises[16], exercises[7], exercises[22], exercises[17], exercises[12]
            )
        ),
        WorkoutTemplate(
            title = "Endurance & Conditioning",
            focusArea = "Cardio, Core & Work Capacity",
            location = "Home",
            durationMin = 30,
            warmUp = listOf("Brisk marching in place (60s)", "Hip openers (10/side)", "Inchworms (6 reps)"),
            cooldown = listOf("Slow walk / nasal breathing (2 min)", "Standing calf stretch (30s/side)", "Seated hamstring stretch (45s)"),
            exercises = listOf(
                exercises[18], exercises[19], exercises[7], exercises[12], exercises[23]
            )
        ),
        WorkoutTemplate(
            title = "Active Recovery & Mobility",
            focusArea = "Joints, Spine & Flexibility",
            location = "Home",
            durationMin = 20,
            warmUp = listOf("Easy box breathing (1 min)", "Neck & shoulder rolls (30s)"),
            cooldown = listOf("Restorative supine breathing (2 min)"),
            exercises = listOf(
                exercises[20], exercises[21], exercises[17]
            )
        )
    )

    // Clearly labeled reference estimates for Ethiopia & global affordable staples
    val localFoods = listOf(
        LocalFoodReference("Injera (Teff)", "Grains", "1 medium piece (~160g)", 230, 6.2, 46.0, 1.5, 4.2, 25.0, "Local bakery / market", listOf("Vegan", "Fasting", "Local Staple"), "Complex carbs, iron, calcium, and fermented gut-friendly energy.", "Serve fresh alongside high-protein lentil or meat stews."),
        LocalFoodReference("Teff Flour (Porridge/Besso)", "Grains", "100g dry", 367, 13.3, 73.0, 2.4, 8.0, 18.0, "Grain mill / local shop", listOf("Vegan", "Fasting", "Gluten-free"), "Rich in iron, magnesium, and sustained athletic carbohydrates.", "Cook into warm breakfast porridge (genfo) or mix with banana."),
        LocalFoodReference("Shiro Wot (Chickpea)", "Legumes", "1 cup (~220g)", 215, 11.5, 28.0, 6.5, 7.0, 45.0, "Local restaurant / home", listOf("Vegan", "Fasting", "High Fiber"), "Affordable plant protein and slow-digesting carbs for energy.", "Prepare with moderate oil and pair with boiled egg or salad."),
        LocalFoodReference("Misir Wot (Red Lentils)", "Legumes", "1 cup (~200g)", 240, 13.0, 34.0, 5.5, 8.5, 50.0, "Local market / home", listOf("Vegan", "Fasting", "High Protein"), "High folate, iron, and fiber for muscle recovery and satiety.", "Simmer split red lentils with berbere, garlic, and minimal oil."),
        LocalFoodReference("Kik Alicha (Yellow Split Peas)", "Legumes", "1 cup (~200g)", 220, 12.0, 32.0, 4.8, 8.0, 40.0, "Local market / home", listOf("Vegan", "Fasting", "Gentle"), "Light, non-spicy complex carbs and plant protein.", "Cook with turmeric, ginger, and onions; ideal pre-workout."),
        LocalFoodReference("Boiled Eggs", "Protein", "2 large eggs (~100g)", 155, 12.6, 1.1, 10.6, 0.0, 30.0, "Neighborhood kiosk / market", listOf("Vegetarian", "High Protein", "Low Carb"), "Complete bioavailable protein, choline, and vitamin D.", "Hard-boil in batches for quick post-workout protein."),
        LocalFoodReference("Eggs (Scrambled/Firfir)", "Protein", "2 eggs cooked lightly", 190, 13.0, 2.0, 14.0, 0.0, 35.0, "Home / local cafe", listOf("Vegetarian", "High Protein", "Low Carb"), "Fast amino acids for morning muscle protein synthesis.", "Cook with tomatoes, green pepper, and a teaspoon of oil."),
        LocalFoodReference("Chicken Breast", "Protein", "150g cooked", 248, 46.0, 0.0, 5.4, 0.0, 180.0, "Butcher / supermarket", listOf("High Protein", "Low Carb"), "Ultra-lean complete protein for muscle gain or fat loss.", "Grill or simmer with garlic, lemon, rosemary, and light oil."),
        LocalFoodReference("Lean Beef (Tibs style)", "Protein", "150g cooked", 285, 39.0, 0.0, 13.5, 0.0, 200.0, "Local butcher", listOf("High Protein", "Low Carb"), "Rich in iron, zinc, B12, and natural creatine.", "Pan-sear lean cuts with onion, rosemary, and minimal butter."),
        LocalFoodReference("Grilled Fish (Tilapia)", "Protein", "150g cooked", 192, 39.0, 0.0, 4.0, 0.0, 160.0, "Fish market / lakeside", listOf("High Protein", "Low Carb", "Fasting"), "Lean protein with omega-3 support for joint recovery.", "Bake or grill with lemon, garlic, and herbs."),
        LocalFoodReference("Fresh Milk", "Dairy", "1 glass (250ml)", 150, 8.0, 12.0, 8.0, 0.0, 30.0, "Local dairy shop", listOf("Vegetarian", "Calcium"), "Hydrating protein + carbs for post-workout recovery.", "Enjoy chilled or blended with oats and banana."),
        LocalFoodReference("Ergo (Plain Yogurt)", "Dairy", "1 cup (200g)", 130, 7.5, 9.5, 6.8, 0.0, 45.0, "Local dairy / supermarket", listOf("Vegetarian", "Probiotic"), "Natural probiotics, calcium, and balanced recovery macros.", "Top with sliced banana or roasted barley (kolo)."),
        LocalFoodReference("Dry Lentils (Brown/Green)", "Legumes", "100g dry", 352, 24.6, 63.0, 1.1, 10.7, 22.0, "Local grain market", listOf("Vegan", "Fasting", "High Protein"), "One of the most affordable high-protein staples available.", "Soak briefly, boil until tender, toss with tomato salad (azifa)."),
        LocalFoodReference("Chickpeas (Shimbira)", "Legumes", "100g cooked", 164, 8.9, 27.4, 2.6, 7.6, 20.0, "Street vendor / market", listOf("Vegan", "Fasting", "Budget"), "Great portable snack for fiber and sustained fullness.", "Roast lightly or boil with pinch of salt and lime."),
        LocalFoodReference("Kidney Beans / Boleqe", "Legumes", "1 cup cooked (177g)", 225, 15.3, 40.4, 0.9, 13.1, 28.0, "Local market", listOf("Vegan", "Fasting", "High Fiber"), "Dense plant protein and potassium for active athletes.", "Boil and season with onions, chilies, and lemon."),
        LocalFoodReference("Roasted Peanuts (Lewz)", "Pantry", "1 handful (~30g)", 170, 7.7, 4.8, 14.8, 2.5, 15.0, "Street stall / market", listOf("Vegan", "Fasting", "Calorie Dense"), "Healthy fats, calories for bulking, and magnesium.", "Eat raw/dry-roasted as a snack; avoid heavy added sugar."),
        LocalFoodReference("Bananas", "Produce", "1 medium (~118g)", 105, 1.3, 27.0, 0.4, 3.1, 15.0, "Fruit stall / market", listOf("Vegan", "Fasting", "Pre-Workout"), "Fast natural glycogen and potassium to prevent cramps.", "Ideal 30–45 minutes before training."),
        LocalFoodReference("Avocados", "Produce", "1/2 medium (~75g)", 120, 1.5, 6.4, 11.0, 5.0, 25.0, "Fruit stall / market", listOf("Vegan", "Fasting", "Healthy Fats"), "Heart-healthy monounsaturated fats and vitamin E.", "Slice onto injera, boiled eggs, or blend with lime."),
        LocalFoodReference("Boiled Potatoes", "Produce", "2 medium (~200g)", 174, 4.0, 40.0, 0.2, 3.6, 20.0, "Local vegetable market", listOf("Vegan", "Fasting", "Pre-Workout"), "High satiety, clean carbs, and rich potassium.", "Boil or roast lightly with garlic and herbs."),
        LocalFoodReference("Sweet Potatoes", "Produce", "1 large (~180g)", 162, 3.6, 37.0, 0.3, 5.4, 22.0, "Local vegetable market", listOf("Vegan", "Fasting", "Complex Carbs"), "Slow-release energy loaded with beta-carotene.", "Steam or boil; fantastic evening recovery carb."),
        LocalFoodReference("Cooked Rice", "Grains", "1 cup (~160g)", 205, 4.2, 44.5, 0.4, 0.6, 25.0, "Grocery shop / supermarket", listOf("Vegan", "Fasting", "Post-Workout"), "Easy-to-digest glycogen replenishment after intense lifts.", "Pair with chicken, fish, eggs, or lentils."),
        LocalFoodReference("Rolled Oats (Atmit/Oatmeal)", "Grains", "50g dry", 190, 6.5, 34.0, 3.2, 5.0, 28.0, "Supermarket / grain shop", listOf("Vegan", "Fasting", "Heart Healthy"), "Beta-glucan fiber for steady blood sugar all morning.", "Cook with milk or water, banana, and a spoon of peanut butter."),
        LocalFoodReference("Gomen (Collard Greens)", "Produce", "1 cup cooked (~190g)", 63, 5.2, 10.7, 1.4, 5.3, 20.0, "Local vegetable market", listOf("Vegan", "Fasting", "Micronutrients"), "Packed with vitamins A, C, K, and calcium for bones.", "Steam with garlic, ginger, and a drizzle of oil.")
    )

    val preWorkoutMeals = listOf(
        "1 medium banana + 1 glass water (20–30 min prior)",
        "Warm teff or oats porridge with cinnamon (60–90 min prior)",
        "1 piece injera with kik alicha — light, easy carbs (90 min prior)",
        "Boiled sweet potato + pinch of salt (60 min prior)"
    )

    val postWorkoutMeals = listOf(
        "3 boiled eggs + 1 piece injera or rice + fresh salad",
        "Grilled chicken/fish + boiled potatoes + gomen",
        "Shiro + misir combo plate + 2 boiled eggs (affordable high-protein)",
        "Milk or ergo yogurt + oats + banana + handful of peanuts"
    )
}
