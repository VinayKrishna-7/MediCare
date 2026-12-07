package com.medicare.mapper;

import com.medicare.dto.*;
import com.medicare.entity.*;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

@Component
public class MediCareMapper {

    public UserSummaryDto toUserSummaryDto(User user) {
        UserSummaryDto dto = new UserSummaryDto();
        dto.setId(user.getId());
        dto.setFullName(user.getFullName());
        dto.setEmail(user.getEmail());
        dto.setPhone(user.getPhone());
        dto.setRole(user.getRole().getName().name());
        dto.setActive(user.isActive());
        dto.setCreatedAt(user.getCreatedAt());
        return dto;
    }

    public PatientDto toPatientDto(Patient patient) {
        PatientDto dto = new PatientDto();
        dto.setId(patient.getId());
        dto.setUserId(patient.getUser().getId());
        dto.setFullName(patient.getUser().getFullName());
        dto.setEmail(patient.getUser().getEmail());
        dto.setPhone(patient.getUser().getPhone());
        dto.setActive(patient.getUser().isActive());
        dto.setDateOfBirth(patient.getDateOfBirth());
        dto.setGender(patient.getGender());
        dto.setBloodGroup(patient.getBloodGroup());
        dto.setAddress(patient.getAddress());
        dto.setEmergencyContactName(patient.getEmergencyContactName());
        dto.setEmergencyContactPhone(patient.getEmergencyContactPhone());
        dto.setAllergies(patient.getAllergies());
        dto.setMedicalHistory(patient.getMedicalHistory());
        return dto;
    }

    public SpecializationDto toSpecializationDto(Specialization specialization) {
        SpecializationDto dto = new SpecializationDto();
        dto.setId(specialization.getId());
        dto.setName(specialization.getName());
        dto.setDescription(specialization.getDescription());
        dto.setActive(specialization.isActive());
        return dto;
    }

    public DoctorAvailabilityDto toAvailabilityDto(DoctorAvailability availability) {
        DoctorAvailabilityDto dto = new DoctorAvailabilityDto();
        dto.setId(availability.getId());
        dto.setDayOfWeek(availability.getDayOfWeek());
        dto.setStartTime(availability.getStartTime());
        dto.setEndTime(availability.getEndTime());
        dto.setSlotDurationMinutes(availability.getSlotDurationMinutes());
        dto.setActive(availability.isActive());
        return dto;
    }

    public DoctorDto toDoctorDto(Doctor doctor) {
        DoctorDto dto = new DoctorDto();
        dto.setId(doctor.getId());
        dto.setUserId(doctor.getUser().getId());
        dto.setFullName(doctor.getUser().getFullName());
        dto.setEmail(doctor.getUser().getEmail());
        dto.setPhone(doctor.getUser().getPhone());
        dto.setActive(doctor.getUser().isActive());
        dto.setSpecializationId(doctor.getSpecialization().getId());
        dto.setSpecializationName(doctor.getSpecialization().getName());
        dto.setLicenseNumber(doctor.getLicenseNumber());
        dto.setQualification(doctor.getQualification());
        dto.setExperienceYears(doctor.getExperienceYears());
        dto.setConsultationFee(doctor.getConsultationFee());
        dto.setBio(doctor.getBio());
        dto.setAvailableForBooking(doctor.isAvailableForBooking());
        List<DoctorAvailabilityDto> availDtos = doctor.getAvailabilities() == null
                ? List.of()
                : doctor.getAvailabilities().stream()
                        .sorted(Comparator.comparing(DoctorAvailability::getDayOfWeek))
                        .map(this::toAvailabilityDto)
                        .toList();
        dto.setAvailabilities(availDtos);
        return dto;
    }

    public AppointmentDto toAppointmentDto(Appointment appointment, boolean hasPrescription, boolean hasBill) {
        AppointmentDto dto = new AppointmentDto();
        dto.setId(appointment.getId());
        dto.setAppointmentCode(appointment.getAppointmentCode());
        dto.setPatientId(appointment.getPatient().getId());
        dto.setPatientName(appointment.getPatient().getUser().getFullName());
        dto.setPatientEmail(appointment.getPatient().getUser().getEmail());
        dto.setPatientPhone(appointment.getPatient().getUser().getPhone());
        dto.setDoctorId(appointment.getDoctor().getId());
        dto.setDoctorName(appointment.getDoctor().getUser().getFullName());
        dto.setSpecializationName(appointment.getDoctor().getSpecialization().getName());
        dto.setConsultationFee(appointment.getDoctor().getConsultationFee());
        dto.setAppointmentDate(appointment.getAppointmentDate());
        dto.setAppointmentTime(appointment.getAppointmentTime());
        dto.setStatus(appointment.getStatus());
        dto.setReason(appointment.getReason());
        dto.setNotes(appointment.getNotes());
        dto.setCancellationReason(appointment.getCancellationReason());
        dto.setHasPrescription(hasPrescription);
        dto.setHasBill(hasBill);
        dto.setCreatedAt(appointment.getCreatedAt());
        return dto;
    }

    public PrescriptionDto toPrescriptionDto(Prescription prescription) {
        PrescriptionDto dto = new PrescriptionDto();
        dto.setId(prescription.getId());
        dto.setAppointmentId(prescription.getAppointment().getId());
        dto.setAppointmentCode(prescription.getAppointment().getAppointmentCode());
        dto.setDoctorId(prescription.getDoctor().getId());
        dto.setDoctorName(prescription.getDoctor().getUser().getFullName());
        dto.setSpecializationName(prescription.getDoctor().getSpecialization().getName());
        dto.setPatientId(prescription.getPatient().getId());
        dto.setPatientName(prescription.getPatient().getUser().getFullName());
        dto.setDiagnosis(prescription.getDiagnosis());
        dto.setClinicalNotes(prescription.getClinicalNotes());
        dto.setFollowUpDate(prescription.getFollowUpDate());
        dto.setCreatedAt(prescription.getCreatedAt());
        List<PrescriptionMedicineDto> meds = prescription.getMedicines().stream()
                .map(this::toPrescriptionMedicineDto)
                .toList();
        dto.setMedicines(meds);
        return dto;
    }

    public PrescriptionMedicineDto toPrescriptionMedicineDto(PrescriptionMedicine med) {
        PrescriptionMedicineDto dto = new PrescriptionMedicineDto();
        dto.setId(med.getId());
        dto.setMedicineName(med.getMedicineName());
        dto.setDosage(med.getDosage());
        dto.setFrequency(med.getFrequency());
        dto.setDurationDays(med.getDurationDays());
        dto.setInstructions(med.getInstructions());
        return dto;
    }

    public PaymentDto toPaymentDto(Payment payment) {
        PaymentDto dto = new PaymentDto();
        dto.setId(payment.getId());
        dto.setBillId(payment.getBill().getId());
        dto.setAmount(payment.getAmount());
        dto.setPaymentMethod(payment.getPaymentMethod());
        dto.setTransactionReference(payment.getTransactionReference());
        dto.setStatus(payment.getStatus());
        dto.setPaidAt(payment.getPaidAt());
        dto.setNotes(payment.getNotes());
        return dto;
    }

    public BillDto toBillDto(Bill bill) {
        BillDto dto = new BillDto();
        dto.setId(bill.getId());
        dto.setBillNumber(bill.getBillNumber());
        dto.setAppointmentId(bill.getAppointment().getId());
        dto.setAppointmentCode(bill.getAppointment().getAppointmentCode());
        dto.setPatientId(bill.getPatient().getId());
        dto.setPatientName(bill.getPatient().getUser().getFullName());
        dto.setDoctorName(bill.getAppointment().getDoctor().getUser().getFullName());
        dto.setConsultationFee(bill.getConsultationFee());
        dto.setMedicineCharges(bill.getMedicineCharges());
        dto.setLabCharges(bill.getLabCharges());
        dto.setDiscountAmount(bill.getDiscountAmount());
        dto.setTaxAmount(bill.getTaxAmount());
        dto.setTotalAmount(bill.getTotalAmount());
        dto.setPaidAmount(bill.getPaidAmount());
        dto.setBalanceAmount(bill.getTotalAmount().subtract(bill.getPaidAmount()));
        dto.setStatus(bill.getStatus());
        dto.setGeneratedAt(bill.getGeneratedAt());
        List<PaymentDto> paymentDtos = bill.getPayments() == null
                ? List.of()
                : bill.getPayments().stream().map(this::toPaymentDto).toList();
        dto.setPayments(paymentDtos);
        return dto;
    }

    public NotificationDto toNotificationDto(Notification notification) {
        NotificationDto dto = new NotificationDto();
        dto.setId(notification.getId());
        dto.setTitle(notification.getTitle());
        dto.setMessage(notification.getMessage());
        dto.setType(notification.getType());
        dto.setRead(notification.isRead());
        dto.setCreatedAt(notification.getCreatedAt());
        return dto;
    }
}
