package com.family.recipefinder.data.photo

import kotlinx.serialization.Serializable

/** A photograph on Wikimedia Commons. The licences ask for the author, the licence and a link to be shown. */
@Serializable
data class CommonsPhoto(
    val dish: String,
    val imageUrl: String,
    val pageUrl: String,
    val author: String,
    val licence: String,
)

/** One search result, before it is known to be usable. */
internal data class CommonsFile(
    val title: String,
    val rank: Int,
    val mime: String,
    val imageUrl: String,
    val pageUrl: String,
    val uploaded: String,
    val hasCamera: Boolean,
    val author: String,
    val licence: String,
    /** Categories, description and credit, searched for signs of AI. */
    val notes: String,
)

/** Decides which result, if any, really is a photograph of the dish. No picture is better than a wrong or invented one. */
internal object PhotoPicker {

    fun pick(dish: String, isVeg: Boolean, files: List<CommonsFile>): CommonsPhoto? {
        val wanted = words(dish)
        if (wanted.isEmpty()) return null
        return files
            .filter { isRealPhoto(it) && it.licence.isNotBlank() }
            .mapNotNull { file ->
                val found = words(file.title.removePrefix("File:").substringBeforeLast('.'))
                val extra = found - wanted
                val fits = found.containsAll(wanted) && extra.none { it in NOT_THE_DISH } && !(isVeg && extra.any { it in MEAT })
                if (fits) file to extra.size else null
            }
            // The closest name first, then Wikimedia's own order.
            .minWithOrNull(compareBy({ it.second }, { it.first.rank }))
            ?.let { (file, _) -> CommonsPhoto(dish, file.imageUrl, file.pageUrl, file.author, file.licence) }
    }

    /**
     * Uploaded before image generators were in common use, or taken with a camera that left its name in the file.
     * Anything described as AI-made is out in any case.
     */
    fun isRealPhoto(file: CommonsFile): Boolean =
        file.mime == "image/jpeg" &&
            (file.uploaded < BEFORE_AI && file.uploaded.isNotEmpty() || file.hasCamera) &&
            !AI_SIGNS.containsMatchIn(file.title + " " + file.notes)

    fun words(name: String): Set<String> = name.lowercase().split(NOT_LETTERS)
        .filter { it.length > 1 && it !in FILLER }
        .map { if (it.endsWith("oes")) it.dropLast(2) else if (it.length > 3 && it.endsWith("s") && !it.endsWith("ss")) it.dropLast(1) else it }
        .toSet()

    private const val BEFORE_AI = "2022-07-01"
    private val NOT_LETTERS = Regex("""[^\p{L}]+""")
    private val AI_SIGNS = Regex(
        """\bai[- ]?(generated|created|made|image|art)|\bby ai\b|artificial intelligence|generative|midjourney|dall[-· ]?e\b|stable diffusion|""" +
            """chatgpt|openai|\bgemini\b|\bimagen\b|firefly|nano banana|synthid|text-to-image|\bflux\b""",
        RegexOption.IGNORE_CASE,
    )
    private val FILLER = setOf("the", "and", "with", "of", "in", "from", "style", "recipe", "indian", "homemade", "simple", "easy", "quick")
    private val NOT_THE_DISH = setOf(
        "ingredient", "making", "preparation", "preparing", "shop", "store", "restaurant", "menu", "market", "stall", "vendor", "packet",
        "package", "powder", "mix", "plant", "field", "logo", "raw", "seed", "leaf", "factory", "machine", "sign", "book", "festival",
    )
    private val MEAT = setOf(
        "chicken", "mutton", "lamb", "goat", "beef", "pork", "bacon", "fish", "prawn", "shrimp", "crab", "egg", "keema", "meat", "duck", "tuna",
    )
}
