package com.inyourhand

import java.util.Locale

/** Curated offline intent associations, keyed by Android package name. */
private val intents = mapOf(
    "food" to setOf("com.dd.doordash", "com.ubercab.eats", "com.grubhub.android", "com.application.zomato", "in.swiggy.android"),
    "ride" to setOf("com.ubercab", "me.lyft.android", "com.olacabs.customer"),
    "maps" to setOf("com.google.android.apps.maps", "com.waze"),
    "music" to setOf("com.spotify.music", "com.google.android.apps.youtube.music", "com.amazon.mp3"),
    "message" to setOf("com.whatsapp", "org.telegram.messenger", "com.google.android.apps.messaging", "com.facebook.orca"),
    "pay" to setOf("com.google.android.apps.nbu.paisa.user", "com.paypal.android.p2pmobile", "com.venmo", "net.one97.paytm"),
    "video" to setOf("com.google.android.youtube", "com.netflix.mediaclient", "com.amazon.avod.thirdpartyclient"),
    "shop" to setOf("com.amazon.mShop.android.shopping", "com.ebay.mobile", "com.myntra.android")
)

private val intentAliases = mapOf(
    "msg" to "message",
    "chat" to "message",
    "taxi" to "ride",
    "cab" to "ride",
    "restaurant" to "food",
    "songs" to "music",
    "movies" to "video",
    "directions" to "maps",
    "navigation" to "maps",
    "transfer" to "pay"
)

fun intentScore(query: String, packageName: String): Double {
    val normalized = query.trim().lowercase(Locale.ROOT)
    if (normalized.length < 3) return 0.0
    return if (intents.any { (word, packages) ->
            val matchesWord = word.startsWith(normalized)
            val matchesAlias = intentAliases.any { (alias, intent) -> intent == word && alias.startsWith(normalized) }
            (matchesWord || matchesAlias) && packageName in packages
        }) 1.0 else 0.0
}
