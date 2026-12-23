package com.family.recipefinder.data

/** [common] chips are always on the Pantry; [more] appear when expanded, typed or selected. */
data class IngredientGroup(val title: String, val common: List<String>, val more: List<String>)

object IngredientCatalogue {

    val groups = listOf(
        IngredientGroup(
            "Vegetables",
            listOf("Tomato", "Onion", "Potato", "Brinjal", "Spinach"),
            listOf(
                "Carrot", "Okra", "Cabbage", "Cauliflower", "Green peas", "Beans", "Capsicum", "Cucumber",
                "Bottle gourd", "Ridge gourd", "Bitter gourd", "Drumstick", "Pumpkin", "Radish", "Beetroot",
                "Sweet potato", "Mushroom", "Sweet corn", "Broccoli", "Raw banana", "Green chilli", "Ginger",
                "Garlic", "Coriander leaves", "Curry leaves", "Mint", "Fenugreek leaves", "Spring onion",
            ),
        ),
        IngredientGroup(
            "Dals and grains",
            listOf("Rice", "Toor dal", "Rava"),
            listOf(
                "Moong dal", "Urad dal", "Chana dal", "Masoor dal", "Chickpeas", "Rajma", "Black chana",
                "Atta", "Maida", "Besan", "Rice flour", "Poha", "Vermicelli", "Idli batter", "Bread",
                "Noodles", "Pasta", "Oats", "Ragi flour", "Quinoa", "Sabudana",
            ),
        ),
        IngredientGroup(
            "Dairy and spices",
            listOf("Curd", "Paneer", "Tamarind"),
            listOf(
                "Milk", "Butter", "Ghee", "Cheese", "Cream", "Mustard seeds", "Cumin seeds", "Red chilli powder",
                "Coriander powder", "Garam masala", "Sambar powder", "Rasam powder", "Black pepper", "Asafoetida",
                "Dry red chilli", "Fenugreek seeds", "Cardamom", "Cinnamon", "Cloves", "Fennel seeds", "Jaggery",
                "Sugar", "Soy sauce", "Tomato ketchup",
            ),
        ),
        IngredientGroup(
            "Eggs, meat and fish",
            emptyList(),
            listOf("Eggs", "Chicken", "Mutton", "Fish", "Prawns", "Chicken mince", "Crab"),
        ),
        IngredientGroup(
            "Fruit, nuts and more",
            emptyList(),
            listOf(
                "Coconut", "Coconut milk", "Lemon", "Banana", "Raw mango", "Mango", "Apple", "Peanuts", "Cashews",
                "Almonds", "Sesame seeds", "Raisins", "Tofu", "Soya chunks",
            ),
        ),
    )

    val all: List<String> = groups.flatMap { it.common + it.more }
    private val byLowercase = all.associateBy { it.lowercase() }

    /** Other names people type, mapped to the name shown on the chip. */
    private val aliases = mapOf(
        "aubergine" to "Brinjal", "eggplant" to "Brinjal", "baingan" to "Brinjal", "vankaya" to "Brinjal",
        "bhindi" to "Okra", "ladies finger" to "Okra", "bendakaya" to "Okra", "palak" to "Spinach",
        "aloo" to "Potato", "pyaz" to "Onion", "yogurt" to "Curd", "yoghurt" to "Curd", "dahi" to "Curd",
        "semolina" to "Rava", "sooji" to "Rava", "suji" to "Rava", "kandi pappu" to "Toor dal",
        "arhar dal" to "Toor dal", "bell pepper" to "Capsicum", "gobi" to "Cauliflower", "matar" to "Green peas",
        "peas" to "Green peas", "corn" to "Sweet corn", "lauki" to "Bottle gourd", "sorakaya" to "Bottle gourd",
        "karela" to "Bitter gourd", "methi" to "Fenugreek leaves", "pudina" to "Mint", "cilantro" to "Coriander leaves",
        "wheat flour" to "Atta", "gram flour" to "Besan", "kidney beans" to "Rajma", "chole" to "Chickpeas",
        "hing" to "Asafoetida", "jeera" to "Cumin seeds", "egg" to "Eggs", "shrimp" to "Prawns", "groundnuts" to "Peanuts",
        "imli" to "Tamarind", "chintapandu" to "Tamarind", "tomatoes" to "Tomato", "onions" to "Onion", "potatoes" to "Potato",
    )

    /** Tidies typed text; returns the catalogue name when there is one, or null when nothing usable is left. */
    fun normalise(typed: String): String? {
        val clean = typed.trim().replace(Regex("\\s+"), " ").take(MAX_NAME_LENGTH).trim()
        if (clean.none { it.isLetter() }) return null
        val key = clean.lowercase()
        return byLowercase[key] ?: aliases[key] ?: clean.replaceFirstChar { it.uppercase() }
    }

    fun suggest(typed: String, exclude: Set<String>, limit: Int = 5): List<String> {
        val query = typed.trim().lowercase()
        if (query.isEmpty()) return emptyList()
        val starts = all.filter { it.lowercase().startsWith(query) }
        val fromAlias = aliases.filterKeys { it.startsWith(query) }.values
        val wordStarts = all.filter { name -> name.lowercase().split(' ').any { it.startsWith(query) } }
        return (starts + fromAlias + wordStarts).distinct().filterNot { it in exclude }.take(limit)
    }

    /** Whether the chip is always on the Pantry. */
    fun isStandard(name: String) = groups.any { name in it.common }

    fun groupOf(name: String): IngredientGroup? = groups.find { name in it.common || name in it.more }

    private const val MAX_NAME_LENGTH = 40
}
