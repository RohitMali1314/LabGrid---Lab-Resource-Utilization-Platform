package com.project.Lab.Resource.Utilization.Platform.service;

import com.project.Lab.Resource.Utilization.Platform.entity.*;
import com.project.Lab.Resource.Utilization.Platform.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class DemoDataInitializer implements ApplicationRunner {
    private final RoleRepository roles;
    private final InstitutionRepository institutions;
    private final DepartmentRepository departments;
    private final EquipmentCategoryRepository categories;
    private final EquipmentRepository equipment;
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final boolean enabled;
    private final String adminEmail, adminPassword;
    public DemoDataInitializer(RoleRepository roles, InstitutionRepository institutions,
            DepartmentRepository departments, EquipmentCategoryRepository categories, EquipmentRepository equipment,
            UserRepository users, PasswordEncoder passwords, @Value("${labgrid.demo.enabled:false}") boolean enabled,
            @Value("${labgrid.demo.admin-email:}") String adminEmail, @Value("${labgrid.demo.admin-password:}") String adminPassword) {
        this.roles=roles; this.institutions=institutions; this.departments=departments; this.categories=categories;
        this.equipment=equipment; this.users=users; this.passwords=passwords; this.enabled=enabled;
        this.adminEmail=adminEmail; this.adminPassword=adminPassword;
    }
    @Override @Transactional
    public void run(ApplicationArguments args) {
        for (String name : List.of("RESEARCHER","LAB_TECHNICIAN","LAB_MANAGER","DEPARTMENT_HEAD","INSTITUTION_ADMIN","SYSTEM_ADMIN","STUDENT")) {
            if (roles.findByRoleName(name).isEmpty()) {
                Role role = new Role(); role.setRoleName(name); roles.save(role);
            }
        }
        if (!enabled) return;
        Institution institution = institutions.findByNameIgnoreCase("LabGrid Demo Institute").orElseGet(() -> {
            Institution i = new Institution(); i.setName("LabGrid Demo Institute"); i.setCreatedAt(LocalDateTime.now());
            return institutions.save(i);
        });
        if (equipment.count() == 0) {
            seedEquipment(institution, "Electronics", "Measurement", "Digital Oscilloscope", "ELEC004", "100 MHz", "250");
            seedEquipment(institution, "Electronics", "Measurement", "Digital Multimeter", "ELEC005", "Bench DMM", "80");
            seedEquipment(institution, "Mechanical", "Fabrication", "3D Printer", "MECH001", "FDM", "180");
            seedEquipment(institution, "Computer Science", "Computing", "Workstation", "COMP001", "Research PC", "100");
            seedEquipment(institution, "Chemistry", "Analysis", "Digital Microscope", "CHEM001", "Optical", "120");
            seedEquipment(institution, "Robotics", "Prototyping", "Robotics Training Kit", "ROBO001", "Educational", "150");
        }
        if (!adminEmail.isBlank() && adminPassword.length() >= 12 && users.findByEmail(adminEmail.toLowerCase(java.util.Locale.ROOT)).isEmpty()) {
            User u = new User(); u.setFirstName("LabGrid"); u.setLastName("Administrator"); u.setName("LabGrid Administrator");
            u.setEmail(adminEmail.toLowerCase(java.util.Locale.ROOT)); u.setPassword(passwords.encode(adminPassword));
            u.setRole(roles.findByRoleName("SYSTEM_ADMIN").orElseThrow()); u.setInstitutionId(institution.getInstitutionId());
            u.setIsActive(true); u.setCreatedAt(LocalDateTime.now()); users.save(u);
        }
    }
    private void seedEquipment(Institution institute, String department, String category, String name, String serial, String model, String rate) {
        Department d = departments.findAll().stream().filter(x -> department.equals(x.getDepartmentName()) && institute.getInstitutionId().equals(x.getInstitutionId())).findFirst().orElseGet(() -> {
            Department x=new Department(); x.setDepartmentName(department); x.setInstitutionId(institute.getInstitutionId()); x.setCreatedAt(LocalDateTime.now()); return departments.save(x);
        });
        EquipmentCategory c = categories.findAll().stream().filter(x -> category.equals(x.getCategoryName())).findFirst().orElseGet(() -> {
            EquipmentCategory x = new EquipmentCategory(); x.setCategoryName(category); return categories.save(x);
        });
        Equipment e = new Equipment(); e.setEquipmentName(name); e.setDepartmentId(d.getDepartmentId()); e.setCategoryId(c.getCategoryId());
        e.setSerialNo(serial); e.setModelNo(model); e.setStatus("AVAILABLE"); e.setHourlyRate(new BigDecimal(rate));
        e.setDescription("Illustrative equipment for the LabGrid portfolio demo"); e.setCreatedAt(LocalDateTime.now()); equipment.save(e);
    }
}
