package com.example.ui.student

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DietPlan
import com.example.data.GeneratedDietPlan
import com.example.data.SmartDietEngine
import com.example.ui.components.BadgeTone
import com.example.ui.components.HeroDrawableBanner
import com.example.ui.components.StatusBadge
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoBright

@Composable
fun DietPlannerScreen(
    savedPlans: List<DietPlan>,
    onSavePlan: (GeneratedDietPlan) -> Unit,
    onDeletePlan: (String) -> Unit
) {
    var budgetText by remember { mutableStateOf("150") }
    var foodPref by remember { mutableStateOf(SmartDietEngine.FOOD_PREFERENCES.first()) }
    var goal by remember { mutableStateOf(SmartDietEngine.GOALS.first()) }
    var restrictions by remember { mutableStateOf(setOf<String>()) }
    var generatedPlan by remember {
        mutableStateOf(
            SmartDietEngine.generate(150, SmartDietEngine.FOOD_PREFERENCES.first(), SmartDietEngine.GOALS.first(), emptySet())
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HeroDrawableBanner(
                drawableRes = R.drawable.img_diet_banner,
                contentDescription = "Affordable balanced Indian student meal"
            )
        }
        item {
            Text("Budget Diet Planner", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Generate an affordable Indian student meal plan with macros & estimated ₹ cost.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = budgetText,
                        onValueChange = { if (it.all(Char::isDigit) && it.length <= 4) budgetText = it },
                        label = { Text("Daily Budget (₹ INR)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("diet_budget_input")
                    )

                    Text("Food Preference", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SmartDietEngine.FOOD_PREFERENCES.forEach { pref ->
                            FilterChip(selected = foodPref == pref, onClick = { foodPref = pref }, label = { Text(pref) })
                        }
                    }

                    Text("Goal", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SmartDietEngine.GOALS.forEach { g ->
                            FilterChip(selected = goal == g, onClick = { goal = g }, label = { Text(g) })
                        }
                    }

                    Text("Restrictions / Allergies", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SmartDietEngine.RESTRICTIONS.forEach { r ->
                            val active = r in restrictions
                            FilterChip(
                                selected = active,
                                onClick = { restrictions = if (active) restrictions - r else restrictions + r },
                                label = { Text(r) }
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val budget = budgetText.toIntOrNull()?.coerceIn(50, 2000) ?: 150
                            generatedPlan = SmartDietEngine.generate(budget, foodPref, goal, restrictions)
                        },
                        modifier = Modifier.fillMaxWidth().testTag("generate_diet_button")
                    ) {
                        Icon(Icons.Outlined.Restaurant, null)
                        Text(" Generate Smart Meal Plan")
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Daily Plan Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        StatusBadge("₹${generatedPlan.totalCostInr} / day", BadgeTone.SUCCESS)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        MacroPill("Calories", "${generatedPlan.totalCalories} kcal")
                        MacroPill("Protein", "${generatedPlan.totalProteinG} g")
                        MacroPill("Carbs", "${generatedPlan.totalCarbsG} g")
                        MacroPill("Fats", "${generatedPlan.totalFatsG} g")
                    }
                    OutlinedButton(
                        onClick = { onSavePlan(generatedPlan) },
                        modifier = Modifier.fillMaxWidth().testTag("save_diet_plan_button")
                    ) {
                        Icon(Icons.Outlined.BookmarkAdded, null)
                        Text(" Save Plan to Cloud")
                    }
                }
            }
        }

        items(generatedPlan.meals, key = { it.slotName }) { meal ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(meal.slotName, style = MaterialTheme.typography.labelLarge, color = IndigoBright)
                        StatusBadge("Est. ₹${meal.costInr}", BadgeTone.PRIMARY)
                    }
                    Text(meal.title, style = MaterialTheme.typography.titleMedium)
                    meal.items.forEach { line ->
                        Text("• $line", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        "${meal.calories} kcal • ${meal.proteinG}g P • ${meal.carbsG}g C • ${meal.fatsG}g F",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldSuccess
                    )
                }
            }
        }

        if (savedPlans.isNotEmpty()) {
            item { Text("Saved Diet Plans", style = MaterialTheme.typography.titleLarge) }
            items(savedPlans, key = { it.id.ifBlank { it.title } }) { saved ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(saved.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${saved.totalCalories} kcal • ${saved.totalProteinG}g P • ₹${saved.totalCostInr}/day",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldSuccess
                            )
                        }
                        IconButton(onClick = { if (saved.id.isNotBlank()) onDeletePlan(saved.id) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete plan")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MacroPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
