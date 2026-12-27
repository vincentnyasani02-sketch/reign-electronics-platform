package com.reign.electronics.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.reign.electronics.data.model.User
import com.reign.electronics.data.network.ApiClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

object AuthRepository {

    private const val PREFS_NAME = "reign_auth_prefs"
    private const val KEY_CURRENT_USER = "current_user_json"

    private var prefs: SharedPreferences? = null
    private var appContext: Context? = null

    val GUEST_USER = User(
        id = "",
        name = "Guest",
        email = "",
        phone = "",
        password = "",
        deliveryAddress = "Molo Town, Nakuru County, Kenya",
        totalOrders = 0,
        activeRepairs = 0,
        loyaltyPoints = 0,
        isLoggedIn = false,
        role = "customer"
    )

    private val _currentUser = MutableStateFlow<User>(GUEST_USER)
    val currentUser: StateFlow<User> = _currentUser.asStateFlow()

    fun init(context: Context) {
        appContext = context.applicationContext
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        ApiClient.init(context.applicationContext)
        loadSavedUser()
    }

    private fun loadSavedUser() {
        val jsonStr = prefs?.getString(KEY_CURRENT_USER, null)
        if (jsonStr.isNullOrBlank()) {
            _currentUser.value = GUEST_USER
            return
        }
        try {
            val obj = JSONObject(jsonStr)
            val isLoggedIn = obj.optBoolean("isLoggedIn", false)
            val id = obj.optString("id", "")
            if (!isLoggedIn || id.isBlank()) {
                _currentUser.value = GUEST_USER
                return
            }
            val user = User(
                id = id,
                name = obj.optString("name", "Customer"),
                email = obj.optString("email", ""),
                phone = obj.optString("phone", ""),
                password = "",
                deliveryAddress = obj.optString("deliveryAddress", "Molo Town, Nakuru County, Kenya"),
                totalOrders = obj.optInt("totalOrders", 0),
                activeRepairs = obj.optInt("activeRepairs", 0),
                loyaltyPoints = obj.optInt("loyaltyPoints", 150),
                isLoggedIn = true,
                role = obj.optString("role", "customer")
            )
            _currentUser.value = user
        } catch (e: Exception) {
            _currentUser.value = GUEST_USER
        }
    }

    suspend fun register(
        fullName: String,
        email: String,
        phone: String,
        password: String
    ): Result<User> {
        val nameTrimmed = fullName.trim()
        val emailTrimmed = email.trim().lowercase()
        val phoneTrimmed = phone.trim()
        val passTrimmed = password.trim()

        if (nameTrimmed.isBlank()) return Result.failure(Exception("Full name is required"))
        if (!emailTrimmed.contains("@") || !emailTrimmed.contains(".")) return Result.failure(Exception("Enter a valid email address"))
        if (phoneTrimmed.length < 9) return Result.failure(Exception("Enter a valid phone number"))
        if (passTrimmed.length < 4) return Result.failure(Exception("Password must be at least 4 characters"))

        val formattedPhone = if (phoneTrimmed.startsWith("0")) "+254" + phoneTrimmed.substring(1) else phoneTrimmed

        val reqJson = JSONObject().apply {
            put("name", nameTrimmed)
            put("email", emailTrimmed)
            put("phone", formattedPhone)
            put("password", passTrimmed)
        }

        val networkResult = ApiClient.post("/auth/register", reqJson.toString())
        if (networkResult.isFailure) {
            return Result.failure(networkResult.exceptionOrNull() ?: Exception("Registration failed"))
        }

        val responseStr = networkResult.getOrNull() ?: ""
        return try {
            val resObj = JSONObject(responseStr)
            val token = resObj.optString("access_token", "")
            if (token.isNotBlank()) {
                appContext?.let { ApiClient.setAuthToken(it, token) }
            }
            val userObj = resObj.optJSONObject("user") ?: JSONObject()
            val createdUser = User(
                id = userObj.optString("id", System.currentTimeMillis().toString()),
                name = userObj.optString("name", nameTrimmed),
                email = userObj.optString("email", emailTrimmed),
                phone = userObj.optString("phone", formattedPhone),
                password = "",
                deliveryAddress = "Molo Town, Nakuru County, Kenya",
                totalOrders = 0,
                activeRepairs = 0,
                loyaltyPoints = 150,
                isLoggedIn = true,
                role = userObj.optString("role", "customer")
            )
            saveUser(createdUser)
            _currentUser.value = createdUser
            Result.success(createdUser)
        } catch (e: Exception) {
            Result.failure(Exception("Failed to process registration response: ${e.message}"))
        }
    }

    data class IdentifierCheckResult(
        val exists: Boolean,
        val name: String? = null,
        val email: String? = null,
        val phone: String? = null,
        val isEmail: Boolean = true,
        val normalized: String = ""
    )

    suspend fun checkIdentifier(identifier: String): Result<IdentifierCheckResult> {
        val trimmed = identifier.trim()
        if (trimmed.isBlank()) {
            return Result.failure(Exception("Please enter your email or phone number"))
        }
        val reqJson = JSONObject().apply {
            put("identifier", trimmed)
        }
        val networkResult = ApiClient.post("/auth/check-identifier", reqJson.toString())
        if (networkResult.isFailure) {
            return Result.failure(networkResult.exceptionOrNull() ?: Exception("Failed to check identifier"))
        }
        val responseStr = networkResult.getOrNull() ?: ""
        return try {
            val resObj = JSONObject(responseStr)
            val exists = resObj.optBoolean("exists", false)
            val isEmail = resObj.optBoolean("isEmail", true)
            val normalized = resObj.optString("normalized", trimmed)
            if (exists) {
                val userObj = resObj.optJSONObject("user")
                Result.success(
                    IdentifierCheckResult(
                        exists = true,
                        name = userObj?.optString("name", "Customer"),
                        email = userObj?.optString("email", ""),
                        phone = userObj?.optString("phone", ""),
                        isEmail = isEmail,
                        normalized = normalized
                    )
                )
            } else {
                Result.success(
                    IdentifierCheckResult(
                        exists = false,
                        isEmail = isEmail,
                        normalized = normalized
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(Exception("Error verifying account: ${e.message}"))
        }
    }

    sealed class LoginOutcome {
        data class Success(val user: User) : LoginOutcome()
        data class Requires2FA(val tempToken: String, val maskedIdentifier: String, val expiresIn: Int) : LoginOutcome()
        data class Error(val message: String) : LoginOutcome()
    }

    suspend fun loginWithOutcome(emailOrPhone: String, pass: String): LoginOutcome {
        val target = emailOrPhone.trim().lowercase()
        val passTrimmed = pass.trim()
        if (target.isBlank() || passTrimmed.isBlank()) {
            return LoginOutcome.Error("Please enter your email or phone number and password")
        }

        val reqJson = JSONObject().apply {
            put("email", target)
            put("phone", target)
            put("password", passTrimmed)
        }

        val networkResult = ApiClient.post("/auth/login", reqJson.toString())
        if (networkResult.isFailure) {
            return LoginOutcome.Error(networkResult.exceptionOrNull()?.message ?: "Login failed. Check your credentials.")
        }

        val responseStr = networkResult.getOrNull() ?: ""
        return try {
            val resObj = JSONObject(responseStr)

            // Check if backend challenged with 2FA
            if (resObj.optBoolean("require2FA", false)) {
                val tempToken = resObj.optString("tempToken", "")
                val masked = resObj.optString("maskedIdentifier", target)
                val expires = resObj.optInt("expiresIn", 300)
                return LoginOutcome.Requires2FA(tempToken, masked, expires)
            }

            val token = resObj.optString("access_token", "")
            if (token.isNotBlank()) {
                appContext?.let { ApiClient.setAuthToken(it, token) }
            }
            val userObj = resObj.optJSONObject("user")
            if (userObj == null) {
                return LoginOutcome.Error("User record not returned by server")
            }

            val loggedUser = parseUserJson(userObj, target)
            saveUser(loggedUser)
            _currentUser.value = loggedUser
            LoginOutcome.Success(loggedUser)
        } catch (e: Exception) {
            LoginOutcome.Error("Authentication error: ${e.message}")
        }
    }

    suspend fun login(emailOrPhone: String, pass: String): Result<User> {
        return when (val outcome = loginWithOutcome(emailOrPhone, pass)) {
            is LoginOutcome.Success -> Result.success(outcome.user)
            is LoginOutcome.Requires2FA -> Result.failure(Exception("2FA_REQUIRED:${outcome.tempToken}:${outcome.maskedIdentifier}"))
            is LoginOutcome.Error -> Result.failure(Exception(outcome.message))
        }
    }

    suspend fun verify2FA(tempToken: String, code: String): Result<User> {
        val reqJson = JSONObject().apply {
            put("tempToken", tempToken)
            put("code", code.trim())
        }

        val networkResult = ApiClient.post("/auth/verify-2fa", reqJson.toString())
        if (networkResult.isFailure) {
            return Result.failure(networkResult.exceptionOrNull() ?: Exception("Verification failed"))
        }

        val responseStr = networkResult.getOrNull() ?: ""
        return try {
            val resObj = JSONObject(responseStr)
            val token = resObj.optString("access_token", "")
            if (token.isNotBlank()) {
                appContext?.let { ApiClient.setAuthToken(it, token) }
            }
            val userObj = resObj.optJSONObject("user") ?: return Result.failure(Exception("User data not found in response"))
            val verifiedUser = parseUserJson(userObj, userObj.optString("email", ""))
            saveUser(verifiedUser)
            _currentUser.value = verifiedUser
            Result.success(verifiedUser)
        } catch (e: Exception) {
            Result.failure(Exception("Failed to complete 2FA verification: ${e.message}"))
        }
    }

    suspend fun resend2FA(tempToken: String): Result<String> {
        val reqJson = JSONObject().apply {
            put("tempToken", tempToken)
        }
        val networkResult = ApiClient.post("/auth/resend-2fa", reqJson.toString())
        return if (networkResult.isSuccess) {
            Result.success("Code resent to your email")
        } else {
            Result.failure(networkResult.exceptionOrNull() ?: Exception("Failed to resend code"))
        }
    }

    suspend fun loginWithOAuth(
        provider: String,
        token: String,
        email: String,
        name: String,
        avatarUrl: String? = null
    ): Result<User> {
        val endpoint = if (provider.equals("facebook", ignoreCase = true)) "/auth/oauth/facebook" else "/auth/oauth/google"
        val reqJson = JSONObject().apply {
            if (provider.equals("facebook", ignoreCase = true)) {
                put("access_token", token)
                put("id", "fb_" + System.currentTimeMillis())
            } else {
                put("id_token", token)
                put("sub", "goog_" + System.currentTimeMillis())
            }
            put("email", email)
            put("name", name)
            if (!avatarUrl.isNullOrBlank()) put("avatar_url", avatarUrl)
        }

        val networkResult = ApiClient.post(endpoint, reqJson.toString())
        if (networkResult.isFailure) {
            return Result.failure(networkResult.exceptionOrNull() ?: Exception("Social login failed"))
        }

        val responseStr = networkResult.getOrNull() ?: ""
        return try {
            val resObj = JSONObject(responseStr)
            val tokenStr = when {
                resObj.has("access_token") && resObj.optString("access_token").isNotBlank() -> resObj.optString("access_token")
                resObj.has("accessToken") && resObj.optString("accessToken").isNotBlank() -> resObj.optString("accessToken")
                resObj.has("token") && resObj.optString("token").isNotBlank() -> resObj.optString("token")
                else -> ""
            }
            if (tokenStr.isNotBlank()) {
                appContext?.let { ApiClient.setAuthToken(it, tokenStr) }
            }
            val userObj = resObj.optJSONObject("user") ?: return Result.failure(Exception("Invalid server response"))
            val oauthUser = parseUserJson(userObj, email).copy(
                oauthProvider = provider,
                avatarUrl = avatarUrl
            )
            saveUser(oauthUser)
            _currentUser.value = oauthUser
            Result.success(oauthUser)
        } catch (e: Exception) {
            Result.failure(Exception("OAuth parsing error: ${e.message}"))
        }
    }

    private fun parseUserJson(userObj: JSONObject, fallbackEmail: String): User {
        return User(
            id = userObj.optString("id", System.currentTimeMillis().toString()),
            name = userObj.optString("name", "Customer"),
            email = userObj.optString("email", fallbackEmail),
            phone = userObj.optString("phone", ""),
            password = "",
            deliveryAddress = userObj.optString("delivery_address", "Molo Town, Nakuru County, Kenya"),
            totalOrders = userObj.optInt("total_orders", 0),
            activeRepairs = userObj.optInt("active_repairs", 0),
            loyaltyPoints = userObj.optInt("loyalty_points", 150),
            isLoggedIn = true,
            oauthProvider = if (userObj.has("oauth_provider") && !userObj.isNull("oauth_provider")) userObj.getString("oauth_provider") else null,
            avatarUrl = if (userObj.has("avatar_url") && !userObj.isNull("avatar_url")) userObj.getString("avatar_url") else null
        )
    }

    fun logout() {
        prefs?.edit()?.remove(KEY_CURRENT_USER)?.apply()
        appContext?.let { ApiClient.setAuthToken(it, null) }
        _currentUser.value = GUEST_USER
    }

    fun updateProfile(name: String, phone: String, address: String) {
        val updated = _currentUser.value.copy(
            name = name,
            phone = phone,
            deliveryAddress = address
        )
        saveUser(updated)
        _currentUser.value = updated
    }

    private fun saveUser(user: User) {
        try {
            val obj = JSONObject().apply {
                put("id", user.id)
                put("name", user.name)
                put("email", user.email)
                put("phone", user.phone)
                put("password", "")
                put("deliveryAddress", user.deliveryAddress)
                put("totalOrders", user.totalOrders)
                put("activeRepairs", user.activeRepairs)
                put("loyaltyPoints", user.loyaltyPoints)
                put("isLoggedIn", user.isLoggedIn)
                put("role", user.role)
            }
            prefs?.edit()?.putString(KEY_CURRENT_USER, obj.toString())?.apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
