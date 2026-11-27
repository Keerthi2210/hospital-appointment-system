package com.hams.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.hams.entity.Specialization;

public interface SpecializationRepository extends JpaRepository<Specialization, Long> {

    boolean existsByNameIgnoreCase(String name);

    List<Specialization> findAllByOrderByNameAsc();
}