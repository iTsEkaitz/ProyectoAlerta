package com.example.proyectoalerta.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException

/**
 * ViewModel encargado de la autenticación con Firebase.
 *
 * Cumplimiento con la norma ISO 27400 (Seguridad en IoT y aplicaciones móviles):
 * - La contraseña no se almacena en SharedPreferences, Base de Datos local ni en variables persistentes.
 * - La contraseña se transmite únicamente de forma efímera y cifrada hacia Firebase Authentication.
 * - No se implementa almacenamiento de credenciales en texto plano.
 */
class AuthViewModel(
    private val firebaseAuth: FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull()
) : ViewModel() {

    fun login(
        email: String,
        password: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val trimmedEmail = email.trim()

        if (trimmedEmail.isEmpty() || password.isEmpty()) {
            onError("Por favor, completa todos los campos")
            return
        }

        val auth = firebaseAuth ?: runCatching { FirebaseAuth.getInstance() }.getOrNull()
        if (auth == null) {
            onError("Firebase no está inicializado. Verifica el archivo google-services.json.")
            return
        }

        auth.signInWithEmailAndPassword(trimmedEmail, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onSuccess()
                } else {
                    val exception = task.exception
                    val errorMessage = when (exception) {
                        is FirebaseAuthInvalidUserException -> "Usuario no encontrado"
                        is FirebaseAuthInvalidCredentialsException -> "Credenciales inválidas. Verifica tu correo y contraseña"
                        is FirebaseNetworkException -> "Error de conexión. Verifica tu acceso a internet"
                        else -> exception?.localizedMessage ?: "Error al iniciar sesión"
                    }
                    onError(errorMessage)
                }
            }
    }
}
