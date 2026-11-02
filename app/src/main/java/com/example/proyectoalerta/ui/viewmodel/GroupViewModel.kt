package com.example.proyectoalerta.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MemberInfo(
    val uid: String,
    val nombre: String,
    val email: String,
    val esCreador: Boolean
)

data class GroupUiState(
    val grupoId: String = "",
    val nombreGrupo: String = "Familia Rivera",
    val codigoGrupo: String = "RIV-8K2M",
    val creadorId: String = "",
    val esCreador: Boolean = false,
    val miembros: List<MemberInfo> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class GroupViewModel(
    private val firestore: FirebaseFirestore? = runCatching { FirebaseFirestore.getInstance() }.getOrNull(),
    private val auth: FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull()
) : ViewModel() {

    private val _uiState = MutableStateFlow(GroupUiState())
    val uiState: StateFlow<GroupUiState> = _uiState.asStateFlow()

    private var groupListener: ListenerRegistration? = null

    init {
        listenToUserGroup()
    }

    fun listenToUserGroup() {
        val db = firestore ?: runCatching { FirebaseFirestore.getInstance() }.getOrNull()
        val currentUid = auth?.currentUser?.uid ?: runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()

        if (db == null || currentUid == null) {
            // Estado por defecto en caso de no haber sesión activa todavía
            _uiState.value = _uiState.value.copy(
                miembros = listOf(
                    MemberInfo("mock_1", "Ana Rivera", "ana.rivera@correo.com", true),
                    MemberInfo("mock_2", "Carlos Rivera", "carlos.rivera@correo.com", false),
                    MemberInfo("mock_3", "Lucía Rivera", "lucia.rivera@correo.com", false),
                    MemberInfo("mock_4", "Miguel Rivera", "miguel.rivera@correo.com", false)
                ),
                esCreador = true
            )
            return
        }

        _uiState.value = _uiState.value.copy(isLoading = true)

        // Escucha en tiempo real el grupo al que pertenece el usuario (donde su UID está en el array "miembros")
        groupListener?.remove()
        groupListener = db.collection("grupos")
            .whereArrayContains("miembros", currentUid)
            .limit(1)
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = "Error al cargar grupo: ${error.localizedMessage}"
                    )
                    return@addSnapshotListener
                }

                if (snapshots != null && !snapshots.isEmpty) {
                    val doc = snapshots.documents[0]
                    val grupoId = doc.id
                    val nombreGrupo = doc.getString("nombre") ?: "Familia"
                    val codigo = doc.getString("codigo") ?: "SIN-CODIGO"
                    val creadorId = doc.getString("creadorId") ?: ""
                    val miembrosUids = (doc.get("miembros") as? List<*>)?.filterIsInstance<String>() ?: listOf(currentUid)
                    val esCreador = creadorId == currentUid

                    // Cargar detalles de los miembros desde la colección "usuarios"
                    fetchMembersDetails(
                        db = db,
                        uids = miembrosUids,
                        creadorId = creadorId,
                        grupoId = grupoId,
                        nombreGrupo = nombreGrupo,
                        codigo = codigo,
                        esCreador = esCreador
                    )
                } else {
                    // Si el usuario no tiene grupo creado aún, auto-crear uno inicial
                    createDefaultGroupForUser(db, currentUid)
                }
            }
    }

    private fun createDefaultGroupForUser(db: FirebaseFirestore, currentUid: String) {
        val currentUser = auth?.currentUser
        val userEmail = currentUser?.email ?: ""
        val displayName = currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Mi Familia"
        val code = "FAM-${currentUid.take(4).uppercase()}"

        // Asegurar que el usuario exista en "usuarios"
        db.collection("usuarios").document(currentUid).set(
            hashMapOf(
                "uid" to currentUid,
                "email" to userEmail,
                "nombre" to displayName,
                "fechaRegistro" to Timestamp.now()
            )
        )

        val newGroup = hashMapOf(
            "nombre" to "Familia $displayName",
            "codigo" to code,
            "creadorId" to currentUid,
            "creadorNombre" to displayName,
            "miembros" to listOf(currentUid),
            "fechaCreacion" to Timestamp.now()
        )

        db.collection("grupos").add(newGroup)
            .addOnFailureListener {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "No se pudo crear el grupo familiar"
                )
            }
    }

    private fun fetchMembersDetails(
        db: FirebaseFirestore,
        uids: List<String>,
        creadorId: String,
        grupoId: String,
        nombreGrupo: String,
        codigo: String,
        esCreador: Boolean
    ) {
        if (uids.isEmpty()) {
            _uiState.value = _uiState.value.copy(
                grupoId = grupoId,
                nombreGrupo = nombreGrupo,
                codigoGrupo = codigo,
                creadorId = creadorId,
                esCreador = esCreador,
                miembros = emptyList(),
                isLoading = false
            )
            return
        }

        db.collection("usuarios")
            .whereIn("uid", uids.take(10)) // Firestore soporta hasta 10/30 en whereIn
            .get()
            .addOnSuccessListener { querySnap ->
                val memberMap = querySnap.documents.associateBy { it.getString("uid") ?: it.id }

                val memberList = uids.map { uid ->
                    val userDoc = memberMap[uid]
                    val nombre = userDoc?.getString("nombre")
                        ?: if (uid == creadorId) "Creador del grupo" else "Miembro familiar"
                    val email = userDoc?.getString("email") ?: ""
                    MemberInfo(
                        uid = uid,
                        nombre = nombre,
                        email = email,
                        esCreador = (uid == creadorId)
                    )
                }

                _uiState.value = _uiState.value.copy(
                    grupoId = grupoId,
                    nombreGrupo = nombreGrupo,
                    codigoGrupo = codigo,
                    creadorId = creadorId,
                    esCreador = esCreador,
                    miembros = memberList,
                    isLoading = false
                )
            }
            .addOnFailureListener {
                // Fallback con uids simples
                val fallbackList = uids.map { uid ->
                    MemberInfo(
                        uid = uid,
                        nombre = if (uid == creadorId) "Tú · Creadora" else "Miembro ($uid)",
                        email = "",
                        esCreador = (uid == creadorId)
                    )
                }
                _uiState.value = _uiState.value.copy(
                    grupoId = grupoId,
                    nombreGrupo = nombreGrupo,
                    codigoGrupo = codigo,
                    creadorId = creadorId,
                    esCreador = esCreador,
                    miembros = fallbackList,
                    isLoading = false
                )
            }
    }

    /**
     * Busca al usuario por correo electrónico en Firestore y lo añade al grupo.
     * Solo debe ser ejecutado por el creador.
     */
    fun addMemberByEmail(
        email: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val trimmedEmail = email.trim()
        if (trimmedEmail.isEmpty()) {
            onError("Por favor, ingresa un correo electrónico")
            return
        }

        val db = firestore ?: runCatching { FirebaseFirestore.getInstance() }.getOrNull()
        val currentGrupoId = _uiState.value.grupoId

        if (db == null || currentGrupoId.isBlank()) {
            onError("Grupo no disponible o base de datos sin inicializar")
            return
        }

        if (!_uiState.value.esCreador) {
            onError("Solo el creador del grupo puede agregar miembros")
            return
        }

        // Buscar el usuario en la colección "usuarios" por correo
        db.collection("usuarios")
            .whereEqualTo("email", trimmedEmail)
            .limit(1)
            .get()
            .addOnSuccessListener { querySnap ->
                if (querySnap.isEmpty) {
                    onError("No se encontró ningún usuario registrado con el correo $trimmedEmail")
                    return@addOnSuccessListener
                }

                val foundUser = querySnap.documents[0]
                val targetUid = foundUser.getString("uid") ?: foundUser.id
                val targetName = foundUser.getString("nombre") ?: trimmedEmail

                // Verificar si ya es miembro
                if (_uiState.value.miembros.any { it.uid == targetUid }) {
                    onError("$targetName ya es miembro de este grupo familiar")
                    return@addOnSuccessListener
                }

                // Añadir targetUid al array "miembros" del grupo
                db.collection("grupos").document(currentGrupoId)
                    .update("miembros", FieldValue.arrayUnion(targetUid))
                    .addOnSuccessListener {
                        onSuccess("$targetName ha sido agregado al grupo familiar")
                    }
                    .addOnFailureListener { ex ->
                        onError("Error al agregar miembro: ${ex.localizedMessage}")
                    }
            }
            .addOnFailureListener { ex ->
                onError("Error al buscar usuario: ${ex.localizedMessage}")
            }
    }

    /**
     * Elimina a un miembro del grupo por su UID.
     * Solo el creador puede eliminar y no puede eliminarse a sí mismo.
     */
    fun removeMember(
        targetUid: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val db = firestore ?: runCatching { FirebaseFirestore.getInstance() }.getOrNull()
        val currentGrupoId = _uiState.value.grupoId

        if (db == null || currentGrupoId.isBlank()) {
            onError("Grupo no disponible o base de datos sin inicializar")
            return
        }

        if (!_uiState.value.esCreador) {
            onError("Solo el creador del grupo puede eliminar miembros")
            return
        }

        if (targetUid == _uiState.value.creadorId) {
            onError("El creador no puede ser eliminado del grupo")
            return
        }

        db.collection("grupos").document(currentGrupoId)
            .update("miembros", FieldValue.arrayRemove(targetUid))
            .addOnSuccessListener {
                onSuccess("Miembro eliminado del grupo familiar")
            }
            .addOnFailureListener { ex ->
                onError("Error al eliminar miembro: ${ex.localizedMessage}")
            }
    }

    /**
     * Crear un nuevo grupo familiar
     */
    fun createGroup(
        nombre: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val db = firestore ?: runCatching { FirebaseFirestore.getInstance() }.getOrNull()
        val currentUid = auth?.currentUser?.uid ?: runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()

        if (db == null || currentUid == null) {
            onError("Usuario o base de datos no autenticados")
            return
        }

        val trimmedName = nombre.trim().ifBlank { "Familia" }
        val generatedCode = "FAM-${(1000..9999).random()}"

        val groupData = hashMapOf(
            "nombre" to trimmedName,
            "codigo" to generatedCode,
            "creadorId" to currentUid,
            "creadorNombre" to (auth?.currentUser?.displayName ?: "Creador"),
            "miembros" to listOf(currentUid),
            "fechaCreacion" to Timestamp.now()
        )

        db.collection("grupos").add(groupData)
            .addOnSuccessListener {
                onSuccess()
            }
            .addOnFailureListener { ex ->
                onError("Error al crear grupo: ${ex.localizedMessage}")
            }
    }

    /**
     * Unirse a un grupo mediante código de invitación
     */
    fun joinGroupByCode(
        code: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val trimmedCode = code.trim().uppercase()
        if (trimmedCode.isBlank()) {
            onError("Por favor, ingresa un código de invitación válido")
            return
        }

        val db = firestore ?: runCatching { FirebaseFirestore.getInstance() }.getOrNull()
        val currentUid = auth?.currentUser?.uid ?: runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()

        if (db == null || currentUid == null) {
            onError("Usuario o base de datos no autenticados")
            return
        }

        db.collection("grupos")
            .whereEqualTo("codigo", trimmedCode)
            .limit(1)
            .get()
            .addOnSuccessListener { querySnap ->
                if (querySnap.isEmpty) {
                    onError("No se encontró ningún grupo con el código $trimmedCode")
                    return@addOnSuccessListener
                }

                val groupDoc = querySnap.documents[0]
                db.collection("grupos").document(groupDoc.id)
                    .update("miembros", FieldValue.arrayUnion(currentUid))
                    .addOnSuccessListener {
                        onSuccess()
                    }
                    .addOnFailureListener { ex ->
                        onError("Error al unirse al grupo: ${ex.localizedMessage}")
                    }
            }
            .addOnFailureListener { ex ->
                onError("Error al consultar código: ${ex.localizedMessage}")
            }
    }

    override fun onCleared() {
        super.onCleared()
        groupListener?.remove()
    }
}
