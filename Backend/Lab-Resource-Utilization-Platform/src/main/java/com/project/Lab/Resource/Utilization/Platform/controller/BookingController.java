package com.project.Lab.Resource.Utilization.Platform.controller;

import com.project.Lab.Resource.Utilization.Platform.entity.Booking;
import com.project.Lab.Resource.Utilization.Platform.entity.User;
import com.project.Lab.Resource.Utilization.Platform.entity.Equipment;
import com.project.Lab.Resource.Utilization.Platform.entity.Department;
import com.project.Lab.Resource.Utilization.Platform.repository.BookingRepository;
import com.project.Lab.Resource.Utilization.Platform.repository.UserRepository;
import com.project.Lab.Resource.Utilization.Platform.repository.EquipmentRepository;
import com.project.Lab.Resource.Utilization.Platform.repository.DepartmentRepository;
import com.project.Lab.Resource.Utilization.Platform.service.BookingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;
import java.util.Set;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {
    private static final Set<String> SELF_SERVICE_ROLES = Set.of("STUDENT", "RESEARCHER");

    @Autowired private BookingService bookingService;
    @Autowired private UserRepository userRepository;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private EquipmentRepository equipmentRepository;
    @Autowired private DepartmentRepository departmentRepository;

    @PostMapping
    @PreAuthorize("hasAnyRole('STUDENT','RESEARCHER')")
    public Booking createBooking(@RequestBody Booking booking, Authentication authentication) {
        User user = currentUser(authentication);
        booking.setBookingId(null);
        booking.setUserId(user.getUserId());
        return bookingService.createBooking(booking);
    }

    @GetMapping("/my-bookings")
    @PreAuthorize("hasAnyRole('STUDENT','RESEARCHER')")
    public List<Booking> getMyBookings(Authentication authentication) {
        User user = currentUser(authentication);
        return bookingRepository.findByUserId(user.getUserId());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('LAB_TECHNICIAN','LAB_MANAGER','DEPARTMENT_HEAD','INSTITUTION_ADMIN','SYSTEM_ADMIN')")
    public List<Booking> getAllBookings(Authentication authentication) {
        User actor = currentUser(authentication);
        return bookingService.getAllBookings().stream()
                .filter(booking -> canAccessBooking(actor, booking))
                .toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public Booking getBookingById(@PathVariable Integer id, Authentication authentication) {
        Booking booking = bookingService.getBookingById(id);
        assertCanAccess(currentUser(authentication), booking);
        return booking;
    }

    @GetMapping("/status/{status}")
    @PreAuthorize("hasAnyRole('LAB_TECHNICIAN','LAB_MANAGER','DEPARTMENT_HEAD','INSTITUTION_ADMIN','SYSTEM_ADMIN')")
    public List<Booking> getBookingsByStatus(@PathVariable String status, Authentication authentication) {
        User actor = currentUser(authentication);
        return bookingService.getBookingsByStatus(status).stream()
                .filter(booking -> canAccessBooking(actor, booking))
                .toList();
    }

    @PutMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('STUDENT','RESEARCHER')")
    public Booking cancelBooking(@PathVariable Integer id, Authentication authentication) {
        User actor = currentUser(authentication);
        Booking booking = bookingService.getBookingById(id);
        if (!Objects.equals(booking.getUserId(), actor.getUserId())) {
            throw new AccessDeniedException("You cannot cancel another user's booking.");
        }
        return bookingService.cancelBooking(id);
    }

    @PutMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('LAB_MANAGER','DEPARTMENT_HEAD','INSTITUTION_ADMIN','SYSTEM_ADMIN')")
    public Booking approveBooking(@PathVariable Integer id, Authentication authentication) {
        assertCanManage(currentUser(authentication), bookingService.getBookingById(id));
        return bookingService.approveBooking(id);
    }

    @PutMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('LAB_MANAGER','DEPARTMENT_HEAD','INSTITUTION_ADMIN','SYSTEM_ADMIN')")
    public Booking rejectBooking(@PathVariable Integer id, Authentication authentication) {
        assertCanManage(currentUser(authentication), bookingService.getBookingById(id));
        return bookingService.rejectBooking(id);
    }

    @PutMapping("/{id}/in-use")
    @PreAuthorize("hasAnyRole('LAB_TECHNICIAN','LAB_MANAGER','SYSTEM_ADMIN')")
    public Booking markInUse(@PathVariable Integer id, Authentication authentication) {
        assertCanManage(currentUser(authentication), bookingService.getBookingById(id));
        return bookingService.markInUse(id);
    }

    @PutMapping("/{id}/complete")
    @PreAuthorize("hasAnyRole('LAB_TECHNICIAN','LAB_MANAGER','SYSTEM_ADMIN')")
    public Booking markCompleted(@PathVariable Integer id, Authentication authentication) {
        assertCanManage(currentUser(authentication), bookingService.getBookingById(id));
        return bookingService.markCompleted(id);
    }

    @PutMapping("/{id}/no-show")
    @PreAuthorize("hasAnyRole('LAB_TECHNICIAN','LAB_MANAGER','SYSTEM_ADMIN')")
    public Booking markNoShow(@PathVariable Integer id, Authentication authentication) {
        assertCanManage(currentUser(authentication), bookingService.getBookingById(id));
        return bookingService.markNoShow(id);
    }

    private User currentUser(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
    }

    private void assertCanAccess(User actor, Booking booking) {
        if (!canAccessBooking(actor, booking)) throw new AccessDeniedException("Booking access denied");
    }

    private boolean canAccessBooking(User actor, Booking booking) {
        String role = actor.getRole().getRoleName();
        if ("SYSTEM_ADMIN".equals(role)) return true;
        if (SELF_SERVICE_ROLES.contains(role)) return Objects.equals(actor.getUserId(), booking.getUserId());
        return sameEquipmentInstitution(actor, booking);
    }

    private void assertCanManage(User actor, Booking booking) {
        if (!"SYSTEM_ADMIN".equals(actor.getRole().getRoleName()) && !sameEquipmentInstitution(actor, booking)) {
            throw new AccessDeniedException("Booking belongs to another institution");
        }
    }

    private boolean sameEquipmentInstitution(User actor, Booking booking) {
        if (actor.getInstitutionId() == null || booking.getEquipmentId() == null) return false;
        Equipment equipment = equipmentRepository.findById(booking.getEquipmentId()).orElse(null);
        if (equipment == null || equipment.getDepartmentId() == null) return false;
        Department department = departmentRepository.findById(equipment.getDepartmentId()).orElse(null);
        return department != null && Objects.equals(actor.getInstitutionId(), department.getInstitutionId());
    }
}
