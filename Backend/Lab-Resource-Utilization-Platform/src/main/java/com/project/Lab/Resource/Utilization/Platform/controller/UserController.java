package com.project.Lab.Resource.Utilization.Platform.controller;

import com.project.Lab.Resource.Utilization.Platform.entity.User;
import com.project.Lab.Resource.Utilization.Platform.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import com.project.Lab.Resource.Utilization.Platform.repository.RoleRepository;
import com.project.Lab.Resource.Utilization.Platform.entity.Role;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

@RestController
@RequestMapping("/api/users")

public class UserController {

    @Autowired
    private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    private void requireManaged(User target, Authentication auth) {
        User actor = userRepository.findByEmail(auth.getName()).orElseThrow();
        if (!"SYSTEM_ADMIN".equals(actor.getRole().getRoleName()) && (!java.util.Objects.equals(actor.getInstitutionId(), target.getInstitutionId()) || "SYSTEM_ADMIN".equals(target.getRole().getRoleName()))) throw new AccessDeniedException("Access denied");
    }

    // ==========================================================
    // GET ALL USERS
    // Institution Admin, Department Head & System Admin
    // ==========================================================
    @GetMapping
    @PreAuthorize("hasAnyRole('SYSTEM_ADMIN','INSTITUTION_ADMIN','DEPARTMENT_HEAD')")
    public List<User> getAllUsers(Authentication auth) {

        User actor = userRepository.findByEmail(auth.getName()).orElseThrow();
        return userRepository.findAll().stream().filter(target -> "SYSTEM_ADMIN".equals(actor.getRole().getRoleName()) || (java.util.Objects.equals(actor.getInstitutionId(), target.getInstitutionId()) && !"SYSTEM_ADMIN".equals(target.getRole().getRoleName()))).toList();

    }

    // ==========================================================
    // GET USER BY ID
    // ==========================================================
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SYSTEM_ADMIN','INSTITUTION_ADMIN','DEPARTMENT_HEAD')")
    public User getUserById(@PathVariable Integer id, Authentication auth) {

        User target = userRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));
        requireManaged(target, auth);
        return target;
    }

    // ==========================================================
    // UPDATE USER
    // System Admin & Institution Admin
    // ==========================================================
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SYSTEM_ADMIN','INSTITUTION_ADMIN')")
    public User updateUser(
            @PathVariable Integer id,
            @RequestBody User updatedUser, Authentication auth
    ) {

        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        requireManaged(user, auth);
        user.setFirstName(updatedUser.getFirstName());
        user.setLastName(updatedUser.getLastName());
        user.setName(updatedUser.getName());
        user.setEmail(updatedUser.getEmail());
        user.setPhone(updatedUser.getPhone());
        user.setIsActive(updatedUser.getIsActive());
        if (updatedUser.getRole() != null && updatedUser.getRole().getRoleId() != null) {
            boolean system = auth.getAuthorities().stream()
                    .anyMatch(x -> x.getAuthority().equals("ROLE_SYSTEM_ADMIN"));
            if (!system) throw new AccessDeniedException("Only a system administrator may change account roles");
            Role role = roleRepository.findById(updatedUser.getRole().getRoleId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid role"));
            user.setRole(role);
        }

        return userRepository.save(user);

    }

    // A public request never confers staff permissions. Only a system admin may review.
    @PutMapping("/{id}/role-request")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    @Transactional
    public User reviewRoleRequest(@PathVariable Integer id, @RequestParam String expectedRole,
                                  @RequestParam boolean approve, Authentication auth) {
        User target = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        requireManaged(target, auth);
        if (target.getEmail().equals(auth.getName())) throw new AccessDeniedException("Cannot review own role request");
        String pending = target.getRequestedRole();
        if (pending == null || !pending.equals(expectedRole) ||
                !java.util.Set.of("LAB_TECHNICIAN","LAB_MANAGER","DEPARTMENT_HEAD","INSTITUTION_ADMIN","SYSTEM_ADMIN").contains(pending))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Role request has changed");
        if (approve) {
            if (!Boolean.TRUE.equals(target.getIsActive()) || !"STUDENT".equals(target.getRole().getRoleName()))
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Only active student accounts can be approved");
            target.setRole(roleRepository.findByRoleName(pending).orElseThrow());
        }
        target.setRequestedRole(null);
        return userRepository.save(target);
    }

    // ==========================================================
    // DELETE USER
    // System Admin Only
    // ==========================================================
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public String deleteUser(@PathVariable Integer id) {

        userRepository.deleteById(id);

        return "User deleted successfully";

    }

    // ==========================================================
    // ACTIVATE / DEACTIVATE USER
    // System Admin & Institution Admin
    // ==========================================================
    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SYSTEM_ADMIN','INSTITUTION_ADMIN')")
    public User changeStatus(
            @PathVariable Integer id,
            @RequestParam Boolean active, Authentication auth
    ) {

        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        requireManaged(user, auth);
        user.setIsActive(active);

        return userRepository.save(user);

    }

}