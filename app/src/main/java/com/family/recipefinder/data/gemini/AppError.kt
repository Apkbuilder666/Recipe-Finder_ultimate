package com.family.recipefinder.data.gemini

/** Everything that can go wrong when asking Gemini, in words for the person cooking. */
enum class AppError(
    val title: String,
    val message: String,
    val action: Action = Action.RETRY,
) {
    NO_INTERNET("No internet", "Check your Wi-Fi or mobile data, then try again. Your favourites still open offline."),
    TIMEOUT("That took too long", "Gemini did not answer in time. Try again in a moment."),
    RATE_LIMITED("Too many requests", "Wait a minute, then try again. If it keeps happening, today's free limit may be used up."),
    QUOTA_EXCEEDED(
        "Today's limit is used up",
        "The app's key has no requests left for this model today. Try again tomorrow, or choose another model.",
        Action.CHANGE_MODEL,
    ),
    MODEL_UNAVAILABLE(
        "This model isn't available",
        "The chosen AI model can't be used right now. Pick another one in Settings.",
        Action.CHANGE_MODEL,
    ),
    BILLING_NEEDED(
        "This model needs billing",
        "The app's key isn't allowed to use this model. Pick another one in Settings, or turn on billing for the key.",
        Action.CHANGE_MODEL,
    ),
    KEY_MISSING(
        "No API key in this app",
        "This copy was built without a Gemini key. Add GEMINI_API_KEY to local.properties and build it again.",
        Action.NONE,
    ),
    KEY_INVALID(
        "The API key was refused",
        "Gemini did not accept the key in this app. Check it in Google AI Studio, then build the app again.",
        Action.NONE,
    ),
    SERVICE_BUSY("Gemini is busy", "The service is overloaded or down. Try again in a few minutes."),
    BLOCKED("Gemini declined this one", "Try removing or renaming an unusual ingredient.", Action.RETRY),
    BAD_RESPONSE("That answer didn't make sense", "Gemini sent back something we couldn't read as recipes. Try again."),
    NO_MATCH(
        "Nothing fits yet",
        "No dish matched your ingredients and preferences. Add an ingredient, or loosen the time or extras.",
        Action.EDIT_INGREDIENTS,
    ),
    UNKNOWN("Something went wrong", "Try again. If it keeps happening, choose another model in Settings."),
    ;

    enum class Action { RETRY, CHANGE_MODEL, EDIT_INGREDIENTS, NONE }
}

class GeminiException(val error: AppError, detail: String? = null, cause: Throwable? = null) :
    Exception(detail ?: error.name, cause)
