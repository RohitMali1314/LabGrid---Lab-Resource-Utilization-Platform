package com.project.Lab.Resource.Utilization.Platform.controller;

import com.project.Lab.Resource.Utilization.Platform.dto.CostAllocationRequestDTO;
import com.project.Lab.Resource.Utilization.Platform.entity.Billing;
import com.project.Lab.Resource.Utilization.Platform.entity.CostAllocation;
import com.project.Lab.Resource.Utilization.Platform.entity.User;
import com.project.Lab.Resource.Utilization.Platform.repository.UserRepository;
import com.project.Lab.Resource.Utilization.Platform.service.BillingService;
import com.project.Lab.Resource.Utilization.Platform.service.CostAllocationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/api/billing")
public class BillingController {
    @Autowired private BillingService billingService;
    @Autowired private CostAllocationService costAllocationService;
    @Autowired private UserRepository userRepository;

    @PostMapping("/generate/{bookingId}")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ResponseEntity<Billing> generateInvoice(@PathVariable Integer bookingId) {
        return ResponseEntity.ok(billingService.generateInvoice(bookingId));
    }

    @GetMapping
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ResponseEntity<List<Billing>> getAllBills() {
        return ResponseEntity.ok(billingService.getAllBills());
    }

    @GetMapping("/{billId}")
    @PreAuthorize("hasAnyRole('DEPARTMENT_HEAD','INSTITUTION_ADMIN','SYSTEM_ADMIN')")
    public ResponseEntity<Billing> getBill(@PathVariable Integer billId, Authentication authentication) {
        Billing bill = billingService.getBillById(billId);
        assertOwnInstitution(currentUser(authentication), bill.getInstitutionId());
        return ResponseEntity.ok(bill);
    }

    @GetMapping("/institution/{institutionId}")
    @PreAuthorize("hasAnyRole('DEPARTMENT_HEAD','INSTITUTION_ADMIN','SYSTEM_ADMIN')")
    public ResponseEntity<List<Billing>> getInstitutionBills(@PathVariable Integer institutionId, Authentication authentication) {
        User actor = currentUser(authentication);
        assertOwnInstitution(actor, institutionId);
        return ResponseEntity.ok(billingService.getInstitutionBills(institutionId));
    }

    // This endpoint is a manual accounting override, not a payment-provider webhook.
    // Keep it restricted to the system administrator until a signed payment integration exists.
    @PutMapping("/pay/{billId}")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ResponseEntity<Billing> payInvoice(@PathVariable Integer billId) {
        return ResponseEntity.ok(billingService.payInvoice(billId));
    }

    @PutMapping("/cancel/{billId}")
    @PreAuthorize("hasAnyRole('INSTITUTION_ADMIN','SYSTEM_ADMIN')")
    public ResponseEntity<Billing> cancelInvoice(@PathVariable Integer billId, Authentication authentication) {
        assertBillAccess(billId, authentication);
        return ResponseEntity.ok(billingService.cancelInvoice(billId));
    }

    @DeleteMapping("/{billId}")
    @PreAuthorize("hasAnyRole('INSTITUTION_ADMIN','SYSTEM_ADMIN')")
    public ResponseEntity<String> deleteBill(@PathVariable Integer billId, Authentication authentication) {
        assertBillAccess(billId, authentication);
        billingService.deleteBill(billId);
        return ResponseEntity.ok("Invoice deleted successfully");
    }

    // Cost allocation writes and cross-institution split management are system-admin only.
    @PostMapping("/{billId}/allocations")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ResponseEntity<CostAllocation> createCostAllocation(@PathVariable Integer billId, @RequestBody CostAllocationRequestDTO dto) {
        dto.setBillId(billId);
        return ResponseEntity.ok(costAllocationService.createAllocation(dto));
    }

    @PostMapping("/{billId}/allocations/bulk")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ResponseEntity<List<CostAllocation>> createCostAllocations(@PathVariable Integer billId, @RequestBody List<CostAllocationRequestDTO> requests) {
        if (requests == null || requests.isEmpty() || requests.size() > 50) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Provide between 1 and 50 allocations");
        }
        for (CostAllocationRequestDTO dto : requests) {
            if (dto == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid allocation item");
            dto.setBillId(billId);
        }
        return ResponseEntity.ok(costAllocationService.createAllocations(billId, requests));
    }

    @GetMapping("/{billId}/allocations")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ResponseEntity<List<CostAllocation>> getCostAllocations(@PathVariable Integer billId) {
        billingService.getBillById(billId);
        return ResponseEntity.ok(costAllocationService.getByBill(billId));
    }

    @GetMapping("/allocations/{allocationId}")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ResponseEntity<CostAllocation> getAllocationById(@PathVariable Integer allocationId) {
        return ResponseEntity.ok(costAllocationService.getById(allocationId));
    }

    @GetMapping("/booking/{bookingId}/allocations")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ResponseEntity<List<CostAllocation>> getBookingCostAllocations(@PathVariable Integer bookingId) {
        return ResponseEntity.ok(costAllocationService.getByBooking(bookingId));
    }

    @GetMapping("/allocations/institution/{institutionId}")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ResponseEntity<List<CostAllocation>> getAllocationsByInstitution(@PathVariable Integer institutionId) {
        return ResponseEntity.ok(costAllocationService.getByInstitution(institutionId));
    }

    @GetMapping("/allocations/resource-share/{resourceShareId}")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ResponseEntity<List<CostAllocation>> getAllocationsByResourceShare(@PathVariable Integer resourceShareId) {
        return ResponseEntity.ok(costAllocationService.getByResourceShare(resourceShareId));
    }

    @GetMapping("/allocations/status/{status}")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ResponseEntity<List<CostAllocation>> getAllocationsByStatus(@PathVariable String status) {
        return ResponseEntity.ok(costAllocationService.getByStatus(status));
    }

    @PutMapping("/allocations/{allocationId}/approve")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ResponseEntity<CostAllocation> approveAllocation(@PathVariable Integer allocationId) {
        return ResponseEntity.ok(costAllocationService.approve(allocationId));
    }

    @PutMapping("/allocations/{allocationId}/pay")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ResponseEntity<CostAllocation> payAllocation(@PathVariable Integer allocationId) {
        return ResponseEntity.ok(costAllocationService.markAsPaid(allocationId));
    }

    @PutMapping("/allocations/{allocationId}/cancel")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ResponseEntity<CostAllocation> cancelAllocation(@PathVariable Integer allocationId, @RequestParam(required = false) String remarks) {
        return ResponseEntity.ok(costAllocationService.cancel(allocationId, remarks));
    }

    private User currentUser(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
    }

    private void assertBillAccess(Integer billId, Authentication authentication) {
        Billing bill = billingService.getBillById(billId);
        assertOwnInstitution(currentUser(authentication), bill.getInstitutionId());
    }

    private void assertOwnInstitution(User actor, Integer institutionId) {
        if ("SYSTEM_ADMIN".equals(actor.getRole().getRoleName())) return;
        if (institutionId == null || !Objects.equals(actor.getInstitutionId(), institutionId)) {
            throw new AccessDeniedException("Billing data belongs to another institution");
        }
    }
}
