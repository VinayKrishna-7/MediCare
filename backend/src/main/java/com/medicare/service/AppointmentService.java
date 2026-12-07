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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final UserRepository userRepository;
    private final DoctorAvailabilityRepository availabilityRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final BillRepository billRepository;
    private final NotificationService notificationService;
    private final MediCareMapper mapper;

    public AppointmentService(
            AppointmentRepository appointmentRepository,
            DoctorRepository doctorRepository,
            PatientRepository patientRepository,
            UserRepository userRepository,
            DoctorAvailabilityRepository availabilityRepository,
            PrescriptionRepository prescriptionRepository,
            BillRepository billRepository,
            NotificationService notificationService,
            MediCareMapper mapper
    ) {
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
        this.availabilityRepository = availabilityRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.billRepository = billRepository;
        this.notificationService = notificationService;
        this.mapper = mapper;
    }

    @Transactional
    public AppointmentDto bookAppointment(String callerEmail, BookAppointmentRequest request) {
        User caller = getUserByEmail(callerEmail);
        Patient patient = resolveTargetPatient(caller, request.getPatientId());

        // Lock doctor row to serialize concurrent bookings for this doctor and prevent double booking.
        Doctor doctor = doctorRepository.findByIdForUpdate(request.getDoctorId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found with id: " + request.getDoctorId()));

        if (!doctor.isAvailableForBooking() || !doctor.getUser().isActive()) {
            throw new BadRequestException("Doctor is currently unavailable for appointments");
        }

        validateSlotWithinAvailability(doctor.getId(), request.getAppointmentDate(), request.getAppointmentTime());

        boolean alreadyBooked = appointmentRepository.existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatusNot(
                doctor.getId(),
                request.getAppointmentDate(),
                request.getAppointmentTime(),
                AppointmentStatus.CANCELLED
        );
        if (alreadyBooked) {
            throw new ConflictException("Selected time slot is already booked for Dr. " + doctor.getUser().getFullName());
        }

        Appointment appointment = new Appointment();
        appointment.setAppointmentCode("APT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        appointment.setPatient(patient);
        appointment.setDoctor(doctor);
        appointment.setAppointmentDate(request.getAppointmentDate());
        appointment.setAppointmentTime(request.getAppointmentTime());
        appointment.setStatus(AppointmentStatus.CONFIRMED);
        appointment.setReason(request.getReason());
        appointment.setNotes(request.getNotes());

        Appointment saved = appointmentRepository.save(appointment);

        notificationService.send(
                patient.getUser(),
                "Appointment Confirmed",
                String.format("Your appointment %s with Dr. %s is confirmed for %s at %s.",
                        saved.getAppointmentCode(), doctor.getUser().getFullName(),
                        saved.getAppointmentDate(), saved.getAppointmentTime()),
                NotificationType.APPOINTMENT_CONFIRMED
        );
        notificationService.send(
                doctor.getUser(),
                "New Appointment Scheduled",
                String.format("New appointment %s with %s on %s at %s.",
                        saved.getAppointmentCode(), patient.getUser().getFullName(),
                        saved.getAppointmentDate(), saved.getAppointmentTime()),
                NotificationType.APPOINTMENT_CONFIRMED
        );

        return toDto(saved);
    }

    @Transactional
    public AppointmentDto rescheduleAppointment(Long appointmentId, String callerEmail, RescheduleAppointmentRequest request) {
        User caller = getUserByEmail(callerEmail);
        Appointment appointment = getAppointmentOrThrow(appointmentId);
        verifyAppointmentAccess(caller, appointment);

        if (appointment.getStatus() == AppointmentStatus.CANCELLED || appointment.getStatus() == AppointmentStatus.COMPLETED) {
            throw new BadRequestException("Cannot reschedule a completed or cancelled appointment");
        }

        Doctor doctor = doctorRepository.findByIdForUpdate(appointment.getDoctor().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));

        validateSlotWithinAvailability(doctor.getId(), request.getAppointmentDate(), request.getAppointmentTime());

        boolean conflict = appointmentRepository.existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatusNotAndIdNot(
                doctor.getId(),
                request.getAppointmentDate(),
                request.getAppointmentTime(),
                AppointmentStatus.CANCELLED,
                appointment.getId()
        );
        if (conflict) {
            throw new ConflictException("Selected time slot is already booked");
        }

        appointment.setAppointmentDate(request.getAppointmentDate());
        appointment.setAppointmentTime(request.getAppointmentTime());
        appointment.setStatus(AppointmentStatus.RESCHEDULED);
        if (request.getReason() != null && !request.getReason().isBlank()) {
            appointment.setReason(request.getReason());
        }

        Appointment saved = appointmentRepository.save(appointment);

        notificationService.send(
                appointment.getPatient().getUser(),
                "Appointment Rescheduled",
                String.format("Appointment %s with Dr. %s has been rescheduled to %s at %s.",
                        saved.getAppointmentCode(), doctor.getUser().getFullName(),
                        saved.getAppointmentDate(), saved.getAppointmentTime()),
                NotificationType.APPOINTMENT_RESCHEDULED
        );
        notificationService.send(
                doctor.getUser(),
                "Appointment Rescheduled",
                String.format("Appointment %s for %s has been moved to %s at %s.",
                        saved.getAppointmentCode(), appointment.getPatient().getUser().getFullName(),
                        saved.getAppointmentDate(), saved.getAppointmentTime()),
                NotificationType.APPOINTMENT_RESCHEDULED
        );

        return toDto(saved);
    }

    @Transactional
    public AppointmentDto cancelAppointment(Long appointmentId, String callerEmail, CancelAppointmentRequest request) {
        User caller = getUserByEmail(callerEmail);
        Appointment appointment = getAppointmentOrThrow(appointmentId);
        verifyAppointmentAccess(caller, appointment);

        if (appointment.getStatus() == AppointmentStatus.COMPLETED) {
            throw new BadRequestException("Completed appointments cannot be cancelled");
        }
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            return toDto(appointment);
        }

        appointment.setStatus(AppointmentStatus.CANCELLED);
        appointment.setCancellationReason(request != null ? request.getCancellationReason() : null);
        Appointment saved = appointmentRepository.save(appointment);

        notificationService.send(
                appointment.getPatient().getUser(),
                "Appointment Cancelled",
                String.format("Appointment %s with Dr. %s on %s at %s has been cancelled.",
                        saved.getAppointmentCode(), appointment.getDoctor().getUser().getFullName(),
                        saved.getAppointmentDate(), saved.getAppointmentTime()),
                NotificationType.APPOINTMENT_CANCELLED
        );
        notificationService.send(
                appointment.getDoctor().getUser(),
                "Appointment Cancelled",
                String.format("Appointment %s with %s on %s at %s was cancelled.",
                        saved.getAppointmentCode(), appointment.getPatient().getUser().getFullName(),
                        saved.getAppointmentDate(), saved.getAppointmentTime()),
                NotificationType.APPOINTMENT_CANCELLED
        );

        return toDto(saved);
    }

    @Transactional
    public AppointmentDto updateStatus(Long appointmentId, String callerEmail, UpdateAppointmentStatusRequest request) {
        User caller = getUserByEmail(callerEmail);
        Appointment appointment = getAppointmentOrThrow(appointmentId);
        RoleName role = caller.getRole().getName();
        if (role == RoleName.PATIENT) {
            throw new AccessDeniedException("Patients cannot change appointment status directly");
        }
        if (role == RoleName.DOCTOR && !appointment.getDoctor().getUser().getId().equals(caller.getId())) {
            throw new AccessDeniedException("Doctors can only update their own appointments");
        }

        appointment.setStatus(request.getStatus());
        if (request.getNotes() != null) {
            appointment.setNotes(request.getNotes());
        }
        return toDto(appointmentRepository.save(appointment));
    }

    @Transactional
    public void sendReminder(Long appointmentId) {
        Appointment appointment = getAppointmentOrThrow(appointmentId);
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new BadRequestException("Cannot send reminder for a cancelled appointment");
        }
        notificationService.send(
                appointment.getPatient().getUser(),
                "Appointment Reminder",
                String.format("Reminder: You have an appointment (%s) with Dr. %s on %s at %s.",
                        appointment.getAppointmentCode(),
                        appointment.getDoctor().getUser().getFullName(),
                        appointment.getAppointmentDate(),
                        appointment.getAppointmentTime()),
                NotificationType.APPOINTMENT_REMINDER
        );
    }

    public AppointmentDto getById(Long appointmentId, String callerEmail) {
        User caller = getUserByEmail(callerEmail);
        Appointment appointment = getAppointmentOrThrow(appointmentId);
        verifyAppointmentAccess(caller, appointment);
        return toDto(appointment);
    }

    public PagedResponse<AppointmentDto> getAppointments(
            String callerEmail,
            AppointmentStatus status,
            LocalDate date,
            int page,
            int size
    ) {
        User caller = getUserByEmail(callerEmail);
        RoleName role = caller.getRole().getName();

        Long patientId = null;
        Long doctorId = null;
        if (role == RoleName.PATIENT) {
            patientId = patientRepository.findByUserId(caller.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"))
                    .getId();
        } else if (role == RoleName.DOCTOR) {
            doctorId = doctorRepository.findByUserId(caller.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found"))
                    .getId();
        }

        PageRequest pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "appointmentDate").and(Sort.by(Sort.Direction.DESC, "appointmentTime"))
        );

        Page<AppointmentDto> result = appointmentRepository
                .searchAppointments(patientId, doctorId, status, date, pageable)
                .map(this::toDto);
        return PagedResponse.from(result);
    }

    private Patient resolveTargetPatient(User caller, Long requestedPatientId) {
        RoleName role = caller.getRole().getName();
        if (role == RoleName.PATIENT) {
            return patientRepository.findByUserId(caller.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));
        }
        if (requestedPatientId == null) {
            throw new BadRequestException("patientId is required when booking on behalf of a patient");
        }
        return patientRepository.findById(requestedPatientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with id: " + requestedPatientId));
    }

    private void validateSlotWithinAvailability(Long doctorId, LocalDate date, LocalTime time) {
        if (date.equals(LocalDate.now()) && !time.isAfter(LocalTime.now())) {
            throw new BadRequestException("Cannot book a time slot in the past");
        }
        DoctorAvailability availability = availabilityRepository
                .findByDoctorIdAndDayOfWeek(doctorId, date.getDayOfWeek())
                .filter(DoctorAvailability::isActive)
                .orElseThrow(() -> new BadRequestException("Doctor is not available on " + date.getDayOfWeek()));

        int step = availability.getSlotDurationMinutes();
        if (time.isBefore(availability.getStartTime()) || time.plusMinutes(step).isAfter(availability.getEndTime())) {
            throw new BadRequestException("Requested time is outside doctor's working hours");
        }

        long minutesFromStart = java.time.Duration.between(availability.getStartTime(), time).toMinutes();
        if (minutesFromStart % step != 0) {
            throw new BadRequestException("Requested time does not match slot interval of " + step + " minutes");
        }
    }

    private void verifyAppointmentAccess(User caller, Appointment appointment) {
        RoleName role = caller.getRole().getName();
        if (role == RoleName.ADMIN || role == RoleName.RECEPTIONIST) {
            return;
        }
        if (role == RoleName.PATIENT && appointment.getPatient().getUser().getId().equals(caller.getId())) {
            return;
        }
        if (role == RoleName.DOCTOR && appointment.getDoctor().getUser().getId().equals(caller.getId())) {
            return;
        }
        throw new AccessDeniedException("You do not have permission to access this appointment");
    }

    private Appointment getAppointmentOrThrow(Long id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found with id: " + id));
    }

    private User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private AppointmentDto toDto(Appointment appointment) {
        boolean hasPrescription = prescriptionRepository.existsByAppointmentId(appointment.getId());
        boolean hasBill = billRepository.existsByAppointmentId(appointment.getId());
        return mapper.toAppointmentDto(appointment, hasPrescription, hasBill);
    }
}
