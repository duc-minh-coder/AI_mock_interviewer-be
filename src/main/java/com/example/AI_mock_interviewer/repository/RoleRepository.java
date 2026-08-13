package com.example.AI_mock_interviewer.repository;

import com.example.AI_mock_interviewer.entity.Roles;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RoleRepository extends JpaRepository<Roles, String> {
    Optional<Roles> findByCode(String code);

    Boolean existsByCode(String code);
}
