package com.safework

import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/** Gère les barres système (encoche, clavier) pour tous les écrans. */
abstract class BaseActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        // Android peut tuer l'appli en arrière-plan (ex. pendant la prise de photo) : on recharge l'utilisateur.
        Session.restore(this)
        super.onCreate(savedInstanceState)
    }

    override fun setContentView(view: View) {
        super.setContentView(view)
        ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
            val i = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime()
            )
            v.setPadding(i.left, i.top, i.right, i.bottom)
            insets
        }
    }

    fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_SHORT).show()
}
