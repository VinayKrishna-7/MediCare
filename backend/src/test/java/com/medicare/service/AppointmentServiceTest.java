package com.medicare.service;

import com.medicare.dto.AppointmentDto;
import com.medicare.dto.BookAppointmentRequest;
import com.medicare.entity.*;
import com.medicare.exception.ConflictException;
import com.medicare.mapper.MediCareMapper;
import com.medicare.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    @Mock private AppointmentRepository appointmentRepository;
    @Mock private DoctorRepository doctorRepository;
    @Mock private PatientRepository patientRepository;
    @Mock private UserRepository userRepository;
    @Mock private DoctorAvailabilityRepository availabilityRepository;
    @Mock private PrescriptionRepository prescriptionRepository;
    @Mock private BillRepository billRepository;
    @Mock private NotificationService notificationService;
    @Spy private MediCareMapper mapper = new MediCareMapper();

    @InjectMocks
    private AppointmentService appointmentService;

    private User patientUser;
    private Patient patient;
    private Doctor doctor;
    private LocalDate futureMonday;

    @BeforeEach
    void setUp() {
        patientUser = new User();
        patientUser.setId(1L);
        patientUser.setFullName("Rahul Verma");
        patientUser.setEmail("patient@medicare.com");
        patientUser.setRole(new Role(RoleName.PATIENT, "Patient"));
        patientUser.setActive(true);

        patient = new Patient();
        patient.setId(11L);
        patient.setUser(patientUser);

        User doctorUser = new User();
        doctorUser.setId(2L);
        doctorUser.setFullName("Dr. Vikram Sharma");
        doctorUser.setEmail("doctor@medicare.com");
        doctorUser.setRole(new Role(RoleName.DOCTOR, "Doctor"));
        doctorUser.setActive(true);

        Specialization spec = new Specialization();
        spec.setId(3L);
        spec.setName("Cardiology");

        doctor = new Doctor();
        doctor.setId(22L);
        doctor.setUser(doctorUser);
        doctor.setSpecialization(spec);
        doctor.setConsultationFee(new BigDecimal("800.00"));
        doctor.setAvailableForBooking(true);

        LocalDate d = LocalDate.now().plusDays(1);
        while (d.getDayOfWeek() != DayOfWeek.MONDAY) {
            d = d.plusDays(1);
        }
        futureMonday = d;
    }

    @Test
    void bookAppointment_availableSlot_succeedsAndNotifies() {
        DoctorAvailability availability = new DoctorAvailability();
        availability.setDoctor(doctor);
        availability.setDayOfWeek(DayOfWeek.MONDAY);
        availability.setStartTime(LocalTime.of(9, 0));
        availability.setEndTime(LocalTime.of(17, 0));
        availability.setSlotDurationMinutes(30);
        availability.setActive(true);

        BookAppointmentRequest request = new BookAppointmentRequest();
        request.setDoctorId(22L);
        request.setAppointmentDate(futureMonday);
        request.setAppointmentTime(LocalTime.of(10, 0));
        request.setReason("Annual checkup");

        when(userRepository.findByEmail("patient@medicare.com")).thenReturn(Optional.of(patientUser));
        when(patientRepository.findByUserId(1L)).thenReturn(Optional.of(patient));
        when(doctorRepository.findByIdForUpdate(22L)).thenReturn(Optional.of(doctor));
        when(availabilityRepository.findByDoctorIdAndDayOfWeek(22L, DayOfWeek.MONDAY)).thenReturn(Optional.of(availability));
        when(appointmentRepository.existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatusNot(
                22L, futureMonday, LocalTime.of(10, 0), AppointmentStatus.CANCELLED)).thenReturn(false);
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(inv -> {
            Appointment a = inv.getArgument(0);
            a.setId(100L);
            return a;
        });

        AppointmentDto result = appointmentService.bookAppointment("patient@medicare.com", request);

        assertEquals(AppointmentStatus.CONFIRMED, result.getStatus());
        assertEquals("Dr. Vikram Sharma", result.getDoctorName());
        verify(notificationService, times(2)).send(any(), any(), any(), eq(NotificationType.APPOINTMENT_CONFIRMED));
    }

    @Test
    void bookAppointment_doubleBooking_throwsConflictException() {
        DoctorAvailability availability = new DoctorAvailability();
        availability.setDoctor(doctor);
        availability.setDayOfWeek(DayOfWeek.MONDAY);
        availability.setStartTime(LocalTime.of(9, 0));
        availability.setEndTime(LocalTime.of(17, 0));
        availability.setSlotDurationMinutes(30);
        availability.setActive(true);

        BookAppointmentRequest request = new BookAppointmentRequest();
        request.setDoctorId(22L);
        request.setAppointmentDate(futureMonday);
        request.setAppointmentTime(LocalTime.of(10, 0));

        when(userRepository.findByEmail("patient@medicare.com")).thenReturn(Optional.of(patientUser));
        when(patientRepository.findByUserId(1L)).thenReturn(Optional.of(patient));
        when(doctorRepository.findByIdForUpdate(22L)).thenReturn(Optional.of(doctor));
        when(availabilityRepository.findByDoctorIdAndDayOfWeek(22L, DayOfWeek.MONDAY)).thenReturn(Optional.of(availability));
        when(appointmentRepository.existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatusNot(
                22L, futureMonday, LocalTime.of(10, 0), AppointmentStatus.CANCELLED)).thenReturn(true);

        assertThrows(ConflictException.class, () -> appointmentService.bookAppointment("patient@medicare.com", request));
        verify(appointmentRepository, never()).save(any());
    }
}
