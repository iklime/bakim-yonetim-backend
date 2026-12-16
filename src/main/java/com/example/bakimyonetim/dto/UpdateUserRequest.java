package com.example.bakimyonetim.dto;

import com.example.bakimyonetim.enums.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * Admin'in mevcut personeli güncellerken kullandığı DTO.
 */
@Getter
@Setter
public class UpdateUserRequest {

    @NotBlank(message = "Ad boş olamaz.")
    private String ad;

    @NotBlank(message = "Soyad boş olamaz.")
    private String soyad;

    @NotBlank(message = "E-posta boş olamaz.")
    @Email(message = "Geçerli bir e-posta adresi giriniz.")
    private String email;

    @NotNull(message = "Rol seçilmelidir.")
    private UserRole rol;

    private Long departmentId; // Opsiyonel
}
