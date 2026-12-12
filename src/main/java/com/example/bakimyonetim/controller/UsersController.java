package com.example.bakimyonetim.controller;

import com.example.bakimyonetim.dto.CreateUserRequest;
import com.example.bakimyonetim.dto.UpdateUserRequest;
import com.example.bakimyonetim.dto.UserResponse;
import com.example.bakimyonetim.entity.Users;
import com.example.bakimyonetim.service.UsersService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UsersController {

    @Autowired
    private UsersService usersService;

    /**
     * Yeni personel oluştur — şifre gerektirmez (OTP ile giriş).
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<UserResponse> create(@Valid @RequestBody CreateUserRequest request) {
        Users created = usersService.createFromDto(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(created));
    }

    @GetMapping
    public List<UserResponse> getAll() {
        return usersService.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @GetMapping("/{id}")
    public UserResponse getById(@PathVariable Long id) {
        return toResponse(usersService.findById(id));
    }

    /**
     * Mevcut personeli güncelle.
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public ResponseEntity<UserResponse> update(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest request) {
        Users updated = usersService.updateFromDto(id, request);
        return ResponseEntity.ok(toResponse(updated));
    }

    /**
     * Kullanıcıyı kalıcı silmek yerine aktif/pasif toggle yap (soft delete).
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{id}/toggle-active")
    public ResponseEntity<UserResponse> toggleActive(@PathVariable Long id) {
        usersService.toggleActive(id);
        return ResponseEntity.ok(toResponse(usersService.findById(id)));
    }

    /**
     * Kalıcı silme — yalnızca gerçekten gerektiğinde kullanılır.
     */
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        usersService.delete(id);
        return ResponseEntity.noContent().build();
    }

    private UserResponse toResponse(Users user) {
        return UserResponse.builder()
                .id(user.getId())
                .kullaniciKodu(user.getKullaniciKodu())
                .ad(user.getAd())
                .soyad(user.getSoyad())
                .email(user.getEmail())
                .rol(user.getRol())
                .factoryEntityId(user.getFactoryEntity() != null ? user.getFactoryEntity().getId() : null)
                .factoryEntityAdi(user.getFactoryEntity() != null ? user.getFactoryEntity().getAd() : null)
                .departmentId(user.getDepartment() != null ? user.getDepartment().getId() : null)
                .departmentAdi(user.getDepartment() != null ? user.getDepartment().getAd() : null)
                .isActive(user.getIsActive())
                .olusturmaTarihi(user.getOlusturmaTarihi())
                .build();
    }
}