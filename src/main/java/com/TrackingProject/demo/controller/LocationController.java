package com.TrackingProject.demo.controller;

import com.TrackingProject.demo.dto.HistoryResponse;
import com.TrackingProject.demo.dto.LocationRequest;
import com.TrackingProject.demo.dto.NearbyPOIResponse;
import com.TrackingProject.demo.dto.POIResponse;
import com.TrackingProject.demo.service.LocationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/location")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:5173") // your Vue app URL

public class LocationController {

    private final LocationService locationService;


    @PostMapping("/update")
    public ResponseEntity<POIResponse> updateLocation(@RequestBody LocationRequest request) {
        return ResponseEntity.ok(locationService.processLocation(request));
    }

    @GetMapping("/history/{userId}")
    public ResponseEntity<List<HistoryResponse>> getHistory(@PathVariable Long userId) {
        return ResponseEntity.ok(locationService.getUserHistory(userId));
    }

    @GetMapping("/pois")
    public ResponseEntity<List<NearbyPOIResponse>> getNearbyPOIs(
            @RequestParam double latitude,
            @RequestParam double longitude
    ) {
        return ResponseEntity.ok(locationService.getNearbyPOIs(latitude, longitude));
    }
}
