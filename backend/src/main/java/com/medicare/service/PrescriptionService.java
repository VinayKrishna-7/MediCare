package com.medicare.service;

import com.medicare.dto.CreatePrescriptionRequest;
import com.medicare.dto.PagedResponse;
import com.medicare.dto.PrescriptionDto;
import com.medicare.entity.*;
import com.medicare.exception.BadRequestException;
import com.medicare.exception.ConflictException;
import com.medicare.exception.ResourceNotFoundException;
import com.medicare.mapper.MediCareMapper;
import com.medicare.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PrescriptionService {

    private final PrescriptionRepository prescriptionRepository;
    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final NotificationService notificationService;
    private final MediCareMapper mapper;

    public PrescriptionService(
            PrescriptionRepository prescriptionRepository,
            AppointmentRepository appointmentRepository,
            UserRepository userRepository,
            PatientRepository patientRepository,
            DoctorRepository doctorRepository,
            NotificationService notificationService,
            MediCareMapper mapper
    ) {
        this.prescriptionRepository = prescriptionRepository;
        this.appointmentRepository = appointmentRepository;
        this.userRepository = userRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.notificationService = notificationService;
        this.mapper = mapper;
    }

    @Transactional
    public PrescriptionDto createPrescription(String callerEmail, CreatePrescriptionRequest request) {
        User caller = getUserByEmail(callerEmail);
        Appointment appointment = appointmentRepository.findById(request.getAppointmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));

        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new BadRequestException("Cannot issue prescription for a cancelled appointment");
        }
        if (prescriptionRepository.existsByAppointmentId(appointment.getId())) {
            throw new ConflictException("A prescription has already been created for this appointment");
        }

        RoleName role = caller.getRole().getName();
        if (role == RoleName.DOCTOR && !appointment.getDoctor().getUser().getId().equals(caller.getId())) {
            throw new AccessDeniedException("Only the assigned doctor can issue a prescription for this appointment");
        }

        Prescription prescription = new Prescription();
        prescription.setAppointment(appointment);
        prescription.setDoctor(appointment.getDoctor());
        prescription.setPatient(appointment.getPatient());
        prescription.setDiagnosis(request.getDiagnosis().trim());
        prescription.setClinicalNotes(request.getClinicalNotes());
        prescription.setFollowUpDate(request.getFollowUpDate());

        for (CreatePrescriptionRequest.MedicineItemRequest item : request.getMedicines()) {
            PrescriptionMedicine med = new PrescriptionMedicine();
            med.setMedicineName(item.getMedicineName().trim());
            med.setDosage(item.getDosage().trim());
            med.setFrequency(item.getFrequency().trim());
            med.setDurationDays(item.getDurationDays());
            med.setInstructions(item.getInstructions());
            prescription.addMedicine(med);
        }

        if (appointment.getStatus() != AppointmentStatus.COMPLETED) {
            appointment.setStatus(AppointmentStatus.COMPLETED);
            appointmentRepository.save(appointment);
        }

        Prescription saved = prescriptionRepository.save(prescription);

        notificationService.send(
                appointment.getPatient().getUser(),
                "New Prescription Issued",
                String.format("Dr. %s issued a prescription for appointment %s.",
                        appointment.getDoctor().getUser().getFullName(),
                        appointment.getAppointmentCode()),
                NotificationType.PRESCRIPTION_ISSUED
        );

        return mapper.toPrescriptionDto(saved);
    }

    public PrescriptionDto getByAppointmentId(Long appointmentId, String callerEmail) {
        User caller = getUserByEmail(callerEmail);
        Prescription prescription = prescriptionRepository.findByAppointmentId(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Prescription not found for appointment: " + appointmentId));
        verifyAccess(caller, prescription);
        return mapper.toPrescriptionDto(prescription);
    }

    public PagedResponse<PrescriptionDto> getPrescriptions(String callerEmail, int page, int size) {
        User caller = getUserByEmail(callerEmail);
        RoleName role = caller.getRole().getName();
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<PrescriptionDto> result;
        if (role == RoleName.PATIENT) {
            Patient patient = patientRepository.findByUserId(caller.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));
            result = prescriptionRepository.findByPatientId(patient.getId(), pageable)
                    .map(mapper::toPrescriptionDto);
        } else if (role == RoleName.DOCTOR) {
            Doctor doctor = doctorRepository.findByUserId(caller.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found"));
            result = prescriptionRepository.findByDoctorId(doctor.getId(), pageable)
                    .map(mapper::toPrescriptionDto);
        } else {
            result = prescriptionRepository.findAll(pageable)
                    .map(mapper::toPrescriptionDto);
        }
        return PagedResponse.from(result);
    }

    private void verifyAccess(User caller, Prescription prescription) {
        RoleName role = caller.getRole().getName();
        if (role == RoleName.ADMIN || role == RoleName.RECEPTIONIST) {
            return;
        }
        if (role == RoleName.PATIENT && prescription.getPatient().getUser().getId().equals(caller.getId())) {
            return;
        }
        if (role == RoleName.DOCTOR && prescription.getDoctor().getUser().getId().equals(caller.getId())) {
            return;
        }
        throw new AccessDeniedException("You do not have permission to view this prescription");
    }

    private User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
