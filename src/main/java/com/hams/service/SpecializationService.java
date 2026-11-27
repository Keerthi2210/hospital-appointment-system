package com.hams.service;

import com.hams.dto.request.SpecializationRequest;
import com.hams.dto.response.SpecializationResponse;
import com.hams.entity.Specialization;
import com.hams.exception.DuplicateResourceException;
import com.hams.exception.ResourceNotFoundException;
import com.hams.repository.SpecializationRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SpecializationService {

    private final SpecializationRepository specializationRepository;

    @Transactional(readOnly = true)
    public List<SpecializationResponse> getAll() {
        return specializationRepository.findAllByOrderByNameAsc()
                .stream()
                .map(SpecializationResponse::from)
                .toList();
    }

    @Transactional
    public SpecializationResponse create(SpecializationRequest request) {
        String name = request.name().trim();
        if (specializationRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Specialization '" + name + "' already exists");
        }
        Specialization specialization = new Specialization();
        specialization.setName(name);
        Specialization saved = specializationRepository.save(specialization);
        return SpecializationResponse.from(saved);
    }

    @Transactional
    public SpecializationResponse update(Long id, SpecializationRequest request) {
        Specialization specialization = specializationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Specialization with id " + id + " not found"));

        String newName = request.name().trim();
        boolean nameChanged = !specialization.getName().equalsIgnoreCase(newName);
        if (nameChanged && specializationRepository.existsByNameIgnoreCase(newName)) {
            throw new DuplicateResourceException("Specialization '" + newName + "' already exists");
        }
        specialization.setName(newName);
        return SpecializationResponse.from(specialization);
    }
}