package com.example.bakimyonetim.service;

public interface EmailService {
    void sendVerificationEmail(String toEmail, String firstName, String verificationCode);
}