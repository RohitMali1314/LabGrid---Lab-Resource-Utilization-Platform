package com.project.Lab.Resource.Utilization.Platform.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.stream.Collectors;

class DemoEquipmentCatalogTest {
    @Test void coversSixtyUniquePhotoSerialsInSixDepartments() {
        var items = DemoEquipmentCatalog.ITEMS;
        assertEquals(60, items.size());
        assertEquals(60L, items.stream().map(DemoEquipmentCatalog.Item::serial).distinct().count());
        var departments = items.stream().collect(Collectors.groupingBy(DemoEquipmentCatalog.Item::department, Collectors.counting()));
        assertEquals(6, departments.size());
        assertTrue(departments.values().stream().allMatch(n -> n == 10L));
        var names = items.stream().collect(Collectors.toMap(DemoEquipmentCatalog.Item::serial, DemoEquipmentCatalog.Item::name));
        assertEquals("Bench DC Power Supply", names.get("ELEC004"));
        assertEquals("Solderless Breadboard", names.get("ELEC005"));
        assertEquals("Optical Microscope", names.get("CHEM009"));
        assertEquals("Lathe Machine", names.get("MECH001"));
        assertEquals("3D Printer", names.get("ROBO004"));
    }
}
