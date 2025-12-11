package com.scoutscouts.web;

import com.scoutscouts.service.DashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/dashboard")
@CrossOrigin(origins = "*")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    // Renter dashboard
    @GetMapping("/renter")
    public ResponseEntity<DashboardService.RenterDashboard> getRenterDashboard(
            @RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(dashboardService.getRenterDashboard(userId));
    }

    // Owner dashboard
    @GetMapping("/owner")
    public ResponseEntity<DashboardService.OwnerDashboard> getOwnerDashboard(
            @RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(dashboardService.getOwnerDashboard(userId));
    }

    // Simple message for now
    @GetMapping
    public ResponseEntity<String> getDashboard() {
        return ResponseEntity.ok("Dashboard endpoints available at /renter and /owner");
    }
}