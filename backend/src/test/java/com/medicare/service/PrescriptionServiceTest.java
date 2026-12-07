package com.medicare.service;

import com.medicare.dto.CreatePrescriptionRequest;
import com.medicare.dto.PrescriptionDto;
import com.medicare.entity.*;
import com.medicare.mapper.MediCareMapper;
import com.medicare.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PrescriptionServiceTest {

    @Mock private PrescriptionRepository prescriptionRepository;
    @Mock private AppointmentRepository appointmentRepository;
    @Mock private UserRepository userRepository;
    @Mock private PatientRepository patientRepository;
    @Mock private DoctorRepository doctorRepository;
    @Mock private NotificationService notificationService;
    @Spy private MediCareMapper mapper = new MediCareMapper();

    @InjectMocks
    private PrescriptionService prescriptionService;

    @Test
    void createPrescription_marksAppointmentCompletedAndNotifiesPatient() {
        User docUser = new User();
        docUser.setId(2L);
        docUser.setFullName("Dr. Vikram Sharma");
        docUser.setEmail("doctor@medicare.com");
        docUser.setRole(new Role(RoleName.DOCTOR, "Doctor"));

        Specialization spec = new Specialization();
        spec.setName("Cardiology");

        Doctor doctor = new Doctor();
        doctor.setId(20L);
        doctor.setUser(docUser);
        doctor.setSpecialization(spec);

        User patUser = new User();
        patUser.setId(3L);
        patUser.setFullName("Rahul Verma");
        Patient patient = new Patient();
        patient.setId(30L);
        patient.setUser(patUser);

        Appointment apt = new Appointment();
        apt.setId(40L);
        apt.setAppointmentCode("APT-RX1");
        apt.setDoctor(doctor);
        apt.setPatient(patient);
        apt.setStatus(AppointmentStatus.CONFIRMED);

        CreatePrescriptionRequest.MedicineItemRequest med = new CreatePrescriptionRequest.MedicineItemRequest();
        med.setMedicineName("Paracetamol 500mg");
        med.setDosage("1 tablet");
        med.setFrequency("Twice daily");
        med.setDurationDays(5);

        CreatePrescriptionRequest request = new CreatePrescriptionRequest();
        request.setAppointmentId(40L);
        request.setDiagnosis("Viral fever");
        request.setMedicines(List.of(med));

        when(userRepository.findByEmail("doctor@medicare.com")).thenReturn(Optional.of(docUser));
        when(appointmentRepository.findById(40L)).thenReturn(Optional.of(apt));
        when(prescriptionRepository.existsByAppointmentId(40L)).thenReturn(false);
        when(prescriptionRepository.save(any(Prescription.class))).thenAnswer(inv -> {
            Prescription p = inv.getArgument(0);
            p.setId(77L);
            return p;
        });

        PrescriptionDto result = prescriptionService.createPrescription("doctor@medicare.com", request);

        assertEquals("Viral fever", result.getDiagnosis());
        assertEquals(1, result.getMedicines().size());
        assertEquals(AppointmentStatus.COMPLETED, apt.getStatus());
        verify(notificationService).send(eq(patUser), any(), any(), eq(NotificationType.PRESCRIPTION_ISSUED));
    }
}
