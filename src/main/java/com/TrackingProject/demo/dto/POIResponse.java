package com.TrackingProject.demo.dto;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class POIResponse {

    private boolean entered;
    private String poiName;
    private String message;
}
