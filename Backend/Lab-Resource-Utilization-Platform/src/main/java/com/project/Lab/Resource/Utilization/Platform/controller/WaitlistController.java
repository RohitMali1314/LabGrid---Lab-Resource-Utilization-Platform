package com.project.Lab.Resource.Utilization.Platform.controller;

import com.project.Lab.Resource.Utilization.Platform.dto.WaitlistRequestDTO;
import com.project.Lab.Resource.Utilization.Platform.dto.WaitlistResponseDTO;
import com.project.Lab.Resource.Utilization.Platform.service.WaitlistService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;
import com.project.Lab.Resource.Utilization.Platform.repository.UserRepository;
import com.project.Lab.Resource.Utilization.Platform.repository.WaitlistRepository;

@RestController
@RequestMapping("/api/waitlist")

public class WaitlistController {

    @Autowired
    private WaitlistService waitlistService;
    @Autowired private UserRepository users;
    @Autowired private WaitlistRepository waitlists;
    private Integer currentUser(Authentication auth) { return users.findByEmail(auth.getName()).orElseThrow().getUserId(); }
    private void checkOwner(Integer id, Authentication auth) { if (!Objects.equals(id,currentUser(auth))) throw new AccessDeniedException("Access denied"); }

    @PostMapping
    @PreAuthorize("hasAnyRole('STUDENT','RESEARCHER')")
    public WaitlistResponseDTO joinWaitlist(
            @RequestBody WaitlistRequestDTO request, Authentication auth) {
        request.setUserId(currentUser(auth));
        return waitlistService.joinWaitlist(request);

    }

    @GetMapping("/my/{userId}")
    @PreAuthorize("isAuthenticated()")
    public List<WaitlistResponseDTO> getMyWaitlist(
            @PathVariable Integer userId, Authentication auth) {
        checkOwner(userId, auth);
        return waitlistService.getMyWaitlist(userId);

    }

    @GetMapping("/equipment/{equipmentId}")
    @PreAuthorize("hasAnyRole(\'LAB_TECHNICIAN\',\'LAB_MANAGER\',\'DEPARTMENT_HEAD\',\'INSTITUTION_ADMIN\',\'SYSTEM_ADMIN\')")
    public List<WaitlistResponseDTO> getEquipmentWaitlist(
            @PathVariable Integer equipmentId) {

        return waitlistService.getEquipmentWaitlist(equipmentId);

    }

    @DeleteMapping("/{waitlistId}")
    @PreAuthorize("isAuthenticated()")
    public String removeFromWaitlist(
            @PathVariable Integer waitlistId, Authentication auth) {
        checkOwner(waitlists.findById(waitlistId).orElseThrow().getUserId(), auth);
        waitlistService.removeFromWaitlist(waitlistId);

        return "Removed Successfully";

    }

}