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
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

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
        restoreDemoInventory(institution);
        if (!adminEmail.isBlank() && adminPassword.length() >= 12 && users.findByEmail(adminEmail.toLowerCase(java.util.Locale.ROOT)).isEmpty()) {
            User u = new User(); u.setFirstName("LabGrid"); u.setLastName("Administrator"); u.setName("LabGrid Administrator");
            u.setEmail(adminEmail.toLowerCase(java.util.Locale.ROOT)); u.setPassword(passwords.encode(adminPassword));
            u.setRole(roles.findByRoleName("SYSTEM_ADMIN").orElseThrow()); u.setInstitutionId(institution.getInstitutionId());
            u.setIsActive(true); u.setCreatedAt(LocalDateTime.now()); users.save(u);
        }
    }
    private static final String DEMO_DESCRIPTION = "Illustrative equipment for the LabGrid portfolio demo";

    private void restoreDemoInventory(Institution institution) {
        Map<String, Equipment> bySerial = new HashMap<>();
        for (Equipment e : equipment.findAll()) {
            if (e.getSerialNo() != null) bySerial.putIfAbsent(e.getSerialNo().trim().toUpperCase(java.util.Locale.ROOT), e);
        }
        Map<String, DemoEquipmentCatalog.Item> catalog = new HashMap<>();
        DemoEquipmentCatalog.ITEMS.forEach(item -> catalog.put(item.serial(), item));
        // Repair only the original six illustrative records, retaining IDs and bookings.
        repair(institution, bySerial, catalog, "ELEC004", "Digital Oscilloscope", "OSC999");
        repair(institution, bySerial, catalog, "ELEC005", "Digital Multimeter", "DM123456");
        repair(institution, bySerial, catalog, "MECH001", "3D Printer", "ROBO004");
        repair(institution, bySerial, catalog, "CHEM001", "Digital Microscope", "CHEM009");
        repair(institution, bySerial, catalog, "COMP001", "Workstation", "COMP001");
        repair(institution, bySerial, catalog, "ROBO001", "Robotics Training Kit", "ROBO001");
        for (DemoEquipmentCatalog.Item item : DemoEquipmentCatalog.ITEMS) {
            if (bySerial.containsKey(item.serial())) continue;
            Equipment e = new Equipment();
            applyCatalog(institution, e, item);
            e.setStatus("AVAILABLE"); 
            e.setHourlyRate(new BigDecimal(item.rate()));
            e.setDescription(DEMO_DESCRIPTION);
            e.setCreatedAt(LocalDateTime.now());
            bySerial.put(item.serial(), equipment.save(e));
        }
    }

    private void repair(Institution institution, Map<String, Equipment> bySerial,
                        Map<String, DemoEquipmentCatalog.Item> catalog,
                        String oldSerial, String oldName, String newSerial) {
        Equipment e = bySerial.get(oldSerial);
        if (e == null || !oldName.equals(e.getEquipmentName()) || !DEMO_DESCRIPTION.equals(e.getDescription())) return;
        if (!oldSerial.equals(newSerial) && bySerial.containsKey(newSerial)) return;
        boolean belongsToDemo = departments.findById(e.getDepartmentId())
            .map(d -> Objects.equals(institution.getInstitutionId(), d.getInstitutionId())).orElse(false);
        if (!belongsToDemo) return;
        applyCatalog(institution, e, catalog.get(newSerial));
        equipment.save(e);
        bySerial.remove(oldSerial);
        bySerial.put(newSerial, e);
    }

    private void applyCatalog(Institution institute, Equipment e, DemoEquipmentCatalog.Item item) {
        Department d = departments.findAll().stream().filter(x -> item.department().equals(x.getDepartmentName()) && institute.getInstitutionId().equals(x.getInstitutionId())).findFirst().orElseGet(() -> {
            Department x=new Department(); x.setDepartmentName(item.department()); x.setInstitutionId(institute.getInstitutionId()); x.setCreatedAt(LocalDateTime.now()); return departments.save(x);
        });
        EquipmentCategory c = categories.findAll().stream().filter(x -> item.category().equals(x.getCategoryName())).findFirst().orElseGet(() -> {
            EquipmentCategory x = new EquipmentCategory(); x.setCategoryName(item.category()); return categories.save(x);
        });
        e.setEquipmentName(item.name()); e.setDepartmentId(d.getDepartmentId()); e.setCategoryId(c.getCategoryId());
        e.setSerialNo(item.serial()); e.setModelNo(item.model());
    }
}
