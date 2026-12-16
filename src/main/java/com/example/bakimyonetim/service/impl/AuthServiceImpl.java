package com.example.bakimyonetim.service.impl;

import com.example.bakimyonetim.dto.AuthResponse;
import com.example.bakimyonetim.entity.Users;
import com.example.bakimyonetim.repository.UsersRepository;
import com.example.bakimyonetim.security.JwtService;
import com.example.bakimyonetim.service.AuthService;
import com.example.bakimyonetim.service.EmailService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UsersRepository usersRepository;
    private final JwtService jwtService;
    private final EmailService emailService;

    /**
     * Adım 1 — Tez mantığı (Bölüm 3.2):
     * Kullanıcı kodu sistemde varsa rastgele 6 haneli OTP üretilir,
     * veritabanına yazılır ve kullanıcının kayıtlı mail adresine gönderilir.
     */
    @Override
    @Transactional
    public void sendVerificationCode(String kullaniciKodu) {
        Users user = usersRepository.findByKullaniciKodu(kullaniciKodu)
                .orElseThrow(() -> new RuntimeException(
                        "'" + kullaniciKodu + "' kodlu kullanıcı sistemde bulunamadı."));

        // Hesap aktif mi?
        if (user.getIsActive() == null || !user.getIsActive()) {
            throw new RuntimeException("Bu kullanıcı hesabı pasif durumdadır. Yöneticinizle iletişime geçiniz.");
        }

        // Kriptografik olarak güvenli 6 haneli rastgele OTP üret
        SecureRandom secureRandom = new SecureRandom();
        String verificationCode = String.valueOf(secureRandom.nextInt(900000) + 100000);

        // OTP'yi ve 5 dakikalık geçerlilik süresini kaydet
        user.setVerificationCode(verificationCode);
        user.setVerificationCodeExpiry(LocalDateTime.now().plusMinutes(5));
        usersRepository.save(user);

        // Kayıtlı e-posta adresine gönder
        emailService.sendVerificationEmail(user.getEmail(), user.getAd(), verificationCode);
    }

    /**
     * Adım 2 — Tez mantığı (Bölüm 3.2):
     * Kullanıcının girdiği OTP veritabanındaki değerle karşılaştırılır.
     * Eşleşiyorsa OTP temizlenir ve JWT token üretilerek geri döndürülür.
     * Eşleşmiyorsa RuntimeException fırlatılır — frontend'de hata mesajı gösterilir.
     */
    @Override
    @Transactional
    public AuthResponse verifyCode(String kullaniciKodu, String kod) {
        Users user = usersRepository.findByKullaniciKodu(kullaniciKodu)
                .orElseThrow(() -> new RuntimeException(
                        "'" + kullaniciKodu + "' kodlu kullanıcı sistemde bulunamadı."));

        // OTP eşleşme kontrolü
        if (user.getVerificationCode() == null || !user.getVerificationCode().equals(kod)) {
            throw new RuntimeException("Hatalı doğrulama kodu. Lütfen tekrar deneyiniz.");
        }

        // OTP süre (TTL) kontrolü
        if (user.getVerificationCodeExpiry() == null || LocalDateTime.now().isAfter(user.getVerificationCodeExpiry())) {
            throw new RuntimeException("Doğrulama kodunun süresi dolmuş. Lütfen yeni bir kod isteyiniz.");
        }

        // Güvenlik: Kullanılan OTP'yi hemen temizle (tek kullanımlık)
        user.setVerificationCode(null);
        user.setVerificationCodeExpiry(null);
        usersRepository.save(user);

        // JWT token üret ve AuthResponse döndür
        String token = jwtService.generateToken(user.getEmail(), user.getRol().name());

        return AuthResponse.builder()
                .token(token)
                .email(user.getEmail())
                .adSoyad(user.getAd() + " " + user.getSoyad())
                .role(user.getRol())
                .id(user.getId())
                .departmentId(user.getDepartment() != null ? user.getDepartment().getId() : null)
                .build();
    }
}