package com.TrackingProject.demo.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor

public class NearbyPOIResponse {

    private String name;
    private Double latitude;
    private Double longitude;
    private String type;
    private double distance; // in meters
}