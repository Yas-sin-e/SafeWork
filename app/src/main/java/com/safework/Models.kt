package com.safework

val ZONES = listOf("Zone A", "Zone B", "Zone C", "Zone D")

enum class Role { OUVRIER, RESPONSABLE }

enum class TypeDanger(val label: String) {
    CHUTE("Chute de hauteur"), ELECTRIQUE("Risque électrique"), INCENDIE("Incendie"),
    FUITE("Fuite"), EPI_MANQUANT("EPI manquant"), ENCOMBREMENT("Encombrement / câbles"), AUTRE("Autre");

    companion object {
        fun of(s: String?) = values().firstOrNull { it.name == s?.trim()?.uppercase() } ?: AUTRE
    }
}

enum class Gravite(val label: String, val color: Int) {
    FAIBLE("Faible", 0xFF4CAF50.toInt()),
    MOYENNE("Moyenne", 0xFFFBC02D.toInt()),
    ELEVEE("Élevée", 0xFFFF6D00.toInt()),
    CRITIQUE("Critique", 0xFFD32F2F.toInt());

    companion object {
        fun of(s: String?) = values().firstOrNull { it.name == s?.trim()?.uppercase() } ?: MOYENNE
    }
}

// L'ordre compte : ordinal = position dans la frise
enum class Statut(val label: String, val color: Int) {
    OUVERT("Ouvert", 0xFF4ADE80.toInt()),
    EN_TRAITEMENT("En cours", 0xFFFF9100.toInt()),
    CLOS("Clos", 0xFF9FB0C8.toInt());

    companion object {
        fun of(s: String?) = values().firstOrNull { it.name == s } ?: OUVERT
    }
}

data class User(val id: Long, val nom: String, val email: String, val role: Role)

data class Incident(
    val id: Long = 0,
    val type: String = TypeDanger.AUTRE.name,
    val gravite: String = Gravite.MOYENNE.name,
    val description: String = "",
    val photoPath: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val zone: String = ZONES[0],
    val statut: String = Statut.OUVERT.name,
    val dateCreation: Long = System.currentTimeMillis(),
    val dateCloture: Long = 0,
    val idAuteur: Long = 0,
    val analyseIa: String = "",      // réponse brute de l'IA (traçabilité)
    val valide: Boolean = false,     // l'utilisateur a vu / validé la proposition IA
    val actionIa: String = "",       // suggestion d'action corrective
    val assigneA: String = "",
    val echeance: String = "",
    val preuvePath: String = ""
)

data class Stats(
    val total: Int,
    val parZone: List<Pair<String, Int>>,
    val parGravite: List<Pair<Gravite, Int>>,
    val tempsMoyenH: Double,
    val pctResolus: Int,
    val ouverts: Int
)
