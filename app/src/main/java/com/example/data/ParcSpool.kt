package com.example.data

/** État d'un spool, déduit uniquement des joints importés (jamais du TMT ni de la release, absents de l'app). */
enum class ParcStatus(val label: String) {
    REPAIR("À réparer"),
    PENDING_NDT("CND en attente"),
    IN_PROGRESS("En cours"),
    NO_OPEN_POINT("Aucun point ouvert")
}

data class ParcSpool(
    val isoNumber: String,
    val spoolNumber: String,
    val joints: List<WeldJoint>
) {
    val key: String = "${isoNumber.uppercase()}|${spoolNumber.uppercase()}"
    val repairCount: Int = joints.count { it.isRepairRequired }
    val pendingNdtCount: Int = joints.count { !it.isRepairRequired && it.isPendingNdt }

    val status: ParcStatus = when {
        repairCount > 0 -> ParcStatus.REPAIR
        pendingNdtCount > 0 -> ParcStatus.PENDING_NDT
        joints.any { it.status != "COMPLETED" } -> ParcStatus.IN_PROGRESS
        else -> ParcStatus.NO_OPEN_POINT
    }
}

object ParcSpools {
    private val NUMBER = Regex("\\d+")
    private val SPACES = Regex("\\s+")

    fun fromWelds(welds: List<WeldJoint>): List<ParcSpool> = welds
        .groupBy { it.isoNumber.trim().uppercase() to it.spoolNumber.trim().uppercase() }
        .map { (_, joints) ->
            ParcSpool(
                isoNumber = joints.first().isoNumber.trim(),
                spoolNumber = joints.first().spoolNumber.trim(),
                joints = joints.sortedBy { it.jointNumber }
            )
        }
        .sortedBy { it.key }

    /**
     * « 539 3 7 » : fin du repère (ligne, feuille, spool), sans tenir compte des zéros de tête.
     * Autre texte : chaque mot doit figurer dans l'isométrie ou le spool.
     */
    fun matches(spool: ParcSpool, query: String): Boolean {
        val words = query.trim().uppercase().split(SPACES).filter { it.isNotEmpty() }
        if (words.isEmpty()) return true
        val label = "${spool.isoNumber} ${spool.spoolNumber}".uppercase()
        if (words.size > 1 && words.all { word -> word.all { it in '0'..'9' } }) {
            val numbers = NUMBER.findAll(label).map { normalize(it.value) }.toList()
            return numbers.takeLast(words.size) == words.map(::normalize)
        }
        return words.all { it in label }
    }

    private fun normalize(number: String): String = number.trimStart('0').ifEmpty { "0" }
}
