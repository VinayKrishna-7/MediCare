package com.medicare.service;

import com.medicare.dto.PagedResponse;
import com.medicare.dto.PatientDto;
import com.medicare.dto.UpdatePatientRequest;
import com.medicare.entity.Patient;
import com.medicare.exception.ResourceNotFoundException;
import com.medicare.mapper.MediCareMapper;
import com.medicare.repository.PatientRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PatientService {

    private final PatientRepository patientRepository;
    private final MediCareMapper mapper;

    public PatientService(PatientRepository patientRepository, MediCareMapper mapper) {
        this.patientRepository = patientRepository;
        this.mapper = mapper;
    }

    public PatientDto getMyProfile(String email) {
        Patient patient = patientRepository.findByUserEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));
        return mapper.toPatientDto(patient);
    }

    @Transactional
    public PatientDto updateMyProfile(String email, UpdatePatientRequest request) {
        Patient patient = patientRepository.findByUserEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));
        applyUpdates(patient, request);
        return mapper.toPatientDto(patientRepository.save(patient));
    }

    public PatientDto getPatientById(Long id) {
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with id: " + id));
        return mapper.toPatientDto(patient);
    }

    @Transactional
    public PatientDto updatePatientById(Long id, UpdatePatientRequest request) {
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with id: " + id));
        applyUpdates(patient, request);
        return mapper.toPatientDto(patientRepository.save(patient));
    }

    public PagedResponse<PatientDto> searchPatients(String keyword, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
        Page<PatientDto> result = patientRepository.searchPatients(keyword, pageable)
                .map(mapper::toPatientDto);
        return PagedResponse.from(result);
    }

    private void applyUpdates(Patient patient, UpdatePatientRequest request) {
        patient.getUser().setFullName(request.getFullName().trim());
        patient.getUser().setPhone(request.getPhone());
        patient.setDateOfBirth(request.getDateOfBirth());
        patient.setGender(request.getGender());
        patient.setBloodGroup(request.getBloodGroup());
        patient.setAddress(request.getAddress());
        patient.setEmergencyContactName(request.getEmergencyContactName());
        patient.setEmergencyContactPhone(request.getEmergencyContactPhone());
        patient.setAllergies(request.getAllergies());
        patient.setMedicalHistory(request.getMedicalHistory());
    }
}
