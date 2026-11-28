package com.safework

import android.content.Context

object Session {
    var user: User? = null

    private fun prefs(c: Context) = c.getSharedPreferences("safework", Context.MODE_PRIVATE)

    fun save(c: Context, u: User) { user = u; prefs(c).edit().putLong("uid", u.id).apply() }

    fun restore(c: Context): Boolean {
        if (user != null) return true
        val id = prefs(c).getLong("uid", -1)
        if (id < 0) return false
        user = SafeWorkDb.get(c).getUser(id)
        return user != null
    }

    fun logout(c: Context) { user = null; prefs(c).edit().clear().apply() }
}
