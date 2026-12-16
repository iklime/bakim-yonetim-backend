package com.example.bakimyonetim.controller;

import com.example.bakimyonetim.dto.AuthResponse;
import com.example.bakimyonetim.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    /**
     * Adım 1 — Tezde tarif edilen 2 adımlı giriş mekanizması:
     * Kullanıcı kurumsal kodunu gönderir.
     * Sistemde kayıtlıysa, mailine 6 haneli OTP kodu gönderilir.
     */
    @PostMapping("/send-code")
    public ResponseEntity<String> sendVerificationCode(@RequestParam String kullaniciKodu) {
        authService.sendVerificationCode(kullaniciKodu);
        return ResponseEntity.ok("Doğrulama kodu e-posta adresinize gönderildi.");
    }

    /**
     * Adım 2 — Kullanıcı aldığı OTP kodunu doğrular.
     * Kod eşleşirse JWT token döner ve giriş tamamlanır.
     * Kod hatalıysa 500 hatası fırlatılır — frontend bunu hata mesajı olarak gösterir.
     */
    @PostMapping("/verify-code")
    public ResponseEntity<AuthResponse> verifyCode(
            @RequestParam String kullaniciKodu,
            @RequestParam String kod) {
        AuthResponse response = authService.verifyCode(kullaniciKodu, kod);
        return ResponseEntity.ok(response);
    }
}