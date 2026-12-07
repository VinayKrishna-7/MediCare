package com.medicare.config;

import com.medicare.entity.*;
import com.medicare.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedMediCareData(
            RoleRepository roleRepository,
            UserRepository userRepository,
            SpecializationRepository specializationRepository,
            DoctorRepository doctorRepository,
            DoctorAvailabilityRepository availabilityRepository,
            PatientRepository patientRepository,
            AppointmentRepository appointmentRepository,
            PrescriptionRepository prescriptionRepository,
            BillRepository billRepository,
            PaymentRepository paymentRepository,
            NotificationRepository notificationRepository,
            PasswordEncoder passwordEncoder
    ) {
        return args -> seedIfEmpty(
                roleRepository,
                userRepository,
                specializationRepository,
                doctorRepository,
                availabilityRepository,
                patientRepository,
                appointmentRepository,
                prescriptionRepository,
                billRepository,
                paymentRepository,
                notificationRepository,
                passwordEncoder
        );
    }

    @Transactional
    public void seedIfEmpty(
            RoleRepository roleRepository,
            UserRepository userRepository,
            SpecializationRepository specializationRepository,
            DoctorRepository doctorRepository,
            DoctorAvailabilityRepository availabilityRepository,
            PatientRepository patientRepository,
            AppointmentRepository appointmentRepository,
            PrescriptionRepository prescriptionRepository,
            BillRepository billRepository,
            PaymentRepository paymentRepository,
            NotificationRepository notificationRepository,
            PasswordEncoder passwordEncoder
    ) {
        Role adminRole = ensureRole(roleRepository, RoleName.ADMIN, "Hospital Administrator");
        Role doctorRole = ensureRole(roleRepository, RoleName.DOCTOR, "Medical Doctor");
        Role patientRole = ensureRole(roleRepository, RoleName.PATIENT, "Registered Patient");
        Role receptionistRole = ensureRole(roleRepository, RoleName.RECEPTIONIST, "Front Desk Receptionist");

        if (userRepository.count() > 0) {
            return;
        }

        // Demo Admin & Receptionist
        createUser(userRepository, passwordEncoder, "Dr. Ananya Rao", "admin@medicare.com", "Admin@123", "+91-9876500001", adminRole);
        createUser(userRepository, passwordEncoder, "Meera Nair", "receptionist@medicare.com", "Recep@123", "+91-9876500002", receptionistRole);

        // Specializations
        Specialization cardiology = createSpec(specializationRepository, "Cardiology", "Heart and vascular care");
        Specialization dermatology = createSpec(specializationRepository, "Dermatology", "Skin, hair, and nail disorders");
        Specialization orthopedics = createSpec(specializationRepository, "Orthopedics", "Bone, joint, and sports injuries");
        Specialization pediatrics = createSpec(specializationRepository, "Pediatrics", "Child and adolescent healthcare");
        Specialization neurology = createSpec(specializationRepository, "Neurology", "Brain and nervous system care");
        Specialization generalMed = createSpec(specializationRepository, "General Medicine", "Primary care and internal medicine");

        // Demo Doctors
        Doctor doc1 = createDoctor(userRepository, doctorRepository, availabilityRepository, passwordEncoder,
                "Dr. Vikram Sharma", "doctor@medicare.com", "Doctor@123", "+91-9876500010", doctorRole,
                cardiology, "MCI-CARD-1024", "MD, DM (Cardiology)", 12, new BigDecimal("800.00"),
                "Senior Interventional Cardiologist specializing in preventive heart care and echocardiography.");

        Doctor doc2 = createDoctor(userRepository, doctorRepository, availabilityRepository, passwordEncoder,
                "Dr. Priya Menon", "priya.menon@medicare.com", "Doctor@123", "+91-9876500011", doctorRole,
                dermatology, "MCI-DERM-2048", "MD (Dermatology)", 8, new BigDecimal("600.00"),
                "Clinical dermatologist focusing on eczema, acne therapy, and laser dermatology.");

        Doctor doc3 = createDoctor(userRepository, doctorRepository, availabilityRepository, passwordEncoder,
                "Dr. Arjun Patel", "arjun.patel@medicare.com", "Doctor@123", "+91-9876500012", doctorRole,
                orthopedics, "MCI-ORTH-3096", "MS (Orthopedics)", 10, new BigDecimal("750.00"),
                "Joint replacement and sports injury specialist.");

        createDoctor(userRepository, doctorRepository, availabilityRepository, passwordEncoder,
                "Dr. Kavita Iyer", "kavita.iyer@medicare.com", "Doctor@123", "+91-9876500013", doctorRole,
                generalMed, "MCI-GEN-4110", "MD (Internal Medicine)", 9, new BigDecimal("500.00"),
                "Primary care physician for diabetes, hypertension, and acute illnesses.");

        // Demo Patients
        Patient patient1 = createPatient(userRepository, patientRepository, passwordEncoder,
                "Rahul Verma", "patient@medicare.com", "Patient@123", "+91-9876500020", patientRole,
                LocalDate.of(1994, 6, 15), "Male", "O+", "42 MG Road, Bengaluru",
                "Suresh Verma", "+91-9876500099", "Penicillin", "Mild seasonal asthma");

        Patient patient2 = createPatient(userRepository, patientRepository, passwordEncoder,
                "Sneha Kapoor", "sneha.kapoor@medicare.com", "Patient@123", "+91-9876500021", patientRole,
                LocalDate.of(1998, 11, 22), "Female", "B+", "18 Indiranagar, Bengaluru",
                "Ritu Kapoor", "+91-9876500088", "None", "No chronic conditions");

        // Sample completed appointment + prescription + paid bill
        LocalDate pastDay = findWeekdayOnOrBefore(LocalDate.now().minusDays(2));
        Appointment completedApt = new Appointment();
        completedApt.setAppointmentCode("APT-DEMO1001");
        completedApt.setPatient(patient1);
        completedApt.setDoctor(doc1);
        completedApt.setAppointmentDate(pastDay);
        completedApt.setAppointmentTime(LocalTime.of(10, 0));
        completedApt.setStatus(AppointmentStatus.COMPLETED);
        completedApt.setReason("Routine cardiac checkup and ECG review");
        completedApt = appointmentRepository.save(completedApt);

        Prescription rx = new Prescription();
        rx.setAppointment(completedApt);
        rx.setDoctor(doc1);
        rx.setPatient(patient1);
        rx.setDiagnosis("Normal sinus rhythm; mild stress-related blood pressure elevation");
        rx.setClinicalNotes("Monitor BP twice weekly and reduce sodium intake.");
        rx.setFollowUpDate(LocalDate.now().plusDays(14));
        PrescriptionMedicine med = new PrescriptionMedicine();
        med.setMedicineName("Telmisartan 40mg");
        med.setDosage("1 tablet");
        med.setFrequency("Once daily (Morning)");
        med.setDurationDays(30);
        med.setInstructions("Take after breakfast with water");
        rx.addMedicine(med);
        prescriptionRepository.save(rx);

        Bill paidBill = new Bill();
        paidBill.setBillNumber("BILL-DEMO1001");
        paidBill.setAppointment(completedApt);
        paidBill.setPatient(patient1);
        paidBill.setConsultationFee(doc1.getConsultationFee());
        paidBill.setMedicineCharges(new BigDecimal("250.00"));
        paidBill.setLabCharges(new BigDecimal("400.00"));
        paidBill.setDiscountAmount(BigDecimal.ZERO);
        paidBill.setTaxAmount(new BigDecimal("72.50"));
        paidBill.setTotalAmount(new BigDecimal("1522.50"));
        paidBill.setPaidAmount(new BigDecimal("1522.50"));
        paidBill.setStatus(BillStatus.PAID);
        paidBill = billRepository.save(paidBill);

        Payment payment = new Payment();
        payment.setBill(paidBill);
        payment.setAmount(new BigDecimal("1522.50"));
        payment.setPaymentMethod(PaymentMethod.UPI);
        payment.setTransactionReference("TXN-DEMO1001");
        payment.setStatus("SUCCESS");
        payment.setNotes("Settled at counter via UPI");
        paymentRepository.save(payment);

        // Upcoming confirmed appointments
        LocalDate nextWeekday = findWeekdayOnOrAfter(LocalDate.now().plusDays(1));
        Appointment upcoming1 = new Appointment();
        upcoming1.setAppointmentCode("APT-DEMO1002");
        upcoming1.setPatient(patient1);
        upcoming1.setDoctor(doc2);
        upcoming1.setAppointmentDate(nextWeekday);
        upcoming1.setAppointmentTime(LocalTime.of(11, 0));
        upcoming1.setStatus(AppointmentStatus.CONFIRMED);
        upcoming1.setReason("Skin allergy follow-up");
        upcoming1 = appointmentRepository.save(upcoming1);

        Bill unpaidBill = new Bill();
        unpaidBill.setBillNumber("BILL-DEMO1002");
        unpaidBill.setAppointment(upcoming1);
        unpaidBill.setPatient(patient1);
        unpaidBill.setConsultationFee(doc2.getConsultationFee());
        unpaidBill.setMedicineCharges(BigDecimal.ZERO);
        unpaidBill.setLabCharges(BigDecimal.ZERO);
        unpaidBill.setDiscountAmount(BigDecimal.ZERO);
        unpaidBill.setTaxAmount(BigDecimal.ZERO);
        unpaidBill.setTotalAmount(doc2.getConsultationFee());
        unpaidBill.setPaidAmount(BigDecimal.ZERO);
        unpaidBill.setStatus(BillStatus.UNPAID);
        billRepository.save(unpaidBill);

        Appointment upcoming2 = new Appointment();
        upcoming2.setAppointmentCode("APT-DEMO1003");
        upcoming2.setPatient(patient2);
        upcoming2.setDoctor(doc3);
        upcoming2.setAppointmentDate(nextWeekday);
        upcoming2.setAppointmentTime(LocalTime.of(10, 30));
        upcoming2.setStatus(AppointmentStatus.CONFIRMED);
        upcoming2.setReason("Knee pain after running");
        appointmentRepository.save(upcoming2);

        Notification n1 = new Notification();
        n1.setUser(patient1.getUser());
        n1.setTitle("Welcome to MediCare");
        n1.setMessage("Your upcoming appointment APT-DEMO1002 with Dr. Priya Menon is confirmed for " + nextWeekday + " at 11:00.");
        n1.setType(NotificationType.APPOINTMENT_CONFIRMED);
        notificationRepository.save(n1);
    }

    private Role ensureRole(RoleRepository repo, RoleName name, String desc) {
        return repo.findByName(name).orElseGet(() -> repo.save(new Role(name, desc)));
    }

    private User createUser(UserRepository repo, PasswordEncoder encoder, String name, String email, String rawPass, String phone, Role role) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPassword(encoder.encode(rawPass));
        u.setPhone(phone);
        u.setRole(role);
        u.setActive(true);
        return repo.save(u);
    }

    private Specialization createSpec(SpecializationRepository repo, String name, String desc) {
        Specialization s = new Specialization();
        s.setName(name);
        s.setDescription(desc);
        s.setActive(true);
        return repo.save(s);
    }

    private Doctor createDoctor(
            UserRepository userRepo,
            DoctorRepository docRepo,
            DoctorAvailabilityRepository availRepo,
            PasswordEncoder encoder,
            String name,
            String email,
            String pass,
            String phone,
            Role role,
            Specialization spec,
            String license,
            String qual,
            int exp,
            BigDecimal fee,
            String bio
    ) {
        User u = createUser(userRepo, encoder, name, email, pass, phone, role);
        Doctor d = new Doctor();
        d.setUser(u);
        d.setSpecialization(spec);
        d.setLicenseNumber(license);
        d.setQualification(qual);
        d.setExperienceYears(exp);
        d.setConsultationFee(fee);
        d.setBio(bio);
        d.setAvailableForBooking(true);
        Doctor saved = docRepo.save(d);

        List<DayOfWeek> days = List.of(
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY
        );
        for (DayOfWeek day : days) {
            DoctorAvailability a = new DoctorAvailability();
            a.setDoctor(saved);
            a.setDayOfWeek(day);
            a.setStartTime(LocalTime.of(9, 0));
            a.setEndTime(day == DayOfWeek.SATURDAY ? LocalTime.of(13, 0) : LocalTime.of(17, 0));
            a.setSlotDurationMinutes(30);
            a.setActive(true);
            availRepo.save(a);
        }
        return saved;
    }

    private Patient createPatient(
            UserRepository userRepo,
            PatientRepository patientRepo,
            PasswordEncoder encoder,
            String name,
            String email,
            String pass,
            String phone,
            Role role,
            LocalDate dob,
            String gender,
            String bloodGroup,
            String address,
            String emergencyName,
            String emergencyPhone,
            String allergies,
            String history
    ) {
        User u = createUser(userRepo, encoder, name, email, pass, phone, role);
        Patient p = new Patient();
        p.setUser(u);
        p.setDateOfBirth(dob);
        p.setGender(gender);
        p.setBloodGroup(bloodGroup);
        p.setAddress(address);
        p.setEmergencyContactName(emergencyName);
        p.setEmergencyContactPhone(emergencyPhone);
        p.setAllergies(allergies);
        p.setMedicalHistory(history);
        return patientRepo.save(p);
    }

    private LocalDate findWeekdayOnOrAfter(LocalDate date) {
        LocalDate d = date;
        while (d.getDayOfWeek() == DayOfWeek.SUNDAY) {
            d = d.plusDays(1);
        }
        return d;
    }

    private LocalDate findWeekdayOnOrBefore(LocalDate date) {
        LocalDate d = date;
        while (d.getDayOfWeek() == DayOfWeek.SUNDAY) {
            d = d.minusDays(1);
        }
        return d;
    }
}
