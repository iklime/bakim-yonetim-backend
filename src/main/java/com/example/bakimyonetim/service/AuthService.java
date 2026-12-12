package com.example.bakimyonetim.service;

import com.example.bakimyonetim.dto.AuthResponse;

public interface AuthService {
    /**
     * Adım 1: Kullanıcıyı sisteme göre doğrular ve e-posta yoluyla OTP kodu gönderir.
     */
    void sendVerificationCode(String kullaniciKodu);

    /**
     * Adım 2: Kullanıcının girdiği OTP kodunu doğrular.
     * Başarılıysa JWT token içeren AuthResponse döner.
     * Başarısızsa RuntimeException fırlatır (GlobalExceptionHandler 500 ile karşılar).
     */
    AuthResponse verifyCode(String kullaniciKodu, String kod);
}