package com.safework

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.DatabaseUtils
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.security.MessageDigest

/** Toute la base SQLite de l'application (utilisateurs + incidents). */
class SafeWorkDb(ctx: Context, name: String? = "safework.db") : SQLiteOpenHelper(ctx, name, null, 1) {

    companion object {
        @Volatile private var inst: SafeWorkDb? = null
        fun get(c: Context): SafeWorkDb =
            inst ?: synchronized(this) { inst ?: SafeWorkDb(c.applicationContext).also { inst = it } }

        fun hash(s: String): String =
            MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE users(id INTEGER PRIMARY KEY AUTOINCREMENT, nom TEXT, " +
                "email TEXT UNIQUE, password TEXT, role TEXT)"
        )
        db.execSQL(
            "CREATE TABLE incidents(id INTEGER PRIMARY KEY AUTOINCREMENT, type TEXT, gravite TEXT, " +
                "description TEXT, photo_path TEXT, latitude REAL, longitude REAL, zone TEXT, statut TEXT, " +
                "date_creation INTEGER, date_cloture INTEGER, id_auteur INTEGER, analyse_ia TEXT, " +
                "valide INTEGER, action_ia TEXT, assigne_a TEXT, echeance TEXT, preuve_path TEXT)"
        )
        seed(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, o: Int, n: Int) {
        db.execSQL("DROP TABLE IF EXISTS incidents")
        db.execSQL("DROP TABLE IF EXISTS users")
        onCreate(db)
    }

    /** Données de démonstration : comptes + 16 incidents pour que le dashboard soit parlant. */
    private fun seed(db: SQLiteDatabase) {
        insertUser(db, "Marc", "marc@safework.com", "1234", Role.OUVRIER)          // id 1
        insertUser(db, "Sophie", "chef@safework.com", "1234", Role.RESPONSABLE)    // id 2
        insertUser(db, "Jean Dupont", "jean@safework.com", "1234", Role.OUVRIER)   // id 3
        val now = System.currentTimeMillis()
        val h = 3_600_000L
        val types = TypeDanger.values()
        for (i in 0 until 16) {
            val statut = when (i % 4) { 0 -> Statut.CLOS; 1 -> Statut.OUVERT; 2 -> Statut.EN_TRAITEMENT; else -> Statut.CLOS }
            val created = now - (i * 9 + 3) * h
            insert(
                db, Incident(
                    type = types[i % types.size].name,
                    gravite = Gravite.values()[(i * 3) % 4].name,
                    description = "Incident d'exemple n°${i + 1}",
                    zone = ZONES[i % 4],
                    statut = statut.name,
                    dateCreation = created,
                    dateCloture = if (statut == Statut.CLOS) created + (6 + i) * h else 0,
                    idAuteur = 1,
                    assigneA = if (statut != Statut.OUVERT) "Jean Dupont" else ""
                )
            )
        }
    }

    // ---------- Utilisateurs ----------
    private fun insertUser(db: SQLiteDatabase, nom: String, email: String, pwd: String, role: Role): Long =
        db.insert("users", null, ContentValues().apply {
            put("nom", nom); put("email", email.trim().lowercase()); put("password", hash(pwd)); put("role", role.name)
        })

    fun addUser(nom: String, email: String, pwd: String, role: Role) = insertUser(writableDatabase, nom, email, pwd, role)

    fun emailExists(email: String): Boolean =
        DatabaseUtils.queryNumEntries(readableDatabase, "users", "email=?", arrayOf(email.trim().lowercase())) > 0

    private fun Cursor.toUser() = User(getLong(0), getString(1), getString(2), Role.valueOf(getString(3)))

    fun login(email: String, pwd: String): User? =
        readableDatabase.rawQuery(
            "SELECT id,nom,email,role FROM users WHERE email=? AND password=?",
            arrayOf(email.trim().lowercase(), hash(pwd))
        ).use { if (it.moveToFirst()) it.toUser() else null }

    fun getUser(id: Long): User? =
        readableDatabase.rawQuery("SELECT id,nom,email,role FROM users WHERE id=?", arrayOf(id.toString()))
            .use { if (it.moveToFirst()) it.toUser() else null }

    fun getUsers(): List<User> =
        readableDatabase.rawQuery("SELECT id,nom,email,role FROM users ORDER BY nom", null).use { c ->
            val l = mutableListOf<User>(); while (c.moveToNext()) l += c.toUser(); l
        }

    // ---------- Incidents ----------
    private fun Incident.values() = ContentValues().apply {
        put("type", type); put("gravite", gravite); put("description", description); put("photo_path", photoPath)
        put("latitude", latitude); put("longitude", longitude); put("zone", zone); put("statut", statut)
        put("date_creation", dateCreation); put("date_cloture", dateCloture); put("id_auteur", idAuteur)
        put("analyse_ia", analyseIa); put("valide", if (valide) 1 else 0); put("action_ia", actionIa)
        put("assigne_a", assigneA); put("echeance", echeance); put("preuve_path", preuvePath)
    }

    private fun insert(db: SQLiteDatabase, i: Incident) = db.insert("incidents", null, i.values())

    fun insertIncident(i: Incident) = insert(writableDatabase, i)

    private fun Cursor.toIncident(): Incident {
        fun s(n: String) = getString(getColumnIndexOrThrow(n)) ?: ""
        fun l(n: String) = getLong(getColumnIndexOrThrow(n))
        fun d(n: String) = getDouble(getColumnIndexOrThrow(n))
        return Incident(
            l("id"), s("type"), s("gravite"), s("description"), s("photo_path"), d("latitude"), d("longitude"),
            s("zone"), s("statut"), l("date_creation"), l("date_cloture"), l("id_auteur"), s("analyse_ia"),
            l("valide") == 1L, s("action_ia"), s("assigne_a"), s("echeance"), s("preuve_path")
        )
    }

    fun getIncidents(statut: String? = null, gravite: String? = null, zone: String? = null, auteur: Long? = null): List<Incident> {
        val where = mutableListOf<String>(); val args = mutableListOf<String>()
        statut?.let { where += "statut=?"; args += it }
        gravite?.let { where += "gravite=?"; args += it }
        zone?.let { where += "zone=?"; args += it }
        auteur?.let { where += "id_auteur=?"; args += it.toString() }
        return readableDatabase.query(
            "incidents", null,
            if (where.isEmpty()) null else where.joinToString(" AND "),
            if (args.isEmpty()) null else args.toTypedArray(),
            null, null, "date_creation DESC"
        ).use { c -> val l = mutableListOf<Incident>(); while (c.moveToNext()) l += c.toIncident(); l }
    }

    fun getIncident(id: Long): Incident? =
        readableDatabase.query("incidents", null, "id=?", arrayOf(id.toString()), null, null, null)
            .use { if (it.moveToFirst()) it.toIncident() else null }

    private fun update(id: Long, v: ContentValues) =
        writableDatabase.update("incidents", v, "id=?", arrayOf(id.toString()))

    fun assign(id: Long, assignee: String, echeance: String) = update(id, ContentValues().apply {
        put("assigne_a", assignee); put("echeance", echeance); put("statut", Statut.EN_TRAITEMENT.name)
    })

    fun close(id: Long, proofPath: String) = update(id, ContentValues().apply {
        put("preuve_path", proofPath); put("statut", Statut.CLOS.name); put("date_cloture", System.currentTimeMillis())
    })

    fun setActionIa(id: Long, txt: String) = update(id, ContentValues().apply { put("action_ia", txt) })

    fun countOpen(): Long = DatabaseUtils.queryNumEntries(readableDatabase, "incidents", "statut=?", arrayOf(Statut.OUVERT.name))

    // ---------- Statistiques du dashboard ----------
    fun stats(): Stats {
        val all = getIncidents()
        val clos = all.filter { it.statut == Statut.CLOS.name && it.dateCloture > 0 }
        val avg = if (clos.isEmpty()) 0.0 else clos.map { (it.dateCloture - it.dateCreation) / 3_600_000.0 }.average()
        return Stats(
            total = all.size,
            parZone = ZONES.map { z -> z to all.count { it.zone == z } },
            parGravite = Gravite.values().map { g -> g to all.count { it.gravite == g.name } },
            tempsMoyenH = avg,
            pctResolus = if (all.isEmpty()) 0 else clos.size * 100 / all.size,
            ouverts = all.count { it.statut == Statut.OUVERT.name }
        )
    }
}
