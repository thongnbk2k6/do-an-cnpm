package com.example.backend.repository;

import com.example.backend.entity.Staff;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StaffRepository extends JpaRepository<Staff, UUID> {
}
