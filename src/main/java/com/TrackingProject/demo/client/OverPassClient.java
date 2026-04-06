package com.TrackingProject.demo.client;

import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@Component
public class OverPassClient {

    private final RestTemplate restTemplate;

    private final List<String> OVERPASS_SERVERS = List.of(
            "https://overpass-api.de/api/interpreter",
            "https://overpass.kumi.systems/api/interpreter",
            "https://lz4.overpass-api.de/api/interpreter"
    );

    public OverPassClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public String fetchPOIs(double lat, double lon) {

        String query = String.format("""
            [out:json][timeout:20];
            (
              nwr["amenity"="restaurant"](around:150,%f,%f);
              nwr["amenity"="fuel"](around:150,%f,%f);
              nwr["shop"="mall"](around:150,%f,%f);
            );
            out center;
        """, lat, lon, lat, lon, lat, lon);


        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.TEXT_PLAIN);
        headers.set("User-Agent", "POI-Tracker-App");

        HttpEntity<String> requestEntity = new HttpEntity<>(query, headers);

        for (String server : OVERPASS_SERVERS) {
            try {
                System.out.println("Trying server: " + server);

                String response = restTemplate.postForObject(
                        server,
                        requestEntity,
                        String.class
                );

                if (response != null && response.trim().startsWith("{")) {
                    return response;
                } else {
                    System.out.println("Invalid response (HTML/error) from: " + server);
                }

            } catch (Exception ex) {
                System.out.println("Failed on server: " + server + " -> " + ex.getMessage());
            }

            // small delay before retry
            try {
                Thread.sleep(1000);
            } catch (InterruptedException ignored) {}
        }

        throw new RuntimeException("All Overpass API servers failed or returned invalid response.");
    }
}