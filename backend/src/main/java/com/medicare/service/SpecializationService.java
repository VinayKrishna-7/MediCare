package com.medicare.service;

import com.medicare.dto.SpecializationDto;
import com.medicare.dto.SpecializationRequest;
import com.medicare.entity.Specialization;
import com.medicare.exception.ConflictException;
import com.medicare.exception.ResourceNotFoundException;
import com.medicare.mapper.MediCareMapper;
import com.medicare.repository.SpecializationRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SpecializationService {

    private final SpecializationRepository specializationRepository;
    private final MediCareMapper mapper;

    public SpecializationService(SpecializationRepository specializationRepository, MediCareMapper mapper) {
        this.specializationRepository = specializationRepository;
        this.mapper = mapper;
    }

    public List<SpecializationDto> getActiveSpecializations() {
        return specializationRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(mapper::toSpecializationDto)
                .toList();
    }

    public List<SpecializationDto> getAllSpecializations() {
        return specializationRepository.findAll(Sort.by(Sort.Direction.ASC, "name")).stream()
                .map(mapper::toSpecializationDto)
                .toList();
    }

    @Transactional
    public SpecializationDto createSpecialization(SpecializationRequest request) {
        if (specializationRepository.existsByNameIgnoreCase(request.getName().trim())) {
            throw new ConflictException("Specialization already exists: " + request.getName());
        }
        Specialization specialization = new Specialization();
        specialization.setName(request.getName().trim());
        specialization.setDescription(request.getDescription());
        specialization.setActive(request.isActive());
        return mapper.toSpecializationDto(specializationRepository.save(specialization));
    }

    @Transactional
    public SpecializationDto updateSpecialization(Long id, SpecializationRequest request) {
        Specialization specialization = specializationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Specialization not found with id: " + id));
        specialization.setName(request.getName().trim());
        specialization.setDescription(request.getDescription());
        specialization.setActive(request.isActive());
        return mapper.toSpecializationDto(specializationRepository.save(specialization));
    }
}
