package com.TrackingProject.demo.service;

import com.TrackingProject.demo.dto.HistoryResponse;
import com.TrackingProject.demo.dto.LocationRequest;
import com.TrackingProject.demo.dto.NearbyPOIResponse;
import com.TrackingProject.demo.dto.POIResponse;

import java.util.List;

public interface LocationService {
    POIResponse processLocation(LocationRequest request);

    List<HistoryResponse> getUserHistory(Long userId);

    List<NearbyPOIResponse> getNearbyPOIs(double lat, double lon);
}
