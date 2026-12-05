package com.hams.config;

import static java.time.DayOfWeek.FRIDAY;
import static java.time.DayOfWeek.MONDAY;
import static java.time.DayOfWeek.SATURDAY;
import static java.time.DayOfWeek.THURSDAY;
import static java.time.DayOfWeek.TUESDAY;
import static java.time.DayOfWeek.WEDNESDAY;

import com.hams.entity.AccountStatus;
import com.hams.entity.Appointment;
import com.hams.entity.AppointmentStatus;
import com.hams.entity.Doctor;
import com.hams.entity.DoctorAvailability;
import com.hams.entity.Gender;
import com.hams.entity.Patient;
import com.hams.entity.Role;
import com.hams.entity.Specialization;
import com.hams.entity.User;
import com.hams.repository.AppointmentRepository;
import com.hams.repository.DoctorAvailabilityRepository;
import com.hams.repository.DoctorRepository;
import com.hams.repository.PatientRepository;
import com.hams.repository.SpecializationRepository;
import com.hams.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates realistic demo doctors, patients and appointments.
 * Runs ONLY when app.demo-data.enabled=true (set in application-local.yml),
 * so fake data can never appear in a real deployment.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.demo-data.enabled", havingValue = "true")
public class DemoDataInitializer implements CommandLineRunner {

    private static final String DOCTOR_PASSWORD = "Doctor@123";
    private static final String PATIENT_PASSWORD = "Patient@123";
    private static final DateTimeFormatter CODE_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private record DoctorSeed(String name, String email, String specialization, String qualification,
                              int experience, int fee, List<DayOfWeek> days, String start, String end, int slotMinutes) {
    }

    private record PatientSeed(String name, String email, String phone, String dateOfBirth, Gender gender) {
    }

    private static final List<DayOfWeek> MON_WED_FRI = List.of(MONDAY, WEDNESDAY, FRIDAY);
    private static final List<DayOfWeek> TUE_THU_SAT = List.of(TUESDAY, THURSDAY, SATURDAY);
    private static final List<DayOfWeek> WEEKDAYS = List.of(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY);
    private static final List<DayOfWeek> MON_TUE_THU_FRI = List.of(MONDAY, TUESDAY, THURSDAY, FRIDAY);

    private static final List<DoctorSeed> DOCTORS = List.of(
            new DoctorSeed("Dr. Rajesh Menon", "rajesh.menon@hams.com", "Cardiology", "MBBS, MD, DM (Cardiology)", 18, 900, TUE_THU_SAT, "10:00", "14:00", 20),
            new DoctorSeed("Dr. Kavya Reddy", "kavya.reddy@hams.com", "Dermatology", "MBBS, MD (Dermatology)", 9, 700, MON_WED_FRI, "09:00", "13:00", 30),
            new DoctorSeed("Dr. Sameer Khan", "sameer.khan@hams.com", "Dermatology", "MBBS, DVD", 6, 500, WEEKDAYS, "16:00", "19:00", 15),
            new DoctorSeed("Dr. Anil Kumar", "anil.kumar@hams.com", "ENT", "MBBS, MS (ENT)", 14, 600, MON_TUE_THU_FRI, "09:30", "12:30", 30),
            new DoctorSeed("Dr. Priya Sharma", "priya.sharma@hams.com", "General Medicine", "MBBS, MD (General Medicine)", 11, 400, WEEKDAYS, "09:00", "13:00", 15),
            new DoctorSeed("Dr. Vikram Singh", "vikram.singh@hams.com", "General Medicine", "MBBS", 5, 300, TUE_THU_SAT, "17:00", "20:00", 15),
            new DoctorSeed("Dr. Lakshmi Narayan", "lakshmi.narayan@hams.com", "Gynecology", "MBBS, MS (Obstetrics & Gynecology)", 20, 800, MON_WED_FRI, "10:00", "13:00", 20),
            new DoctorSeed("Dr. Sneha Patil", "sneha.patil@hams.com", "Gynecology", "MBBS, DGO", 7, 600, TUE_THU_SAT, "09:00", "12:00", 20),
            new DoctorSeed("Dr. Farah Ali", "farah.ali@hams.com", "Neurology", "MBBS, MD, DM (Neurology)", 12, 1000, MON_TUE_THU_FRI, "14:00", "17:00", 30),
            new DoctorSeed("Dr. Suresh Babu", "suresh.babu@hams.com", "Orthopedics", "MBBS, MS (Orthopedics)", 16, 750, MON_WED_FRI, "09:00", "12:00", 20),
            new DoctorSeed("Dr. Neha Gupta", "neha.gupta@hams.com", "Orthopedics", "MBBS, D.Ortho", 8, 650, TUE_THU_SAT, "15:00", "18:00", 20),
            new DoctorSeed("Dr. Ramesh Chandra", "ramesh.chandra@hams.com", "Pediatrics", "MBBS, MD (Pediatrics)", 22, 500, WEEKDAYS, "10:00", "13:00", 15),
            new DoctorSeed("Dr. Ananya Das", "ananya.das@hams.com", "Pediatrics", "MBBS, DCH", 6, 450, MON_WED_FRI, "16:00", "19:00", 15)
    );

    private static final List<PatientSeed> PATIENTS = List.of(
            new PatientSeed("Rahul Verma", "rahul.verma@example.com", "9876500001", "1994-03-12", Gender.MALE),
            new PatientSeed("Pooja Nair", "pooja.nair@example.com", "9876500002", "1998-07-25", Gender.FEMALE),
            new PatientSeed("Kiran Kumar", "kiran.kumar@example.com", "9876500003", "1987-11-02", Gender.MALE),
            new PatientSeed("Divya Menon", "divya.menon@example.com", "9876500004", "2001-01-19", Gender.FEMALE),
            new PatientSeed("Mohammed Irfan", "mohammed.irfan@example.com", "9876500005", "1979-05-30", Gender.MALE),
            new PatientSeed("Lakshmi Devi", "lakshmi.devi@example.com", "9876500006", "1965-09-14", Gender.FEMALE),
            new PatientSeed("Sai Teja", "sai.teja@example.com", "9876500007", "2003-12-08", Gender.MALE),
            new PatientSeed("Harini Rao", "harini.rao@example.com", "9876500008", "1996-04-21", Gender.FEMALE),
            new PatientSeed("Arun Prakash", "arun.prakash@example.com", "9876500009", "1990-08-17", Gender.MALE),
            new PatientSeed("Meghana Joshi", "meghana.joshi@example.com", "9876500010", "1999-02-03", Gender.FEMALE)
    );

    private static final List<String> REASONS = List.of(
            "Routine check-up", "Fever and cold", "Follow-up visit", "Back pain", "Skin rash",
            "Headache", "Chest discomfort", "Vaccination", "Knee pain", "Blood pressure review");

    private final UserRepository userRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final SpecializationRepository specializationRepository;
    private final DoctorAvailabilityRepository availabilityRepository;
    private final AppointmentRepository appointmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    private int codeSequence = 0;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.existsByEmail(DOCTORS.get(0).email())) {
            log.info("Demo data already present, skipping");
            return;
        }
        List<Doctor> doctors = new ArrayList<>();
        for (DoctorSeed seed : DOCTORS) {
            doctors.add(createDoctor(seed));
        }
        List<Patient> patients = new ArrayList<>();
        for (PatientSeed seed : PATIENTS) {
            patients.add(createPatient(seed));
        }
        int appointments = createAppointments(doctors, patients);
        log.info("Demo data created: {} doctors, {} patients, {} appointments", doctors.size(), patients.size(), appointments);
    }

    private Doctor createDoctor(DoctorSeed seed) {
        Specialization specialization = specializationRepository.findByNameIgnoreCase(seed.specialization())
                .orElseThrow(() -> new IllegalStateException("Missing specialization: " + seed.specialization()));
        Doctor doctor = new Doctor();
        doctor.setUser(newUser(seed.email(), DOCTOR_PASSWORD, Role.DOCTOR));
        doctor.setFullName(seed.name());
        doctor.setSpecialization(specialization);
        doctor.setQualification(seed.qualification());
        doctor.setExperienceYears(seed.experience());
        doctor.setConsultationFee(BigDecimal.valueOf(seed.fee()));
        doctorRepository.save(doctor);

        for (DayOfWeek day : seed.days()) {
            DoctorAvailability availability = new DoctorAvailability();
            availability.setDoctor(doctor);
            availability.setDayOfWeek(day);
            availability.setStartTime(LocalTime.parse(seed.start()));
            availability.setEndTime(LocalTime.parse(seed.end()));
            availability.setSlotDurationMinutes(seed.slotMinutes());
            availabilityRepository.save(availability);
        }
        return doctor;
    }

    private Patient createPatient(PatientSeed seed) {
        Patient patient = new Patient();
        patient.setUser(newUser(seed.email(), PATIENT_PASSWORD, Role.PATIENT));
        patient.setFullName(seed.name());
        patient.setPhone(seed.phone());
        patient.setDateOfBirth(LocalDate.parse(seed.dateOfBirth()));
        patient.setGender(seed.gender());
        return patientRepository.save(patient);
    }

    private User newUser(String email, String password, Role role) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(role);
        user.setAccountStatus(AccountStatus.ACTIVE);
        return userRepository.save(user);
    }

    private int createAppointments(List<Doctor> doctors, List<Patient> patients) {
        LocalDate today = LocalDate.now(clock);
        AppointmentStatus[] pastStatuses = {
                AppointmentStatus.COMPLETED, AppointmentStatus.COMPLETED, AppointmentStatus.NO_SHOW, AppointmentStatus.CANCELLED};
        Set<String> usedDoctorSlots = new HashSet<>();
        Set<String> usedPatientHours = new HashSet<>();
        int created = 0;

        for (int i = 0; i < doctors.size(); i++) {
            Doctor doctor = doctors.get(i);
            List<DoctorAvailability> schedule = availabilityRepository.findByDoctorId(doctor.getId());

            // Up to 4 past appointments in the last 3 weeks
            int made = 0;
            for (int back = 1; back <= 21 && made < 4; back++) {
                LocalDate date = today.minusDays(back);
                Optional<DoctorAvailability> day = schedule.stream().filter(s -> s.getDayOfWeek() == date.getDayOfWeek()).findFirst();
                if (day.isEmpty()) continue;
                Patient patient = patients.get((i + made) % patients.size());
                if (book(doctor, patient, date, day.get(), (i + made) % 3, pastStatuses[made % 4], usedDoctorSlots, usedPatientHours)) {
                    made++;
                    created++;
                }
            }

            // 2 upcoming appointments from tomorrow onwards (today stays open for "Available today")
            made = 0;
            for (int ahead = 1; ahead <= 10 && made < 2; ahead++) {
                LocalDate date = today.plusDays(ahead);
                Optional<DoctorAvailability> day = schedule.stream().filter(s -> s.getDayOfWeek() == date.getDayOfWeek()).findFirst();
                if (day.isEmpty()) continue;
                Patient patient = patients.get((i + made + 3) % patients.size());
                if (book(doctor, patient, date, day.get(), (i + made + 1) % 4, AppointmentStatus.CONFIRMED, usedDoctorSlots, usedPatientHours)) {
                    made++;
                    created++;
                }
            }
        }
        return created;
    }

    private boolean book(Doctor doctor, Patient patient, LocalDate date, DoctorAvailability day, int slotIndex,
                         AppointmentStatus status, Set<String> usedDoctorSlots, Set<String> usedPatientHours) {
        LocalTime start = day.getStartTime().plusMinutes((long) slotIndex * day.getSlotDurationMinutes());
        LocalTime end = start.plusMinutes(day.getSlotDurationMinutes());
        if (end.isAfter(day.getEndTime())) {
            return false;
        }
        String doctorKey = doctor.getId() + "|" + date + "|" + start;
        String patientKey = patient.getId() + "|" + date + "|" + start.getHour();
        if (usedDoctorSlots.contains(doctorKey) || usedPatientHours.contains(patientKey)) {
            return false;
        }
        usedDoctorSlots.add(doctorKey);
        usedPatientHours.add(patientKey);

        Appointment appointment = new Appointment();
        appointment.setAppointmentCode(String.format("APT-%s-DM%03d", date.format(CODE_DATE), ++codeSequence));
        appointment.setPatient(patient);
        appointment.setDoctor(doctor);
        appointment.setAppointmentDate(date);
        appointment.setStartTime(start);
        appointment.setEndTime(end);
        appointment.setStatus(status);
        appointment.setReason(REASONS.get(codeSequence % REASONS.size()));
        appointment.setRescheduleCount(0);
        appointmentRepository.save(appointment);
        return true;
    }
}