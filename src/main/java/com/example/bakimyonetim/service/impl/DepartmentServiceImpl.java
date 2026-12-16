package com.example.bakimyonetim.service.impl;

import com.example.bakimyonetim.entity.Department;
import com.example.bakimyonetim.repository.DepartmentRepository;
import com.example.bakimyonetim.repository.FactoryEntityRepository;
import com.example.bakimyonetim.repository.UsersRepository;
import com.example.bakimyonetim.service.DepartmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DepartmentServiceImpl implements DepartmentService {

    @Autowired
    private DepartmentRepository departmentRepository;
    
    @Autowired
    private UsersRepository usersRepository;
    
    @Autowired
    private FactoryEntityRepository factoryEntityRepository;

    @Override
    public Department save(Department department) {
        if (department.getFactoryEntity() != null && department.getFactoryEntity().getId() != null) {
            department.setFactoryEntity(factoryEntityRepository.findById(department.getFactoryEntity().getId()).orElse(null));
        }
        if (department.getSef() != null && department.getSef().getId() != null) {
            department.setSef(usersRepository.findById(department.getSef().getId()).orElse(null));
        }
        if (department.getYonetici() != null && department.getYonetici().getId() != null) {
            department.setYonetici(usersRepository.findById(department.getYonetici().getId()).orElse(null));
        }
        return departmentRepository.save(department);
    }

    @Override
    public List<Department> findAll() {
        return departmentRepository.findAll();
    }

    @Override
    public Department findById(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Bölüm bulunamadı: " + id));
    }

    @Override
    public Department update(Long id, Department department) {
        Department mevcut = findById(id);
        mevcut.setAd(department.getAd());
        
        if (department.getFactoryEntity() != null && department.getFactoryEntity().getId() != null) {
            mevcut.setFactoryEntity(factoryEntityRepository.findById(department.getFactoryEntity().getId()).orElse(null));
        } else {
            mevcut.setFactoryEntity(null);
        }
        
        if (department.getSef() != null && department.getSef().getId() != null) {
            mevcut.setSef(usersRepository.findById(department.getSef().getId()).orElse(null));
        } else {
            mevcut.setSef(null);
        }
        
        if (department.getYonetici() != null && department.getYonetici().getId() != null) {
            mevcut.setYonetici(usersRepository.findById(department.getYonetici().getId()).orElse(null));
        } else {
            mevcut.setYonetici(null);
        }
        
        return departmentRepository.save(mevcut);
    }

    @Override
    public void delete(Long id) {
        departmentRepository.deleteById(id);
    }
}