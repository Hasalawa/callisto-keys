package com.callisto.keys.core.ai.dictionary

import javax.inject.Inject
import javax.inject.Singleton

data class EnglishWordEntry(
    val word: String,
    val frequency: Int,
)

/**
 * Curated offline English vocabulary indexed by prefix trie and word length for
 * sub-millisecond main-thread lookups without linear full-dictionary scans.
 */
@Singleton
class EnglishSeedDictionary @Inject constructor() {

    private class TrieNode {
        val children = HashMap<Char, TrieNode>(4)
        val topCompletions = ArrayList<EnglishWordEntry>(8)
    }

    private val root = TrieNode()
    private val exactMap = HashMap<String, EnglishWordEntry>(1024)
    private val byLength = HashMap<Int, MutableList<EnglishWordEntry>>()

    init {
        val unique = LinkedHashMap<String, Int>(800)
        // Frequency tiers: core function words, daily verbs, messaging, work/tech, contractions
        addTier(unique, 1000, CORE_WORDS)
        addTier(unique, 820, DAILY_WORDS)
        addTier(unique, 680, WORK_AND_TECH_WORDS)
        addTier(unique, 560, EXTRA_VOCAB_WORDS)

        unique.entries.forEach { (word, freq) ->
            val entry = EnglishWordEntry(word = word, frequency = freq)
            exactMap[word.lowercase()] = entry
            byLength.getOrPut(word.length) { ArrayList() }.add(entry)
            insertIntoTrie(entry)
        }
        root.topCompletions.sortByDescending { it.frequency }
    }

    private fun addTier(target: MutableMap<String, Int>, baseFreq: Int, words: List<String>) {
        words.forEachIndexed { idx, raw ->
            val clean = raw.trim()
            if (clean.isNotEmpty()) {
                val score = (baseFreq - idx / 2).coerceAtLeast(100)
                val key = clean.lowercase()
                val prev = target[key]
                if (prev == null || score > prev) {
                    target[key] = score
                }
            }
        }
    }

    private fun insertIntoTrie(entry: EnglishWordEntry) {
        var node = root
        for (ch in entry.word.lowercase()) {
            node = node.children.getOrPut(ch) { TrieNode() }
            node.topCompletions.add(entry)
            if (node.topCompletions.size > 16) {
                node.topCompletions.sortByDescending { it.frequency }
                node.topCompletions.removeAt(node.topCompletions.lastIndex)
            }
        }
    }

    fun contains(word: String): Boolean = exactMap.containsKey(word.trim().lowercase())

    fun lookupExact(word: String): EnglishWordEntry? = exactMap[word.trim().lowercase()]

    fun searchPrefix(prefix: String, limit: Int = 5): List<EnglishWordEntry> {
        val clean = prefix.trim().lowercase()
        if (clean.isEmpty() || limit <= 0) return emptyList()
        var node: TrieNode = root
        for (ch in clean) {
            node = node.children[ch] ?: return emptyList()
        }
        return node.topCompletions
            .sortedWith(compareByDescending<EnglishWordEntry> { it.frequency }.thenBy { it.word.length })
            .take(limit)
    }

    fun candidatesAroundLength(length: Int, maxDelta: Int = 2): List<EnglishWordEntry> {
        if (length <= 0) return emptyList()
        val result = ArrayList<EnglishWordEntry>(128)
        for (len in (length - maxDelta).coerceAtLeast(1)..(length + maxDelta)) {
            byLength[len]?.let { result.addAll(it) }
        }
        return result
    }

    private companion object {
        val CORE_WORDS = listOf(
            "I", "you", "we", "they", "he", "she", "it", "the", "a", "an", "and", "or", "but",
            "to", "of", "in", "on", "at", "for", "with", "from", "by", "as", "is", "are", "was",
            "were", "am", "be", "been", "being", "have", "has", "had", "do", "does", "did",
            "will", "would", "can", "could", "should", "may", "might", "must", "shall",
            "that", "this", "these", "those", "there", "here", "what", "when", "where", "who",
            "why", "how", "which", "if", "so", "because", "then", "than", "very", "just",
            "not", "no", "yes", "ok", "okay", "please", "thanks", "thank", "sorry", "hello",
            "hi", "hey", "bye", "good", "great", "fine", "well", "better", "best", "more",
            "most", "some", "any", "all", "every", "other", "my", "your", "our", "their",
            "his", "her", "its", "me", "us", "them", "him", "going", "go", "goes", "went",
            "come", "coming", "came", "get", "getting", "got", "make", "making", "made",
            "know", "know", "think", "see", "look", "want", "need", "use", "find", "give",
            "tell", "work", "call", "try", "ask", "feel", "leave", "put", "keep", "let",
            "begin", "seem", "help", "talk", "turn", "start", "show", "hear", "play", "run",
            "move", "live", "believe", "bring", "happen", "write", "provide", "sit", "stand",
            "meet", "meeting", "today", "tomorrow", "yesterday", "now", "later", "soon",
            "time", "day", "night", "morning", "evening", "week", "month", "year", "home",
            "office", "school", "university", "family", "friend", "friends", "free", "busy",
        )

        val DAILY_WORDS = listOf(
            "about", "above", "accept", "access", "account", "across", "actually", "add", "address",
            "after", "again", "against", "agree", "ahead", "almost", "alone", "already", "also",
            "always", "amazing", "among", "amount", "answer", "anyone", "anything", "anyway",
            "anywhere", "appreciate", "around", "arrive", "arrived", "ask", "asked", "asking",
            "available", "avoid", "away", "awesome", "back", "bad", "beautiful", "became",
            "become", "before", "behind", "between", "big", "birthday", "book", "both", "box",
            "break", "breakfast", "brother", "build", "building", "buy", "cake", "called",
            "calling", "cannot", "car", "care", "careful", "case", "change", "check", "checked",
            "checking", "children", "city", "class", "clean", "clear", "clearly", "close",
            "coffee", "cold", "color", "complete", "confirm", "confirmed", "congratulations",
            "contact", "continue", "cool", "correct", "cost", "country", "couple", "course",
            "cover", "create", "credit", "current", "currently", "customer", "cut", "date",
            "deal", "decide", "decided", "deep", "definitely", "deliver", "delivery", "depend",
            "detail", "details", "different", "difficult", "dinner", "discuss", "done", "door",
            "down", "drink", "drive", "driving", "drop", "during", "each", "early", "easy",
            "eat", "eating", "either", "else", "email", "empty", "end", "enjoy", "enough",
            "enter", "even", "ever", "everyone", "everything", "example", "excellent", "excuse",
            "expect", "explain", "fast", "father", "feel", "feeling", "few", "finish", "finished",
            "first", "fix", "fixed", "flight", "follow", "food", "forget", "forgot", "forward",
            "found", "full", "fun", "funny", "future", "game", "girl", "glad", "glass", "god",
            "gone", "goodbye", "green", "group", "grow", "guess", "guide", "guy", "guys",
            "hand", "happy", "hard", "hate", "head", "health", "hear", "heard", "heart", "heavy",
            "helpful", "high", "hold", "hope", "hopefully", "hospital", "hot", "hour", "hours",
            "house", "however", "huge", "hundred", "hungry", "hurry", "idea", "important",
            "improve", "include", "info", "information", "inside", "instead", "interesting",
            "internet", "invite", "issue", "items", "job", "join", "joining", "journey", "kind",
            "kitchen", "knew", "known", "language", "large", "last", "late", "laugh", "learn",
            "learning", "least", "left", "less", "letter", "life", "light", "like", "likely",
            "line", "link", "list", "listen", "little", "local", "location", "long", "longer",
            "looking", "looks", "lose", "lost", "lot", "lots", "love", "loved", "lovely",
            "low", "luck", "lunch", "mainly", "many", "market", "matter", "maybe", "mean",
            "meaning", "means", "message", "messages", "middle", "mind", "minute", "minutes",
            "miss", "missed", "missing", "mistake", "moment", "money", "mother", "music",
            "name", "names", "near", "nearly", "necessary", "never", "new", "news", "next",
            "nice", "nobody", "normal", "nothing", "notice", "number", "numbers", "offer",
            "often", "old", "once", "only", "open", "opened", "option", "order", "ordered",
            "outside", "over", "own", "page", "paper", "parent", "parents", "park", "part",
            "party", "pass", "past", "pay", "payment", "people", "perfect", "perhaps", "person",
            "personal", "phone", "photo", "photos", "pick", "picture", "place", "plan", "plans",
            "play", "playing", "point", "possible", "possibly", "post", "power", "prepare",
            "present", "pretty", "price", "private", "probably", "problem", "problems",
            "product", "promise", "protect", "public", "pull", "push", "question", "questions",
            "quick", "quickly", "quiet", "quite", "rain", "reach", "reached", "read", "reading",
            "ready", "real", "really", "reason", "receive", "received", "recent", "recently",
            "recommend", "red", "remember", "reply", "report", "request", "respect", "rest",
            "result", "results", "return", "review", "right", "road", "room", "safe", "said",
            "same", "save", "saved", "saying", "says", "schedule", "screen", "search", "second",
            "secure", "security", "seem", "seems", "seen", "self", "send", "sending", "sent",
            "serious", "service", "session", "several", "share", "shared", "short", "shown",
            "shows", "side", "sign", "simple", "simply", "since", "sister", "situation", "sleep",
            "sleeping", "slow", "small", "smart", "smile", "social", "someone", "something",
            "sometimes", "somewhere", "sound", "sounds", "speak", "special", "spend", "spent",
            "start", "started", "starting", "state", "stay", "staying", "still", "stop", "stopped",
            "store", "story", "street", "strong", "study", "studying", "stuff", "style", "subject",
            "success", "sudden", "suddenly", "suggest", "suggestion", "suggestions", "summer",
            "super", "support", "sure", "surely", "surprise", "sweet", "system", "table", "take",
            "taken", "taking", "talk", "talking", "tea", "teach", "teacher", "team", "text",
            "thankful", "thing", "things", "thinking", "thought", "three", "through", "throw",
            "ticket", "tight", "tired", "title", "together", "told", "tonight", "too", "took",
            "top", "total", "touch", "toward", "town", "track", "traffic", "train", "travel",
            "tree", "trip", "true", "truly", "trust", "truth", "trying", "two", "type", "typing",
            "understand", "understood", "until", "update", "updated", "upload", "urgent",
            "useful", "user", "users", "usual", "usually", "vacation", "valid", "value",
            "verify", "version", "video", "view", "visit", "wait", "waiting", "wake", "walk",
            "walking", "wanted", "warm", "watch", "watching", "water", "way", "weather", "website",
            "welcome", "white", "whole", "whose", "wide", "wife", "husband", "window", "without",
            "woman", "women", "wonder", "wonderful", "word", "words", "working", "works", "world",
            "worry", "worried", "worse", "worst", "worth", "write", "writing", "written", "wrong",
            "wrote", "year", "years", "young", "yourself",
        )

        val WORK_AND_TECH_WORDS = listOf(
            "activity", "adapter", "admin", "android", "api", "app", "application", "architecture",
            "array", "async", "attachment", "audio", "auth", "authentication", "autocorrect",
            "backend", "backup", "battery", "benchmark", "branch", "browser", "buffer", "bug",
            "cache", "calendar", "callisto", "camera", "cancel", "candidate", "candidates",
            "caption", "certificate", "chat", "chrome", "class", "client", "cloud", "code",
            "coding", "collection", "column", "commit", "committed", "compile", "compose",
            "component", "computer", "config", "configuration", "connect", "connection",
            "console", "context", "controller", "crash", "create", "cursor", "custom",
            "customize", "dashboard", "data", "database", "datastore", "debug", "default",
            "delete", "demo", "deploy", "design", "desktop", "developer", "device", "dialog",
            "dictionary", "display", "document", "domain", "download", "draft", "edit", "editor",
            "engine", "engineer", "error", "event", "export", "feature", "feedback", "field",
            "file", "filter", "flow", "folder", "font", "format", "framework", "function",
            "gradle", "grammar", "graph", "haptic", "hardware", "header", "height", "hilt",
            "history", "icon", "import", "index", "input", "install", "integration", "interface",
            "java", "json", "keyboard", "kotlin", "language", "laptop", "layout", "library",
            "lifecycle", "lint", "local", "login", "logcat", "manager", "manifest", "margin",
            "memory", "merge", "message", "method", "mobile", "mode", "model", "module",
            "monitor", "network", "node", "notification", "offline", "onboarding", "online",
            "package", "padding", "password", "pattern", "performance", "permission", "phonetic",
            "pixel", "plugin", "pointer", "prediction", "preference", "preferences", "preview",
            "privacy", "process", "profile", "project", "provider", "query", "queue", "refactor",
            "release", "remote", "render", "repository", "request", "response", "restore",
            "review", "room", "route", "runtime", "sample", "schema", "scope", "scroll", "sdk",
            "search", "select", "selection", "server", "service", "session", "settings",
            "shift", "sinhala", "size", "slider", "software", "source", "spacebar", "spacing",
            "splash", "state", "storage", "stream", "string", "studio", "submit", "suggestion",
            "switch", "sync", "syntax", "target", "task", "template", "test", "testing", "theme",
            "thread", "timeout", "token", "toolbar", "touch", "trie", "unicode", "unit", "upload",
            "url", "usage", "user", "validation", "value", "version", "view", "viewmodel", "width",
            "window", "workflow", "workspace", "xml",
        )

        val EXTRA_VOCAB_WORDS = listOf(
            "I'm", "you're", "we're", "they're", "it's", "that's", "there's", "here's",
            "don't", "doesn't", "didn't", "can't", "couldn't", "won't", "wouldn't", "shouldn't",
            "isn't", "aren't", "wasn't", "weren't", "haven't", "hasn't", "hadn't", "I've",
            "you've", "we've", "they've", "I'll", "you'll", "we'll", "they'll", "he'll",
            "she'll", "let's", "who's", "what's", "where's", "when's", "how's",
            "colombo", "kandy", "galle", "sri", "lanka",
        )
    }
}
