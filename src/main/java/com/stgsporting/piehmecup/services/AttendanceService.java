package com.stgsporting.piehmecup.services;

import com.stgsporting.piehmecup.authentication.Authenticatable;
import com.stgsporting.piehmecup.dtos.attendances.AttendanceDTO;
import com.stgsporting.piehmecup.dtos.attendances.BulkAttendanceRequestDTO;
import com.stgsporting.piehmecup.dtos.attendances.BulkAttendanceResponseDTO;
import com.stgsporting.piehmecup.entities.*;
import com.stgsporting.piehmecup.exceptions.*;
import com.stgsporting.piehmecup.repositories.AttendanceRepository;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class AttendanceService {
    private final AttendanceRepository attendanceRepository;
    private final UserService userService;
    private final WalletService walletService;
    private final PriceService priceService;
    private final AdminService adminService;

    @Value("${system.event_start_date}")
    private String eventStartDate;

    public AttendanceService(AttendanceRepository attendanceRepository, UserService userService, WalletService walletService, PriceService priceService, AdminService adminService) {
        this.attendanceRepository = attendanceRepository;
        this.userService = userService;
        this.walletService = walletService;
        this.priceService = priceService;
        this.adminService = adminService;
    }

    public void requestAttendance(String liturgyName, Date date) {
        long userId = userService.getAuthenticatableId();
        User user = userService.findOrFail(userId);
        Price price = priceService.getPrice(liturgyName, user.getSchoolYear().getLevel());
        validateAttendance(price, date, user);

        validateSchoolYearExceptions(user, liturgyName);
        //validateOdas(liturgyName, date);

        saveAttendance(liturgyName, date, user, false);
    }

    private static final Pattern schoolYearPattern = Pattern.compile("for j(\\d+) only", Pattern.CASE_INSENSITIVE);

    private void validateSchoolYearExceptions(User user, String liturgyName) {
        Matcher matcher = schoolYearPattern.matcher(liturgyName);

        if (matcher.find()) {
            String schoolYear = matcher.group(1);

            String schoolYearName = user.getSchoolYear().getName().toLowerCase();

            if (!schoolYearName.matches(".*\\bjunior\\s+" + schoolYear + "\\b.*")) {
                throw new InvalidAttendanceException("Not valid to your school year");
            }
        }
    }

    private void validateOdas(String liturgyName, Date date) {
        if (!"Odas".equalsIgnoreCase(liturgyName)) {
            return;
        }

        LocalDate localDate = date.toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDate();

        if (localDate.getDayOfWeek() == DayOfWeek.FRIDAY) {
            throw new InvalidAttendanceException("This is Odas Atfal (Odas el Gom3a) not Odas");
        }
    }

    private void validateAttendance(Price price, Date date, User user) {
        if (date == null) throw new InvalidAttendanceException("Date is required");

        if (date.before(Date.valueOf(eventStartDate)))
            throw new InvalidAttendanceException("This date is before the mosab2a start date");

        ZoneId zoneId = ZoneId.of("Africa/Cairo");

        Timestamp timestamp = new Timestamp(date.getTime());
        LocalDateTime givenDateTime = timestamp.toInstant().
                atZone(zoneId).toLocalDateTime();

        LocalDate previousSaturday = givenDateTime
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
                .toLocalDate();

        LocalDate nextSunday = givenDateTime
                .with(TemporalAdjusters.next(DayOfWeek.SUNDAY)).toLocalDate();

        Optional<Attendance> attendance = attendanceRepository.findAttendanceBetween(user, price, previousSaturday, nextSunday);

        if (attendance.isPresent()) throw new DuplicateAttendanceException(attendance.get());
    }

    private void saveAttendance(String liturgyName, Date date, User user, boolean approved) {
        Attendance attendance = new Attendance();
        attendance.setPrice(priceService.getPrice(liturgyName, user.getSchoolYear().getLevel()));
        attendance.setUser(user);
        attendance.setDate(date);
        attendance.setCreatedAt(new Timestamp(System.currentTimeMillis()));
        attendance.setApproved(approved);
        attendanceRepository.save(attendance);
    }

    @Transactional
    public void approveAttendance(Long attendanceId) {
        Authenticatable admin = adminService.getAuthenticatable();

        Attendance attendance = attendanceRepository.findById(attendanceId).orElseThrow(AttendanceNotFoundException::new);

        if (!attendance.getUser().getSchoolYear().getId().equals(admin.getSchoolYear().getId()))
            throw new AttendanceNotFoundException();

        if (attendance.getApproved())
            throw new AttendanceAlreadyApproved("Attendance already approved");

        attendance.setApproved(true);

        Price price = attendance.getPrice();

        walletService.credit(attendance.getUser(), price.getCoins(), "Attended" + price.getName());

        attendanceRepository.save(attendance);
    }

    @Transactional
    public void deleteAttendance(Long attendanceId) {
        Attendance attendance = attendanceRepository.findById(attendanceId).orElseThrow(AttendanceNotFoundException::new);

        if (attendance.getApproved()) {
            Price price = attendance.getPrice();
            walletService.forceDebit(attendance.getUser(), price.getCoins(), price.getName() + " deleted");
        }

        attendanceRepository.delete(attendance);
    }

    @Transactional
    public void deleteAttendanceForUser(Long attendanceId, User user) {
        Attendance attendance = attendanceRepository
                .findByIdForUser(attendanceId, user)
                .orElseThrow(AttendanceNotFoundException::new);

        if (attendance.getApproved()) {
            throw new AttendanceAlreadyApproved("Cannot delete approved attendance");
        }

        attendanceRepository.delete(attendance);
    }

    @Transactional
    public BulkAttendanceResponseDTO addBulkAttendance(BulkAttendanceRequestDTO attendanceDTO) {
        List<Long> userIds = attendanceDTO.getUserIds();
        List<String> failedUsers = new ArrayList<>();
        List<String> approvedUsers = new ArrayList<>();
        for (Long userId : userIds) {
            User user = userService.findOrFail(userId);
            Price price = priceService.getPrice(attendanceDTO.getLiturgyName(),
                                                user.getSchoolYear().getLevel());
            try {
                validateAttendance(price, attendanceDTO.getDate(), user);
                
                validateSchoolYearExceptions(user, attendanceDTO.getLiturgyName());
                
                saveAttendance(attendanceDTO.getLiturgyName(),
                            attendanceDTO.getDate(), user, true);
                walletService.credit(user, price.getCoins(), "Attended" + price.getName());
            } catch (DuplicateAttendanceException ex) {
                Attendance attendance = ex.getAttendance();
                if (attendance.getApproved()) {
                    failedUsers.add(user.getUsername());
                } else {
                    attendance.setApproved(true);
                    attendanceRepository.save(attendance);
                    walletService.credit(user, price.getCoins(), "Attended" + price.getName());
                    approvedUsers.add(user.getUsername());
                }
            }
        }
        return new BulkAttendanceResponseDTO(failedUsers, approvedUsers);
    }

    public Page<AttendanceDTO> getUnapprovedAttendances(Pageable pageable, SchoolYear schoolYear) {
        Page<Attendance> unapprovedAttendances = attendanceRepository
                .findByApprovedAndUserContainingSchoolYear(pageable, false, schoolYear);

        return unapprovedAttendances.map(AttendanceDTO::new);
    }

    public Page<AttendanceDTO> getApprovedAttendancesOfUser(Pageable pageable) {
        Long userId = userService.getAuthenticatableId();
        return getAttendanceDTOS(userId, pageable, true);
    }

    public Page<AttendanceDTO> getApprovedAttendancesOfUser(Pageable pageable, Long userId) {
        return getAttendanceDTOS(userId, pageable, true);
    }

    public Page<AttendanceDTO> getPendingAttendancesOfUser(Pageable pageable) {
        Long userId = userService.getAuthenticatableId();
        return getAttendanceDTOS(userId, pageable, false);
    }

    public Page<AttendanceDTO> getPendingAttendancesOfUser(Pageable pageable, Long userId) {
        return getAttendanceDTOS(userId, pageable, false);
    }

    public Page<AttendanceDTO> getAllAttendancesOfUser(Pageable pageable) {
        long userId = userService.getAuthenticatableId();
        User user = userService.findOrFail(userId);
        Page<Attendance> allAttendances = attendanceRepository.findAttendanceByUser(user, pageable);
        return allAttendances.map(AttendanceDTO::new);
    }

    @NotNull
    private Page<AttendanceDTO> getAttendanceDTOS(Long userId, Pageable pageable, boolean approved) {
        User user = userService.findOrFail(userId);

        Page<Attendance> approvedAttendances = attendanceRepository
                .findByApprovedAndUser(pageable, approved, user);

        return approvedAttendances.map(AttendanceDTO::new);
    }
}
