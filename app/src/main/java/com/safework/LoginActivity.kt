package com.safework

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import com.safework.databinding.ActivityLoginBinding

class LoginActivity : BaseActivity() {
    private var role = Role.OUVRIER

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Session.restore(this)) { goHome(); return }

        val b = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(b.root)
        val db = SafeWorkDb.get(this)

        fun refreshRole() {
            b.roleOuvrier.setTextColor(if (role == Role.OUVRIER) ORANGE else 0xFF9FB0C8.toInt())
            b.roleResp.setTextColor(if (role == Role.RESPONSABLE) ORANGE else 0xFF9FB0C8.toInt())
        }
        refreshRole()
        b.roleOuvrier.setOnClickListener { role = Role.OUVRIER; refreshRole() }
        b.roleResp.setOnClickListener { role = Role.RESPONSABLE; refreshRole() }

        b.btnLogin.setOnClickListener {
            val u = db.login(b.etEmail.text.toString(), b.etPassword.text.toString())
            if (u == null) toast("Email ou mot de passe incorrect") else { Session.save(this, u); goHome() }
        }

        b.btnRegister.setOnClickListener {
            val email = b.etEmail.text.toString().trim().lowercase()
            val pwd = b.etPassword.text.toString()
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches() || pwd.length < 4) {
                toast("Email valide et mot de passe de 4 caractères minimum"); return@setOnClickListener
            }
            if (db.emailExists(email)) { toast("Ce compte existe déjà"); return@setOnClickListener }
            val nom = email.substringBefore("@").replaceFirstChar { it.uppercase() }
            val id = db.addUser(nom, email, pwd, role)
            Session.save(this, User(id, nom, email, role))
            goHome()
        }
    }

    private fun goHome() {
        startActivity(Intent(this, HomeActivity::class.java))
        finish()
    }
}
