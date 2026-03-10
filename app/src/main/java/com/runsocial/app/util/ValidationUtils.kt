package com.runsocial.app.util

import android.util.Patterns
import com.runsocial.app.R

object ValidationUtils {
    
    /**
     * Validates email format using Android's built-in pattern
     */
    fun isValidEmail(email: String): Boolean {
        return email.isNotBlank() && Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }
    
    /**
     * Validates password strength
     * @return Pair<Boolean, Int?> - (isValid, errorStringRes)
     */
    fun validatePassword(password: String): Pair<Boolean, Int?> {
        return when {
            password.length < 6 -> false to R.string.error_password_min6
            password.length > 50 -> false to R.string.error_password_too_long
            else -> true to null
        }
    }
    
    /**
     * Gets password strength level (0-3)
     * 0 = Weak, 1 = Fair, 2 = Good, 3 = Strong
     */
    fun getPasswordStrength(password: String): Int {
        if (password.length < 6) return 0
        
        var strength = 0
        
        // Length check
        if (password.length >= 8) strength++
        if (password.length >= 12) strength++
        
        // Contains digit
        if (password.any { it.isDigit() }) strength++
        
        // Contains uppercase
        if (password.any { it.isUpperCase() }) strength++
        
        // Contains lowercase
        if (password.any { it.isLowerCase() }) strength++
        
        // Contains special character
        if (password.any { !it.isLetterOrDigit() }) strength++
        
        return when {
            strength <= 2 -> 0 // Weak
            strength <= 3 -> 1 // Fair
            strength <= 4 -> 2 // Good
            else -> 3 // Strong
        }
    }
    
    /**
     * Gets password strength label Res ID
     */
    fun getPasswordStrengthLabelRes(strength: Int): Int {
        return when (strength) {
            0 -> R.string.password_weak
            1 -> R.string.password_fair
            2 -> R.string.password_good
            3 -> R.string.password_strong
            else -> 0
        }
    }
    
    /**
     * Validates display name
     */
    fun isValidDisplayName(name: String): Boolean {
        return name.isNotBlank() && name.length >= 2 && name.length <= 50
    }
}
