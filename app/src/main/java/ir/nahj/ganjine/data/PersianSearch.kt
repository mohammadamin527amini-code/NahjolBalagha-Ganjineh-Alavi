package ir.nahj.ganjine.data

/** Normalizes common Arabic/Persian letter variants and diacritics for search. */
fun normalizeSearchText(input: String): String = input
    .replace('ي', 'ی')
    .replace('ك', 'ک')
    .replace("ۀ", "ه")
    .replace("ة", "ه")
    .replace(Regex("[\\u064B-\\u065F\\u0670]"), "")
    .replace(Regex("\\s+"), " ")
    .trim()
