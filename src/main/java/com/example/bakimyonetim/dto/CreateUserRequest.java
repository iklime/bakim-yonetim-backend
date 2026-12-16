package com.example.bakimyonetim.dto;

import com.example.bakimyonetim.enums.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * Admin'in yeni personel eklerken kullandığı DTO.
 * Şifre alanı yoktur — giriş yalnızca Kurumsal Kod + E-posta OTP ile yapılır.
 */
@Getter
@Setter
public class CreateUserRequest {

    @NotBlank(message = "Kullanıcı kodu boş olamaz.")
    private String kullaniciKodu;

    @NotBlank(message = "Ad boş olamaz.")
    private String ad;

    @NotBlank(message = "Soyad boş olamaz.")
    private String soyad;

    @NotBlank(message = "E-posta boş olamaz.")
    @Email(message = "Geçerli bir e-posta adresi giriniz.")
    private String email;

    @NotNull(message = "Rol seçilmelidir.")
    private UserRole rol;

    @NotNull(message = "Tesis seçilmelidir.")
    private Long entityId;

    private Long departmentId; // Opsiyonel — bazı roller departmansız olabilir
}
