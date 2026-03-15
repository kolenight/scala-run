package com.scalarun.backend.service

import io.ktor.client.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.config.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class ResendRequest(
    val from: String,
    val to: List<String>,
    val subject: String,
    val html: String,
    val text: String
)

class EmailService(config: ApplicationConfig) {
    
    private val apiKey: String
    private val fromEmail: String
    private val fromName: String
    private val enabled: Boolean
    
    private val client = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                encodeDefaults = true
            })
        }
    }
    
    init {
        // Read configuration from application.conf
        apiKey = config.propertyOrNull("email.resend.apiKey")?.getString() ?: ""
        fromEmail = config.propertyOrNull("email.from.address")?.getString() ?: "onboarding@resend.dev"
        fromName = config.propertyOrNull("email.from.name")?.getString() ?: "Scala run"
        enabled = config.propertyOrNull("email.enabled")?.getString()?.toBoolean() ?: false
        
        if (enabled) {
            println("📧 Email service enabled (Resend API)")
            println("   From: $fromName <$fromEmail>")
        } else {
            println("📧 Email service disabled (emails will be logged only)")
        }
    }
    
    /**
     * Send password reset email
     */
    suspend fun sendPasswordResetEmail(toEmail: String, resetToken: String): Result<Unit> {
        val subject = "Код восстановления пароля - Scala run"
        val textBody = "Ваш код для восстановления пароля в Scala run: $resetToken\n\nЕсли вы не запрашивали восстановление, просто проигнорируйте это письмо."
        val htmlBody = """
            <div style="font-family: sans-serif; padding: 20px;">
                <h2>Восстановление пароля</h2>
                <p>Ваш код для восстановления пароля в Scala run:</p>
                <h1 style="color: #FF6B35; letter-spacing: 5px;">$resetToken</h1>
                <p style="color: #666; font-size: 12px; margin-top: 30px;">Если вы не запрашивали этот код, просто проигнорируйте письмо.</p>
            </div>
        """.trimIndent()
        
        return sendEmail(toEmail, subject, htmlBody, textBody)
    }
    
    /**
     * Send welcome email after registration
     */
    suspend fun sendWelcomeEmail(toEmail: String, username: String): Result<Unit> {
        val subject = "Добро пожаловать в Scala run! 🏃"
        val textBody = "Привет, $username! 👋\n\nСпасибо за регистрацию в Scala run! Мы рады видеть тебя в нашем сообществе бегунов.\n\nНачни свою первую пробежку прямо сейчас! 🚀"
        val htmlBody = """
            <div style="font-family: sans-serif; padding: 20px; text-align: center;">
                <h1 style="color: #FF6B35;">Добро пожаловать в Scala run! 🏃</h1>
                <p style="font-size: 16px;">Привет, <b>$username</b>! 👋</p>
                <p>Спасибо за регистрацию! Мы очень рады видеть тебя в нашем сообществе бегунов.</p>
                <p style="margin-top: 20px;">Начни свою первую пробежку прямо сейчас! 🚀</p>
            </div>
        """.trimIndent()
        
        return sendEmail(toEmail, subject, htmlBody, textBody)
    }
    
    /**
     * Send email via Resend API
     */
    private suspend fun sendEmail(
        toEmail: String,
        subject: String,
        htmlBody: String,
        textBody: String
    ): Result<Unit> {
        return try {
            if (!enabled || apiKey.isBlank()) {
                println("📧 [EMAIL LOG] Would send email:")
                println("   To: $toEmail")
                println("   Subject: $subject")
                println("   Body (text): $textBody")
                return Result.success(Unit)
            }
            
            val payload = ResendRequest(
                from = "$fromName <$fromEmail>",
                to = listOf(toEmail),
                subject = subject,
                html = htmlBody,
                text = textBody
            )
            
            val response = client.post("https://api.resend.com/emails") {
                header(HttpHeaders.Authorization, "Bearer $apiKey")
                contentType(ContentType.Application.Json)
                setBody(payload)
            }
            
            if (response.status.isSuccess()) {
                println("✅ Email sent to $toEmail via Resend")
                Result.success(Unit)
            } else {
                println("❌ Failed to send email to $toEmail. Status: ${response.status}")
                Result.failure(Exception("Resend API error: ${response.status}"))
            }
            
        } catch (e: Exception) {
            println("❌ Exception sending email to $toEmail: ${e.message}")
            Result.failure(e)
        }
    }
}
