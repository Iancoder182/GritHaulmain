package com.ian.grithaul.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.ian.grithaul.data.local.entities.UserEntity
import com.ian.grithaul.data.remote.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AuthViewModel : ViewModel() {

    private val authRepository = AuthRepository()

    // FIREBASE
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    // UI STATES
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _errorMessage = MutableStateFlow("")
    val errorMessage: StateFlow<String> = _errorMessage

    private val _currentUser =
        MutableStateFlow<UserEntity?>(null)

    val currentUser: StateFlow<UserEntity?> =
        _currentUser

    private val _isLoggedIn =
        MutableStateFlow(false)

    val isLoggedIn: StateFlow<Boolean> =
        _isLoggedIn

    private val _userRole =
        MutableStateFlow("none")

    val userRole: StateFlow<String> =
        _userRole

    private val _registerSuccess =
        MutableStateFlow(false)

    val registerSuccess: StateFlow<Boolean> =
        _registerSuccess

    private val _loginSuccess =
        MutableStateFlow(false)

    val loginSuccess: StateFlow<Boolean> =
        _loginSuccess

    // CHECK LOGIN STATUS
    init {
        checkLoginStatus()
    }

    private fun checkLoginStatus() {

        viewModelScope.launch {

            _isLoggedIn.value =
                authRepository.isUserLoggedIn()

            if (_isLoggedIn.value) {
                fetchCurrentUser()
            }
        }
    }

    // REGISTER USER
    fun registerUser(
        fullName: String,
        email: String,
        phone: String,
        zone: String,
        password: String
    ) {

        _isLoading.value = true
        _errorMessage.value = ""

        auth.createUserWithEmailAndPassword(
            email,
            password
        )

            .addOnCompleteListener { task ->

                if (task.isSuccessful) {

                    val uid =
                        auth.currentUser?.uid ?: ""

                    val userMap = hashMapOf(
                        "uid" to uid,
                        "fullName" to fullName,
                        "email" to email,
                        "phone" to phone,
                        "zone" to zone,
                        "role" to "resident"
                    )

                    firestore
                        .collection("users")
                        .document(uid)
                        .set(userMap)

                        .addOnSuccessListener {

                            _isLoading.value = false

                            _registerSuccess.value = true

                            _isLoggedIn.value = true

                            _userRole.value =
                                "resident"
                        }

                        .addOnFailureListener {

                            _isLoading.value = false

                            _errorMessage.value =
                                "Failed to save user data"
                        }

                } else {

                    _isLoading.value = false

                    _errorMessage.value =
                        task.exception?.message
                            ?: "Registration failed"
                }
            }
    }

    // LOGIN USER
    fun loginUser(
        email: String,
        password: String
    ) {

        _isLoading.value = true
        _errorMessage.value = ""

        auth.signInWithEmailAndPassword(
            email,
            password
        )

            .addOnCompleteListener { task ->

                if (task.isSuccessful) {

                    val uid =
                        auth.currentUser?.uid ?: ""

                    firestore
                        .collection("users")
                        .document(uid)
                        .get()

                        .addOnSuccessListener { document ->

                            _isLoading.value = false

                            val role =
                                document.getString("role")
                                    ?: "resident"

                            _userRole.value = role

                            // Populate currentUser so screens can display the user's name
                            _currentUser.value = UserEntity(
                                id = uid,
                                fullName = document.getString("fullName") ?: "",
                                email = document.getString("email") ?: "",
                                phone = document.getString("phone") ?: "",
                                zone = document.getString("zone") ?: "",
                                role = role
                            )

                            _loginSuccess.value = true

                            _isLoggedIn.value = true
                        }

                        .addOnFailureListener {

                            _isLoading.value = false

                            _errorMessage.value =
                                "Failed to fetch user role"
                        }

                } else {

                    _isLoading.value = false

                    _errorMessage.value =
                        task.exception?.message
                            ?: "Login failed"
                }
            }
    }

    // FETCH CURRENT USER
    private fun fetchCurrentUser() {

        viewModelScope.launch {

            val uid =
                auth.currentUser?.uid ?: return@launch

            firestore
                .collection("users")
                .document(uid)
                .get()

                .addOnSuccessListener { document ->

                    val role =
                        document.getString("role")
                            ?: "resident"

                    _userRole.value = role

                    // Populate _currentUser so the UI can display the name
                    _currentUser.value = UserEntity(
                        id = uid,
                        fullName = document.getString("fullName") ?: "",
                        email = document.getString("email") ?: "",
                        phone = document.getString("phone") ?: "",
                        zone = document.getString("zone") ?: "",
                        role = role
                    )
                }
        }
    }

    // LOGOUT
    fun logoutUser() {

        auth.signOut()

        _currentUser.value = null

        _isLoggedIn.value = false

        _userRole.value = "none"

        _loginSuccess.value = false

        _registerSuccess.value = false
    }

    // CLEAR ERROR
    fun clearError() {
        _errorMessage.value = ""
    }

    // RESET LOGIN SUCCESS
    fun resetLoginSuccess() {
        _loginSuccess.value = false
    }

    // RESET REGISTER SUCCESS
    fun resetRegisterSuccess() {
        _registerSuccess.value = false
    }
}