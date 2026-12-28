package com.project.Lab.Resource.Utilization.Platform.repository;

import com.project.Lab.Resource.Utilization.Platform.entity.Equipment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EquipmentRepository extends JpaRepository<Equipment, Integer> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Equipment e where e.equipmentId = :id")
    Optional<Equipment> findForBooking(@Param("id") Integer id);

    List<Equipment> findByEquipmentNameContainingIgnoreCase(String equipmentName);

    List<Equipment> findByStatus(String status);
    long countByStatus(String status);


}