package com.example.bakimyonetim.service;

import com.example.bakimyonetim.dto.CreateUserRequest;
import com.example.bakimyonetim.dto.UpdateUserRequest;
import com.example.bakimyonetim.entity.Users;

import java.util.List;

public interface UsersService {
    Users createFromDto(CreateUserRequest request);
    Users updateFromDto(Long id, UpdateUserRequest request);
    void toggleActive(Long id);

    List<Users> findAll();
    Users findById(Long id);
    void delete(Long id);

    // Geriye dönük uyumluluk için korunuyor
    Users save(Users user);
    Users update(Long id, Users user);
}
