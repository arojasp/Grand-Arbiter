package es.alejandro.grandarbiter.domain.model.quickrefs

/**
 * What a quick reference holds, for its subtitle in the list: its rule numbers in document order,
 * with three or more consecutive rules as one range ("613.1–613.4, 613.6–613.8"). It says what is
 * inside, not the order the judge chose. Pure, unit-tested.
 */
object RuleSummary {

    /** [numbers] as stored ("613.4", "613.1"…), any order; duplicates count once. */
    fun of(numbers: List<String>): String {
        val sorted = numbers.distinct().sortedWith(NUMBER_ORDER)
        val runs = mutableListOf<MutableList<String>>()
        for (n in sorted) {
            val run = runs.lastOrNull()
            if (run != null && follows(run.last(), n)) run += n else runs += mutableListOf(n)
        }
        return runs.flatMap { run -> if (run.size >= 3) listOf("${run.first()}–${run.last()}") else run }.joinToString(", ")
    }

    /** "613.2" follows "613.1": same parent, last part one more. Subrules ("613.1a") never do. */
    internal fun follows(a: String, b: String): Boolean {
        val pa = a.split('.')
        val pb = b.split('.')
        if (pa.size != pb.size || pa.dropLast(1) != pb.dropLast(1)) return false
        val x = pa.last().toIntOrNull() ?: return false
        val y = pb.last().toIntOrNull() ?: return false
        return y == x + 1
    }

    /** Document order: "613.2" < "613.10" < "614.1"; "613.1" < "613.1a" < "613.1b" < "613.2". */
    internal val NUMBER_ORDER = Comparator<String> { a, b ->
        val pa = a.split('.')
        val pb = b.split('.')
        for (i in 0 until minOf(pa.size, pb.size)) {
            val c = comparePart(pa[i], pb[i])
            if (c != 0) return@Comparator c
        }
        pa.size.compareTo(pb.size)
    }

    private fun comparePart(a: String, b: String): Int {
        val na = a.takeWhile { it.isDigit() }
        val nb = b.takeWhile { it.isDigit() }
        if (na.isNotEmpty() && nb.isNotEmpty()) {
            val c = na.toBigInteger().compareTo(nb.toBigInteger())
            if (c != 0) return c
            return a.drop(na.length).compareTo(b.drop(nb.length))
        }
        return a.compareTo(b)
    }
}
