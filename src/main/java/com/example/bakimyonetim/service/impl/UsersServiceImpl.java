package com.example.bakimyonetim.service.impl;

import com.example.bakimyonetim.dto.CreateUserRequest;
import com.example.bakimyonetim.dto.UpdateUserRequest;
import com.example.bakimyonetim.entity.Department;
import com.example.bakimyonetim.entity.FactoryEntity;
import com.example.bakimyonetim.entity.Users;
import com.example.bakimyonetim.repository.DepartmentRepository;
import com.example.bakimyonetim.repository.FactoryEntityRepository;
import com.example.bakimyonetim.repository.UsersRepository;
import com.example.bakimyonetim.service.UsersService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UsersServiceImpl implements UsersService {

    @Autowired
    private UsersRepository usersRepository;

    @Autowired
    private FactoryEntityRepository factoryEntityRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    /**
     * Admin panelinden yeni kullanıcı oluşturma (şifre YOK — OTP ile giriş).
     * Kullanıcı kodu benzersiz olmalı, e-posta benzersiz olmalı.
     */
    @Override
    @Transactional
    public Users createFromDto(CreateUserRequest request) {
        if (usersRepository.findByKullaniciKodu(request.getKullaniciKodu()).isPresent()) {
            throw new RuntimeException("Bu kullanıcı kodu zaten kullanımda: " + request.getKullaniciKodu());
        }
        if (usersRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new RuntimeException("Bu e-posta adresi zaten kayıtlı: " + request.getEmail());
        }

        FactoryEntity factory = factoryEntityRepository.findById(request.getEntityId())
                .orElseThrow(() -> new RuntimeException("Tesis bulunamadı: ID=" + request.getEntityId()));

        Department department = null;
        if (request.getDepartmentId() != null) {
            department = departmentRepository.findById(request.getDepartmentId())
                    .orElseThrow(() -> new RuntimeException("Departman bulunamadı: ID=" + request.getDepartmentId()));
        }

        Users newUser = new Users();
        newUser.setKullaniciKodu(request.getKullaniciKodu());
        newUser.setAd(request.getAd());
        newUser.setSoyad(request.getSoyad());
        newUser.setEmail(request.getEmail());
        newUser.setRol(request.getRol());
        newUser.setFactoryEntity(factory);
        newUser.setDepartment(department);
        newUser.setIsActive(true);
        // Şifre: OTP ile giriş yapıldığından boş string — Spring Security'nin
        // şifre kontrolü bu endpoint'te devreye girmez.
        newUser.setSifre("");

        System.out.println("--- DEBUG BEFORE SAVE ---");
        System.out.println("Kullanici: " + newUser.getKullaniciKodu());
        System.out.println("Tesis (factoryEntity): " + (newUser.getFactoryEntity() != null ? newUser.getFactoryEntity().getId() : "NULL"));
        System.out.println("Departman: " + (newUser.getDepartment() != null ? newUser.getDepartment().getId() : "NULL"));
        System.out.println("IsActive: " + newUser.getIsActive());
        System.out.println("Sifre: '" + newUser.getSifre() + "'");
        System.out.println("-------------------------");

        return usersRepository.save(newUser);
    }

    /**
     * Admin panelinden mevcut kullanıcıyı güncelleme.
     */
    @Override
    public Users updateFromDto(Long id, UpdateUserRequest request) {
        Users user = findById(id);

        user.setAd(request.getAd());
        user.setSoyad(request.getSoyad());
        user.setEmail(request.getEmail());
        user.setRol(request.getRol());

        if (request.getDepartmentId() != null) {
            Department dept = departmentRepository.findById(request.getDepartmentId())
                    .orElseThrow(() -> new RuntimeException("Departman bulunamadı: ID=" + request.getDepartmentId()));
            user.setDepartment(dept);
        } else {
            user.setDepartment(null);
        }

        return usersRepository.save(user);
    }

    /**
     * Kullanıcıyı kalıcı silmek yerine aktif/pasif yapar (soft delete).
     * Pasif kullanıcı sisteme giremez (AuthServiceImpl'deki isActive kontrolü engeller).
     */
    @Override
    public void toggleActive(Long id) {
        Users user = findById(id);
        user.setIsActive(!Boolean.TRUE.equals(user.getIsActive()));
        usersRepository.save(user);
    }

    @Override
    public Users save(Users user) {
        return usersRepository.save(user);
    }

    @Override
    public List<Users> findAll() {
        return usersRepository.findAll();
    }

    @Override
    public Users findById(Long id) {
        return usersRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı: " + id));
    }

    @Override
    public void delete(Long id) {
        usersRepository.deleteById(id);
    }

    @Override
    public Users update(Long id, Users user) {
        Users mevcut = findById(id);
        mevcut.setAd(user.getAd());
        mevcut.setSoyad(user.getSoyad());
        mevcut.setEmail(user.getEmail());
        mevcut.setSifre(user.getSifre());
        mevcut.setKullaniciKodu(user.getKullaniciKodu());
        mevcut.setRol(user.getRol());
        mevcut.setIsActive(user.getIsActive());
        mevcut.setDepartment(user.getDepartment());
        mevcut.setFactoryEntity(user.getFactoryEntity());
        return usersRepository.save(mevcut);
    }
}