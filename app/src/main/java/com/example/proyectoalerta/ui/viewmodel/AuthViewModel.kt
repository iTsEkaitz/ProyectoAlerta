package com.example.proyectoalerta.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestore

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
                    val errorMessage = when (task.exception) {
                        is FirebaseAuthInvalidUserException -> "Usuario no encontrado"
                        is FirebaseAuthInvalidCredentialsException -> "Credenciales inválidas. Verifica tu correo y contraseña"
                        is FirebaseNetworkException -> "Error de conexión. Verifica tu acceso a internet"
                        else -> task.exception?.localizedMessage ?: "Error al iniciar sesión"
                    }
                    onError(errorMessage)
                }
            }
    }

    fun register(
        email: String,
        password: String,
        confirmPassword: String,
        fullName: String,
        username: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val trimmedEmail = email.trim()
        val trimmedFullName = fullName.trim()
        val trimmedUsername = username.trim()

        if (trimmedFullName.isEmpty() || trimmedEmail.isEmpty() || trimmedUsername.isEmpty() || password.isEmpty() || confirmPassword.isEmpty()) {
            onError("Por favor, completa todos los campos")
            return
        }

        if (password != confirmPassword) {
            onError("Las contraseñas no coinciden")
            return
        }

        if (password.length < 8) {
            onError("La contraseña debe tener al menos 8 caracteres")
            return
        }

        val auth = firebaseAuth ?: runCatching { FirebaseAuth.getInstance() }.getOrNull()
        if (auth == null) {
            onError("Firebase no está inicializado. Verifica el archivo google-services.json.")
            return
        }

        auth.createUserWithEmailAndPassword(trimmedEmail, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val uid = auth.currentUser?.uid ?: ""
                    val db = FirebaseFirestore.getInstance()

                    // Crear grupo por defecto para el usuario recién registrado
                    val groupRef = db.collection("groups").document()
                    val groupId = groupRef.id
                    val groupCode = "FAM-${(1000..9999).random()}"
                    val groupData = mapOf(
                        "nombreGrupo" to "Familia $trimmedFullName",
                        "creadorId" to uid,
                        "codigo" to groupCode,
                        "members" to listOf(uid)
                    )

                    groupRef.set(groupData)
                        .addOnSuccessListener {
                            val userData = mapOf(
                                "uid" to uid,
                                "nombre" to trimmedFullName,
                                "email" to trimmedEmail,
                                "misGrupos" to listOf(groupId)
                            )
                            db.collection("usuarios").document(uid).set(userData)
                                .addOnCompleteListener { onSuccess() }
                        }
                        .addOnFailureListener {
                            val userData = mapOf(
                                "uid" to uid,
                                "nombre" to trimmedFullName,
                                "email" to trimmedEmail,
                                "misGrupos" to emptyList<String>()
                            )
                            db.collection("usuarios").document(uid).set(userData)
                                .addOnCompleteListener { onSuccess() }
                        }
                } else {
                    val errorMessage = when (task.exception) {
                        is FirebaseAuthUserCollisionException -> "El correo ya está registrado"
                        is FirebaseAuthWeakPasswordException -> "La contraseña es muy débil"
                        is FirebaseAuthInvalidCredentialsException -> "El formato del correo electrónico no es válido"
                        is FirebaseNetworkException -> "Error de conexión. Verifica tu acceso a internet"
                        else -> task.exception?.localizedMessage ?: "Error al registrar la cuenta"
                    }
                    onError(errorMessage)
                }
            }
    }

    fun sendPasswordReset(
        email: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val trimmedEmail = email.trim()
        if (trimmedEmail.isEmpty()) {
            onError("Por favor, ingresa tu correo electrónico")
            return
        }

        val auth = firebaseAuth ?: runCatching { FirebaseAuth.getInstance() }.getOrNull()
        if (auth == null) {
            onError("Firebase no está inicializado. Verifica el archivo google-services.json.")
            return
        }

        auth.sendPasswordResetEmail(trimmedEmail)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onSuccess()
                } else {
                    val errorMessage = when (task.exception) {
                        is FirebaseAuthInvalidUserException -> "No hay cuenta con ese correo"
                        is FirebaseAuthInvalidCredentialsException -> "El formato del correo electrónico no es válido"
                        is FirebaseNetworkException -> "Error de conexión. Verifica tu acceso a internet"
                        else -> task.exception?.localizedMessage ?: "Error al enviar el correo de recuperación"
                    }
                    onError(errorMessage)
                }
            }
    }
}
