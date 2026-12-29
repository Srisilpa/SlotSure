package com.slotsure.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.slotsure.dto.AdminDashboardResponse;
import com.slotsure.entity.AppointmentStatus;
import com.slotsure.entity.DoctorStatus;
import com.slotsure.repository.AppointmentRepository;
import com.slotsure.repository.DoctorRepository;
import com.slotsure.repository.PatientRepository;

@Service
public class AdminDashboardService {

    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;

    public AdminDashboardService(
            PatientRepository patientRepository,
            DoctorRepository doctorRepository,
            AppointmentRepository appointmentRepository) {

        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
    }

    @Transactional(readOnly = true)
    public AdminDashboardResponse getDashboardStatistics() {

        return new AdminDashboardResponse(
                patientRepository.count(),

                doctorRepository.count(),
                doctorRepository.countByStatus(DoctorStatus.PENDING),
                doctorRepository.countByStatus(DoctorStatus.APPROVED),
                doctorRepository.countByStatus(DoctorStatus.REJECTED),

                appointmentRepository.count(),
                appointmentRepository.countByStatus(AppointmentStatus.BOOKED),
                appointmentRepository.countByStatus(AppointmentStatus.ACCEPTED),
                appointmentRepository.countByStatus(AppointmentStatus.REJECTED),
                appointmentRepository.countByStatus(AppointmentStatus.CANCELLED),
                appointmentRepository.countByStatus(AppointmentStatus.COMPLETED)
        );
    }
}