package com.runsocial.backend.service

import io.ktor.server.config.*
import java.util.Properties
import javax.mail.*
import javax.mail.internet.*

class EmailService(config: ApplicationConfig) {
    
    private val smtpHost: String
    private val smtpPort: Int
    private val smtpUsername: String
    private val smtpPassword: String
    private val fromEmail: String
    private val fromName: String
    private val enabled: Boolean
    private val smtpTimeoutMs: Int
    
    init {
        // Read email configuration from application.conf
        smtpHost = config.propertyOrNull("email.smtp.host")?.getString() ?: "smtp.yandex.com"
        smtpPort = config.propertyOrNull("email.smtp.port")?.getString()?.toIntOrNull() ?: 465
        smtpUsername = config.propertyOrNull("email.smtp.username")?.getString() ?: ""
        smtpPassword = config.propertyOrNull("email.smtp.password")?.getString() ?: ""
        fromEmail = config.propertyOrNull("email.from.address")?.getString() ?: "scalarun@yandex.ru"
        fromName = config.propertyOrNull("email.from.name")?.getString() ?: "Scala run"
        enabled = config.propertyOrNull("email.enabled")?.getString()?.toBoolean() ?: false
        smtpTimeoutMs = config.propertyOrNull("email.smtp.timeoutMillis")?.getString()?.toIntOrNull() ?: 5000
        
        if (enabled) {
            println("📧 Email service enabled")
            println("   SMTP Host: $smtpHost:$smtpPort")
            println("   From: $fromName <$fromEmail>")
            println("   Timeout: ${smtpTimeoutMs}ms")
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
        
        return sendEmail(toEmail, subject, textBody, textBody)
    }
    
    /**
     * Send welcome email after registration
     */
    suspend fun sendWelcomeEmail(toEmail: String, username: String): Result<Unit> {
        val subject = "Добро пожаловать в Scala run! 🏃"
        val textBody = "Привет, $username! 👋\n\nСпасибо за регистрацию в Scala run! Мы рады видеть тебя в нашем сообществе бегунов.\n\nНачни свою первую пробежку прямо сейчас! 🚀"
        
        return sendEmail(toEmail, subject, textBody, textBody)
    }
    
    /**
     * Send email using Jakarta Mail
     */
    private suspend fun sendEmail(
        toEmail: String,
        subject: String,
        htmlBody: String,
        textBody: String
    ): Result<Unit> {
        return try {
            if (!enabled) {
                // Log email instead of sending
                println("📧 [EMAIL LOG] Would send email:")
                println("   To: $toEmail")
                println("   Subject: $subject")
                println("   Body (text): $textBody")
                return Result.success(Unit)
            }
            
            val props = Properties().apply {
                put("mail.smtp.auth", "true")
                if (smtpPort == 465) {
                    put("mail.smtp.ssl.enable", "true")
                    put("mail.smtp.socketFactory.port", smtpPort.toString())
                    put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory")
                } else {
                    put("mail.smtp.starttls.enable", "true")
                }
                put("mail.smtp.host", smtpHost)
                put("mail.smtp.port", smtpPort.toString())
                put("mail.smtp.user", smtpUsername)
                put("mail.smtp.ssl.protocols", "TLSv1.2")
                put("mail.smtp.connectiontimeout", smtpTimeoutMs.toString())
                put("mail.smtp.timeout", smtpTimeoutMs.toString())
                put("mail.smtp.writetimeout", smtpTimeoutMs.toString())
            }
            
            val session = Session.getInstance(props, object : Authenticator() {
                override fun getPasswordAuthentication(): PasswordAuthentication {
                    return PasswordAuthentication(smtpUsername, smtpPassword)
                }
            })
            
            val message = MimeMessage(session).apply {
                setFrom(InternetAddress(fromEmail, fromName))
                setRecipients(Message.RecipientType.TO, InternetAddress.parse(toEmail))
                this.subject = subject
                
                if (htmlBody == textBody) {
                    setText(textBody, "UTF-8")
                } else {
                    // Create multipart message for HTML + Text
                    val multipart = MimeMultipart("alternative")
                    
                    val textPart = MimeBodyPart().apply {
                        setText(textBody, "UTF-8")
                    }
                    multipart.addBodyPart(textPart)
                    
                    val htmlPart = MimeBodyPart().apply {
                        setContent(htmlBody, "text/html; charset=UTF-8")
                    }
                    multipart.addBodyPart(htmlPart)
                    
                    setContent(multipart)
                }
            }
            
            Transport.send(message)
            println("✅ Email sent to $toEmail")
            Result.success(Unit)
            
        } catch (e: Exception) {
            println("❌ Failed to send email to $toEmail: ${e.message}")
            Result.failure(e)
        }
    }
}
