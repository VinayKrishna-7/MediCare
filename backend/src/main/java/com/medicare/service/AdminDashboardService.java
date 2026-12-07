package com.medicare.service;

import com.medicare.dto.DashboardStatsDto;
import com.medicare.dto.PagedResponse;
import com.medicare.dto.UserSummaryDto;
import com.medicare.entity.AppointmentStatus;
import com.medicare.entity.RoleName;
import com.medicare.entity.User;
import com.medicare.exception.ResourceNotFoundException;
import com.medicare.mapper.MediCareMapper;
import com.medicare.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
public class AdminDashboardService {

    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final BillRepository billRepository;
    private final UserRepository userRepository;
    private final MediCareMapper mapper;

    public AdminDashboardService(
            PatientRepository patientRepository,
            DoctorRepository doctorRepository,
            AppointmentRepository appointmentRepository,
            PrescriptionRepository prescriptionRepository,
            BillRepository billRepository,
            UserRepository userRepository,
            MediCareMapper mapper
    ) {
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.billRepository = billRepository;
        this.userRepository = userRepository;
        this.mapper = mapper;
    }

    public DashboardStatsDto getStats() {
        DashboardStatsDto dto = new DashboardStatsDto();
        dto.setTotalPatients(patientRepository.count());
        dto.setTotalDoctors(doctorRepository.count());
        dto.setTotalAppointments(appointmentRepository.count());
        dto.setTodaysAppointments(appointmentRepository.countByAppointmentDate(LocalDate.now()));
        dto.setConfirmedAppointments(appointmentRepository.countByStatus(AppointmentStatus.CONFIRMED));
        dto.setCompletedAppointments(appointmentRepository.countByStatus(AppointmentStatus.COMPLETED));
        dto.setCancelledAppointments(appointmentRepository.countByStatus(AppointmentStatus.CANCELLED));
        dto.setTotalPrescriptions(prescriptionRepository.count());
        dto.setTotalRevenue(billRepository.sumTotalPaidAmount());
        dto.setPendingRevenue(billRepository.sumPendingAmount());
        return dto;
    }

    public PagedResponse<UserSummaryDto> listUsers(RoleName role, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<UserSummaryDto> result = (role == null
                ? userRepository.findAll(pageable)
                : userRepository.findByRoleName(role, pageable))
                .map(mapper::toUserSummaryDto);
        return PagedResponse.from(result);
    }

    @Transactional
    public UserSummaryDto toggleUserActive(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
        user.setActive(!user.isActive());
        return mapper.toUserSummaryDto(userRepository.save(user));
    }
}
