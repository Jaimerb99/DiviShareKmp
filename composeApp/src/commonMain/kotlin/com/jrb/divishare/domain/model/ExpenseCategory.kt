package com.jrb.divishare.domain.model

/** What the money went on. [key] is what the server keeps; one that is not here is shown as [GENERAL]. */
enum class ExpenseCategory(val key: String) {
    GENERAL(DEFAULT_EXPENSE_CATEGORY), FOOD("food"), GROCERIES("groceries"), TRANSPORT("transport"), HOME("home"), BILLS("bills"),
    LEISURE("leisure"), TRAVEL("travel"), SHOPPING("shopping"), HEALTH("health"), GIFTS("gifts");

    companion object {
        fun of(key: String): ExpenseCategory = entries.firstOrNull { it.key == key.lowercase() } ?: GENERAL
    }
}

// The beginning of the words that give a category away, in the languages of the app
private val hints = mapOf(
    ExpenseCategory.GROCERIES to listOf("supermerc", "mercado", "mercadona", "carrefour", "lidl", "aldi", "compra", "grocer", "supermarket", "fruter", "panader"),
    ExpenseCategory.FOOD to listOf("cena", "comida", "almuerzo", "desayuno", "restaurant", "bar", "cerve", "tapas", "pizza", "burger", "hamburgues", "café", "cafe", "copas", "dinner", "lunch", "breakfast", "beer", "drinks", "sushi", "kebab", "helado", "bocata", "bocadill"),
    ExpenseCategory.TRANSPORT to listOf("taxi", "uber", "cabify", "bus", "metro", "tren", "train", "gasolina", "diesel", "parking", "peaje", "fuel", "petrol", "toll", "blablacar", "renfe"),
    ExpenseCategory.TRAVEL to listOf("hotel", "hostal", "apartament", "airbnb", "booking", "vuelo", "avión", "avion", "flight", "hostel", "maleta", "camping"),
    ExpenseCategory.BILLS to listOf("luz", "agua", "gas", "internet", "wifi", "móvil", "movil", "teléfono", "factura", "electric", "water", "phone", "seguro", "insurance", "comunidad"),
    ExpenseCategory.HOME to listOf("alquiler", "rent", "hipoteca", "limpieza", "mueble", "ikea", "fianza", "cleaning", "furniture"),
    ExpenseCategory.LEISURE to listOf("cine", "concierto", "entrada", "teatro", "museo", "fiesta", "netflix", "spotify", "cinema", "concert", "ticket", "museum", "party", "bolos", "padel", "pádel", "gimnasio"),
    ExpenseCategory.GIFTS to listOf("regalo", "cumple", "gift", "birthday", "boda", "flores"),
    ExpenseCategory.HEALTH to listOf("farmacia", "médico", "medico", "dentista", "pharmacy", "doctor"),
    ExpenseCategory.SHOPPING to listOf("ropa", "zapat", "amazon", "zara", "clothes", "shoes")
)
private const val WHOLE_WORD_UP_TO = 4

/** The category that a name suggests, so that most people never have to choose one. Null when it says nothing. */
fun suggestCategory(name: String): ExpenseCategory? {
    val words = name.lowercase().map { if (it.isLetterOrDigit()) it else ' ' }.joinToString("").split(' ').filter { it.isNotEmpty() }
    // The first word that says something wins: "cena en el hotel" is food. A short hint has to be the whole word: "bar" is not "barco"
    return words.firstNotNullOfOrNull { word ->
        hints.entries.firstOrNull { (_, starts) -> starts.any { if (it.length <= WHOLE_WORD_UP_TO) word == it || word == it + "s" else word.startsWith(it) } }?.key
    }
}

/** What is kept when somebody chooses [ExpenseCategory.GENERAL] on purpose, to tell it from the ones nobody has looked at. */
const val CHOSEN_GENERAL_CATEGORY = "other"

/** The expenses from before there were categories, and the ones of whoever does not choose, take the one their name suggests. */
val Expense.shownCategory: ExpenseCategory
    get() = if (category == DEFAULT_EXPENSE_CATEGORY) suggestCategory(description) ?: ExpenseCategory.GENERAL else ExpenseCategory.of(category)
