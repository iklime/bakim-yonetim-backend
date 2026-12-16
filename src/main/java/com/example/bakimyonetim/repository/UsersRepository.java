package com.example.bakimyonetim.repository;

import com.example.bakimyonetim.entity.Users;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UsersRepository extends JpaRepository<Users, Long> {

    // E-posta adresine göre kullanıcı bulma (Giriş/Auth işlemleri için)
    Optional<Users> findByEmail(String email);

    // Kullanıcı koduna göre kullanıcı bulma
    Optional<Users> findByKullaniciKodu(String kullaniciKodu);

    // Rol ve Fabrikaya göre kullanıcı bulma (Örn: Otomatik teknisyen ataması için)
    List<Users> findByRolAndFactoryEntityId(com.example.bakimyonetim.enums.UserRole rol, Long factoryEntityId);

    // Rol ve Departmana göre kullanıcı bulma (Toplu bildirimler için)
    List<Users> findByRolAndDepartmentId(com.example.bakimyonetim.enums.UserRole rol, Long departmentId);
}