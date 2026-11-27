package com.example.peak_poe_pt2

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import com.example.peak_poe_pt2.network.EmailRegisterRequest
import com.example.peak_poe_pt2.network.GoogleAuthRequest
import com.example.peak_poe_pt2.network.RetrofitClient
import com.example.peak_poe_pt2.network.TokenManager
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import com.example.peak_poe_pt2.network.EmailLoginRequest
import com.example.peak_poe_pt2.network.ApiErrorMapper

/*
    Represents whether the user is currently authenticated according to PEAK's own
    JWT — not according to FirebaseUser. Firebase is only ever a middle step now,
    never the final source of truth.
 */
data class AuthUiState(
    val isLoggedIn: Boolean = false,
    val userId: String? = null,
    val email: String? = null,
    val displayName: String? = null
)

class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val firebaseAuth = FirebaseAuth.getInstance()
    private val credentialManager = CredentialManager.create(application)
    private val tokenManager = TokenManager(application)

    private val _authState = MutableLiveData(
        if (tokenManager.isLoggedIn()) {
            AuthUiState(
                isLoggedIn = true,
                userId = tokenManager.getUserId(),
                email = tokenManager.getUserEmail(),
                displayName = tokenManager.getUserDisplayName()
            )
        } else {
            AuthUiState(isLoggedIn = false)
        }
    )
    val authState: LiveData<AuthUiState> = _authState

    // Part 3: errors are UiText (a string resource), resolved by the screen in the chosen language
    private val _authError = MutableLiveData<UiText?>()
    val authError: LiveData<UiText?> = _authError

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    /*
        === GOOGLE SSO PATH ===

        Step 1: Credential Manager gets a Google ID token
        Step 2: that token is sent to OUR API, which verifies it and returns OUR OWN JWT
        that JWT, not the Firebase token, is what gets stored and used for all future API calls.

     */

    //code attribution
    //this method was taken from
    //Firebase
    //https://firebase.google.com/docs/auth/android/google-signin
    fun signInWithGoogle(context: Context, webClientId: String) {
        _authError.value = null
        _isLoading.value = true

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(webClientId)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        viewModelScope.launch {
            try {
                val result = credentialManager.getCredential(request = request, context = context)
                val credential = result.credential

                if (credential is CustomCredential &&
                    credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                    val idToken = googleIdTokenCredential.idToken

                    val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
                    val authResult = firebaseAuth.signInWithCredential(firebaseCredential).await()

                    // IMPORTANT: fetch the FIREBASE-issued ID token here, NOT the original Google idToken from Credential Manager. These are different tokens —
                    // the Google one's "aud" is the OAuth web client ID, while the Firebase
                    // one's "aud" is our actual Firebase project ID, which is what
                    // admin.auth().verifyIdToken() on the server expects to see.
                    val firebaseIdToken = authResult.user?.getIdToken(false)?.await()?.token
                        ?: throw Exception("Failed to retrieve Firebase ID token")

                    exchangeGoogleTokenWithApi(firebaseIdToken, googleIdTokenCredential.displayName)
                } else {
                    _isLoading.value = false
                    _authError.value = UiText(R.string.error_unexpected_credential)
                }
            } catch (e: GetCredentialException) {
                _isLoading.value = false
                _authError.value = UiText(R.string.error_google_cancelled)
                Log.e("AuthViewModel", "Google sign-in failed", e)
            } catch (e: Exception) {
                _isLoading.value = false
                _authError.value = UiText(R.string.error_sign_in_failed)
                Log.e("AuthViewModel", "Firebase sign-in failed", e)
            }
        }
    }

    private suspend fun exchangeGoogleTokenWithApi(idToken: String, displayName: String?) {
        try {
            val response = RetrofitClient.authApi.authenticateWithGoogle(
                GoogleAuthRequest(idToken = idToken, displayName = displayName)
            )

            _isLoading.value = false

            if (response.isSuccessful && response.body() != null) {

                val body = response.body()!!

                tokenManager.saveSession(body.token, body.user.userId, body.user.email, body.user.displayName)
                PushTokenRegistrar.syncToken(getApplication<Application>())

                _authState.value = AuthUiState(
                    isLoggedIn = true,
                    userId = body.user.userId,
                    email = body.user.email,
                    displayName = body.user.displayName
                )
            } else {
                _authError.value = ApiErrorMapper.fromResponse(response.errorBody()?.string(), response.code())
            }
        } catch (e: Exception) {
            _isLoading.value = false
            _authError.value = UiText(R.string.error_no_connection)
            Log.e("AuthViewModel", "API call failed", e)
        }
    }

    /*
        === EMAIL/PASSWORD PATH ===

        The password is only ever handled by our own API (bcrypt-hashed there).
        Firebase Auth is exclusively for the Google path.

     */
    fun registerWithEmail(email: String, password: String, displayName: String) {
        _authError.value = null
        _isLoading.value = true

        viewModelScope.launch {
            try {
                val response = RetrofitClient.authApi.registerWithEmail(
                    EmailRegisterRequest(email = email, password = password, displayName = displayName)
                )

                _isLoading.value = false

                if (response.isSuccessful && response.body() != null) {

                    val body = response.body()!!

                    tokenManager.saveSession(body.token, body.user.userId, body.user.email, body.user.displayName)
                    PushTokenRegistrar.syncToken(getApplication<Application>())

                    _authState.value = AuthUiState(
                        isLoggedIn = true,
                        userId = body.user.userId,
                        email = body.user.email,
                        displayName = body.user.displayName
                    )
                } else {
                    //handle error messages serviced by api
                    _authError.value = ApiErrorMapper.fromResponse(response.errorBody()?.string(), response.code())
                }
            } catch (e: Exception) {
                _isLoading.value = false
                _authError.value = UiText(R.string.error_no_connection)
                Log.e("AuthViewModel", "Registration failed", e)
            }
        }
    }

    fun loginWithEmail(email: String, password: String) {
        _authError.value = null
        _isLoading.value = true

        viewModelScope.launch {
            try {
                val response = RetrofitClient.authApi.loginWithEmail(
                    EmailLoginRequest(email = email, password = password)
                )

                _isLoading.value = false

                if (response.isSuccessful && response.body() != null) {

                    val body = response.body()!!

                    tokenManager.saveSession(body.token, body.user.userId, body.user.email, body.user.displayName)
                    PushTokenRegistrar.syncToken(getApplication<Application>())

                    _authState.value = AuthUiState(
                        isLoggedIn = true,
                        userId = body.user.userId,
                        email = body.user.email,
                        displayName = body.user.displayName
                    )
                } else {
                    _authError.value = ApiErrorMapper.fromResponse(response.errorBody()?.string(), response.code())
                }
            } catch (e: Exception) {
                _isLoading.value = false
                _authError.value = UiText(R.string.error_no_connection)
                Log.e("AuthViewModel", "Login failed", e)
            }
        }
    }
    fun signOut(context: Context) {
        firebaseAuth.signOut()
        // Part 3: stop push notifications for this account on this phone
        PushTokenRegistrar.unregister(context)
        tokenManager.clearToken()

        viewModelScope.launch {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Failed to clear credential state", e)
            }
        }

        _authState.value = AuthUiState(isLoggedIn = false)
    }
}