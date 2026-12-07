package com.medicare.service;

import com.medicare.dto.*;
import com.medicare.entity.*;
import com.medicare.exception.BadRequestException;
import com.medicare.exception.ConflictException;
import com.medicare.exception.ResourceNotFoundException;
import com.medicare.mapper.MediCareMapper;
import com.medicare.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class DoctorService {

    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final SpecializationRepository specializationRepository;
    private final DoctorAvailabilityRepository availabilityRepository;
    private final AppointmentRepository appointmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final MediCareMapper mapper;

    public DoctorService(
            DoctorRepository doctorRepository,
            UserRepository userRepository,
            RoleRepository roleRepository,
            SpecializationRepository specializationRepository,
            DoctorAvailabilityRepository availabilityRepository,
            AppointmentRepository appointmentRepository,
            PasswordEncoder passwordEncoder,
            MediCareMapper mapper
    ) {
        this.doctorRepository = doctorRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.specializationRepository = specializationRepository;
        this.availabilityRepository = availabilityRepository;
        this.appointmentRepository = appointmentRepository;
        this.passwordEncoder = passwordEncoder;
        this.mapper = mapper;
    }

    public PagedResponse<DoctorDto> searchDoctors(
            Long specializationId,
            String keyword,
            boolean availableOnly,
            int page,
            int size,
            String sortBy,
            String sortDir
    ) {
        Sort.Direction direction = "desc".equalsIgnoreCase(sortDir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        String safeSort = switch (sortBy == null ? "" : sortBy) {
            case "consultationFee", "experienceYears", "id" -> sortBy;
            default -> "id";
        };
        PageRequest pageable = PageRequest.of(page, size, Sort.by(direction, safeSort));
        Page<DoctorDto> result = doctorRepository
                .searchDoctors(specializationId, keyword, availableOnly, pageable)
                .map(mapper::toDoctorDto);
        return PagedResponse.from(result);
    }

    public DoctorDto getDoctorById(Long id) {
        Doctor doctor = doctorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found with id: " + id));
        return mapper.toDoctorDto(doctor);
    }

    public DoctorDto getMyProfile(String email) {
        Doctor doctor = doctorRepository.findByUserEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found"));
        return mapper.toDoctorDto(doctor);
    }

    @Transactional
    public DoctorDto createDoctor(CreateDoctorRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Email already registered: " + email);
        }
        if (doctorRepository.existsByLicenseNumber(request.getLicenseNumber().trim())) {
            throw new ConflictException("License number already exists: " + request.getLicenseNumber());
        }

        Role doctorRole = roleRepository.findByName(RoleName.DOCTOR)
                .orElseThrow(() -> new ResourceNotFoundException("DOCTOR role not configured"));
        Specialization specialization = specializationRepository.findById(request.getSpecializationId())
                .orElseThrow(() -> new ResourceNotFoundException("Specialization not found"));

        User user = new User();
        user.setFullName(request.getFullName().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setPhone(request.getPhone());
        user.setRole(doctorRole);
        user.setActive(true);
        User savedUser = userRepository.save(user);

        Doctor doctor = new Doctor();
        doctor.setUser(savedUser);
        doctor.setSpecialization(specialization);
        doctor.setLicenseNumber(request.getLicenseNumber().trim());
        doctor.setQualification(request.getQualification().trim());
        doctor.setExperienceYears(request.getExperienceYears() != null ? request.getExperienceYears() : 0);
        doctor.setConsultationFee(request.getConsultationFee());
        doctor.setBio(request.getBio());
        doctor.setAvailableForBooking(true);

        return mapper.toDoctorDto(doctorRepository.save(doctor));
    }

    @Transactional
    public DoctorDto updateDoctor(Long id, UpdateDoctorRequest request) {
        Doctor doctor = doctorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found with id: " + id));
        Specialization specialization = specializationRepository.findById(request.getSpecializationId())
                .orElseThrow(() -> new ResourceNotFoundException("Specialization not found"));

        doctor.getUser().setFullName(request.getFullName().trim());
        doctor.getUser().setPhone(request.getPhone());
        doctor.setSpecialization(specialization);
        doctor.setQualification(request.getQualification().trim());
        if (request.getExperienceYears() != null) {
            doctor.setExperienceYears(request.getExperienceYears());
        }
        doctor.setConsultationFee(request.getConsultationFee());
        doctor.setBio(request.getBio());
        if (request.getAvailableForBooking() != null) {
            doctor.setAvailableForBooking(request.getAvailableForBooking());
        }
        return mapper.toDoctorDto(doctorRepository.save(doctor));
    }

    @Transactional
    public DoctorAvailabilityDto upsertAvailability(Long doctorId, AvailabilityRequest request) {
        if (!request.getEndTime().isAfter(request.getStartTime())) {
            throw new BadRequestException("End time must be after start time");
        }
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found with id: " + doctorId));

        DoctorAvailability availability = availabilityRepository
                .findByDoctorIdAndDayOfWeek(doctorId, request.getDayOfWeek())
                .orElseGet(DoctorAvailability::new);

        availability.setDoctor(doctor);
        availability.setDayOfWeek(request.getDayOfWeek());
        availability.setStartTime(request.getStartTime());
        availability.setEndTime(request.getEndTime());
        availability.setSlotDurationMinutes(request.getSlotDurationMinutes());
        availability.setActive(request.isActive());

        return mapper.toAvailabilityDto(availabilityRepository.save(availability));
    }

    @Transactional
    public DoctorAvailabilityDto upsertMyAvailability(String email, AvailabilityRequest request) {
        Doctor doctor = doctorRepository.findByUserEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found"));
        return upsertAvailability(doctor.getId(), request);
    }

    public AvailableSlotsResponse getAvailableSlots(Long doctorId, LocalDate date) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found with id: " + doctorId));

        if (!doctor.isAvailableForBooking() || !doctor.getUser().isActive()) {
            return new AvailableSlotsResponse(doctor.getId(), doctor.getUser().getFullName(), date, List.of(), List.of());
        }

        DoctorAvailability availability = availabilityRepository
                .findByDoctorIdAndDayOfWeek(doctorId, date.getDayOfWeek())
                .filter(DoctorAvailability::isActive)
                .orElse(null);

        if (availability == null) {
            return new AvailableSlotsResponse(doctor.getId(), doctor.getUser().getFullName(), date, List.of(), List.of());
        }

        Set<LocalTime> bookedTimes = appointmentRepository
                .findByDoctorIdAndAppointmentDateAndStatusNot(doctorId, date, AppointmentStatus.CANCELLED)
                .stream()
                .map(Appointment::getAppointmentTime)
                .collect(Collectors.toSet());

        List<LocalTime> availableSlots = new ArrayList<>();
        List<LocalTime> bookedSlots = new ArrayList<>();

        LocalTime cursor = availability.getStartTime();
        int stepMinutes = availability.getSlotDurationMinutes();
        LocalTime nowTime = LocalTime.now();
        boolean isToday = date.equals(LocalDate.now());

        while (!cursor.plusMinutes(stepMinutes).isAfter(availability.getEndTime())) {
            if (bookedTimes.contains(cursor)) {
                bookedSlots.add(cursor);
            } else if (!isToday || cursor.isAfter(nowTime)) {
                availableSlots.add(cursor);
            }
            cursor = cursor.plusMinutes(stepMinutes);
        }

        return new AvailableSlotsResponse(
                doctor.getId(),
                doctor.getUser().getFullName(),
                date,
                availableSlots,
                bookedSlots
        );
    }
}
