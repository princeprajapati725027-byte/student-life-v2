package com.example.data

data class MealItem(
    val slotName: String,
    val title: String,
    val items: List<String>,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatsG: Int,
    val costInr: Int
)

data class GeneratedDietPlan(
    val title: String,
    val dailyBudgetInr: Int,
    val foodPreference: String,
    val goal: String,
    val restrictions: List<String>,
    val meals: List<MealItem>
) {
    val totalCalories: Int get() = meals.sumOf { it.calories }
    val totalProteinG: Int get() = meals.sumOf { it.proteinG }
    val totalCarbsG: Int get() = meals.sumOf { it.carbsG }
    val totalFatsG: Int get() = meals.sumOf { it.fatsG }
    val totalCostInr: Int get() = meals.sumOf { it.costInr }

    fun toSummaryString(): String = meals.joinToString("\n") { meal ->
        "${meal.slotName}: ${meal.title} (${meal.items.joinToString(", ")}) — ${meal.calories} kcal | ${meal.proteinG}g P | ₹${meal.costInr}"
    }
}

object SmartDietEngine {

    val FOOD_PREFERENCES = listOf("Vegetarian", "Eggetarian", "Non-Vegetarian")
    val GOALS = listOf("General Health", "Muscle/Weight Gain", "Sports & Stamina")
    val RESTRICTIONS = listOf("No Dairy", "Nut-Free", "No Junk Food")

    fun generate(
        budgetInr: Int,
        foodPreference: String,
        goal: String,
        restrictions: Set<String>
    ): GeneratedDietPlan {
        val noDairy = "No Dairy" in restrictions
        val nutFree = "Nut-Free" in restrictions
        val highProtein = goal == "Muscle/Weight Gain" || goal == "Sports & Stamina"
        val budget = budgetInr.coerceIn(50, 2000)
        val extraScale = when {
            budget >= 260 && highProtein -> 1.25f
            budget >= 180 -> 1.1f
            budget < 100 -> 0.85f
            else -> 1.0f
        }

        val breakfast = when {
            foodPreference != "Vegetarian" && budget >= 110 -> MealItem(
                slotName = "Breakfast",
                title = "Power Egg & Oats Bowl",
                items = buildList {
                    add("2 boiled eggs")
                    add(if (noDairy) "Oats porridge in water + jaggery" else "Oats porridge with toned milk")
                    add("1 ripe banana")
                },
                calories = (460 * extraScale).toInt(),
                proteinG = (24 * extraScale).toInt(),
                carbsG = (56 * extraScale).toInt(),
                fatsG = (14 * extraScale).toInt(),
                costInr = if (noDairy) 38 else 46
            )
            else -> MealItem(
                slotName = "Breakfast",
                title = "Desi Energy Chana & Oats",
                items = buildList {
                    add("Soaked kala chana & moong (60g)")
                    add(if (noDairy) "Oats with warm water + dates" else "Oats with milk")
                    add("1 banana")
                },
                calories = (430 * extraScale).toInt(),
                proteinG = (18 * extraScale).toInt(),
                carbsG = (66 * extraScale).toInt(),
                fatsG = (9 * extraScale).toInt(),
                costInr = if (noDairy) 30 else 38
            )
        }

        val lunch = when {
            foodPreference == "Non-Vegetarian" && budget >= 180 -> MealItem(
                slotName = "Lunch",
                title = "Homestyle Chicken Dal-Roti Thali",
                items = buildList {
                    add("2–3 whole wheat rotis + small rice")
                    add("Light chicken curry (100g)")
                    add("Yellow dal & seasonal sabzi")
                    add("Cucumber-tomato salad")
                },
                calories = (680 * extraScale).toInt(),
                proteinG = (38 * extraScale).toInt(),
                carbsG = (78 * extraScale).toInt(),
                fatsG = (18 * extraScale).toInt(),
                costInr = 78
            )
            budget >= 150 && !noDairy -> MealItem(
                slotName = "Lunch",
                title = "Student Balanced Dal-Roti & Curd",
                items = listOf(
                    "3 whole wheat rotis",
                    "Toor/moong dal (1 bowl)",
                    "Seasonal sabzi + curd (100g)",
                    "Onion-cucumber salad"
                ),
                calories = (590 * extraScale).toInt(),
                proteinG = (22 * extraScale).toInt(),
                carbsG = (84 * extraScale).toInt(),
                fatsG = (14 * extraScale).toInt(),
                costInr = 52
            )
            else -> MealItem(
                slotName = "Lunch",
                title = "Budget Dal-Chawal & Sabzi",
                items = listOf(
                    "Steamed rice + 2 rotis",
                    "Thick yellow dal with tadka",
                    "Seasonal leafy sabzi",
                    "Fresh lemon"
                ),
                calories = (540 * extraScale).toInt(),
                proteinG = (17 * extraScale).toInt(),
                carbsG = (90 * extraScale).toInt(),
                fatsG = (10 * extraScale).toInt(),
                costInr = 38
            )
        }

        val snack = when {
            !nutFree -> MealItem(
                slotName = "Evening Snack",
                title = "Roasted Peanuts & Sprouts Chaat",
                items = buildList {
                    add("Roasted peanuts (35g)")
                    add("Sprouted moong chaat with lemon")
                    add(if (goal == "Sports & Stamina") "1 seasonal fruit + ORS water" else "Green tea / lime water")
                },
                calories = (310 * extraScale).toInt(),
                proteinG = (14 * extraScale).toInt(),
                carbsG = (28 * extraScale).toInt(),
                fatsG = (15 * extraScale).toInt(),
                costInr = 22
            )
            else -> MealItem(
                slotName = "Evening Snack",
                title = "Nut-Free Roasted Chana & Fruit",
                items = listOf(
                    "Roasted chana (40g) + puffed rice",
                    "1 apple or banana",
                    "Coconut water / nimbu paani"
                ),
                calories = (275 * extraScale).toInt(),
                proteinG = (11 * extraScale).toInt(),
                carbsG = (48 * extraScale).toInt(),
                fatsG = (4 * extraScale).toInt(),
                costInr = 24
            )
        }

        val dinner = when {
            foodPreference == "Eggetarian" && budget >= 130 -> MealItem(
                slotName = "Dinner",
                title = "Egg Bhurji & Whole Wheat Roti",
                items = listOf(
                    "2-egg bhurji with onion & tomato",
                    "2–3 soft rotis",
                    "Light vegetable soup/salad"
                ),
                calories = (490 * extraScale).toInt(),
                proteinG = (23 * extraScale).toInt(),
                carbsG = (56 * extraScale).toInt(),
                fatsG = (17 * extraScale).toInt(),
                costInr = 42
            )
            foodPreference == "Non-Vegetarian" && budget >= 160 -> MealItem(
                slotName = "Dinner",
                title = "Grilled/Boiled Egg & Dal Khichdi",
                items = listOf(
                    "Moong dal khichdi with ghee touch",
                    "2 boiled egg whites + 1 whole",
                    "Mixed veg salad"
                ),
                calories = (510 * extraScale).toInt(),
                proteinG = (26 * extraScale).toInt(),
                carbsG = (64 * extraScale).toInt(),
                fatsG = (14 * extraScale).toInt(),
                costInr = 46
            )
            !noDairy && budget >= 150 -> MealItem(
                slotName = "Dinner",
                title = "Paneer Bhurji & Dal-Roti",
                items = listOf(
                    "Low-oil paneer bhurji (60g)",
                    "2 whole wheat rotis",
                    "Light moong dal",
                    "Warm milk before sleep (if tolerated)"
                ),
                calories = (520 * extraScale).toInt(),
                proteinG = (25 * extraScale).toInt(),
                carbsG = (54 * extraScale).toInt(),
                fatsG = (19 * extraScale).toInt(),
                costInr = 56
            )
            else -> MealItem(
                slotName = "Dinner",
                title = "Light Soya/Rajma Roti Bowl",
                items = listOf(
                    "Soya chunks curry (40g dry) or rajma",
                    "2 whole wheat rotis",
                    "Steamed seasonal veggies"
                ),
                calories = (470 * extraScale).toInt(),
                proteinG = (24 * extraScale).toInt(),
                carbsG = (64 * extraScale).toInt(),
                fatsG = (9 * extraScale).toInt(),
                costInr = 36
            )
        }

        val meals = listOf(breakfast, lunch, snack, dinner)
        val rawCost = meals.sumOf { it.costInr }
        val adjustedMeals = if (rawCost > budget && rawCost > 0) {
            val scale = budget.toFloat() / rawCost.toFloat()
            meals.map { it.copy(costInr = (it.costInr * scale).toInt().coerceAtLeast(8)) }
        } else {
            meals
        }

        return GeneratedDietPlan(
            title = "$foodPreference • $goal (₹$budget/day)",
            dailyBudgetInr = budget,
            foodPreference = foodPreference,
            goal = goal,
            restrictions = restrictions.toList(),
            meals = adjustedMeals
        )
    }
}
