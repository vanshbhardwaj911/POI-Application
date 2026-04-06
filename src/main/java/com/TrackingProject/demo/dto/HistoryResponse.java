package com.TrackingProject.demo.dto;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class HistoryResponse {

    private String poiName;
    private String type;
    private LocalDateTime visitedAt;
}