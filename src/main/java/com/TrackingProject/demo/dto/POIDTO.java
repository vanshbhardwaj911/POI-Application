package com.TrackingProject.demo.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class POIDTO {

    private String name;
    private Double latitude;
    private Double longitude;
    private String type;
}
