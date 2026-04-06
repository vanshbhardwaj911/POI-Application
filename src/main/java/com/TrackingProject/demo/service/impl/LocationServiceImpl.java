package com.TrackingProject.demo.service.impl;

import com.TrackingProject.demo.client.OverPassClient;
import com.TrackingProject.demo.dto.*;
import com.TrackingProject.demo.entity.User;
import com.TrackingProject.demo.entity.VisitedPOI;
import com.TrackingProject.demo.exception.ResourceNotFoundException; // 👈 NEW IMPORT
import com.TrackingProject.demo.repository.UserRepository;
import com.TrackingProject.demo.repository.VisitedPOIRepository;
import com.TrackingProject.demo.service.LocationService;
import com.TrackingProject.demo.util.DistanceUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class LocationServiceImpl implements LocationService {

    private final OverPassClient overpassClient;
    private final UserRepository userRepository;
    private final VisitedPOIRepository visitedPOIRepository;

    private final ObjectMapper mapper = new ObjectMapper();

    private static final double THRESHOLD = 5.0;
    private static final int STABILITY_COUNT = 3;
    private static final int COOLDOWN_HOURS = 4;

    private List<POIDTO> cachedPOIs = new ArrayList<>();
    private double lastLat = 0;
    private double lastLon = 0;
    private long lastFetchTime = 0;

    private static final long CACHE_DURATION = 30000; // 30 sec
    private static final double LOCATION_CHANGE_THRESHOLD = 0.001;

    private final Map<Long, String> lastPOIMap = new ConcurrentHashMap<>();
    private final Map<Long, Integer> countMap = new ConcurrentHashMap<>();

    @Override
    public POIResponse processLocation(LocationRequest request) {

        // 👇 UPDATED: Now uses your custom exception!
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + request.getUserId()));

        if (!user.getConsent()) {
            return new POIResponse(false, null, "No consent");
        }

        if (shouldRefreshCache(request.getLatitude(), request.getLongitude())) {
            try {
                String json = overpassClient.fetchPOIs(
                        request.getLatitude(),
                        request.getLongitude()
                );

                cachedPOIs = parsePOIs(json);
                lastLat = request.getLatitude();
                lastLon = request.getLongitude();
                lastFetchTime = System.currentTimeMillis();

                System.out.println("POIs refreshed");
                cachedPOIs.forEach(System.out::println);

            } catch (Exception e) {
                System.out.println("Failed to fetch POIs: " + e.getMessage());
            }
        }

        if (cachedPOIs.isEmpty()) {
            return new POIResponse(false, null, "No POIs available");
        }

        POIDTO nearest = null;
        double minDistance = Double.MAX_VALUE;

        for (POIDTO poi : cachedPOIs) {
            double distance = DistanceUtil.calculate(
                    request.getLatitude(),
                    request.getLongitude(),
                    poi.getLatitude(),
                    poi.getLongitude()
            );

            if (distance < minDistance) {
                minDistance = distance;
                nearest = poi;
            }
        }

        if (nearest == null) {
            return new POIResponse(false, null, null);
        }

        System.out.println("Nearest POI: " + nearest.getName() + " | " + minDistance);

        if (minDistance > THRESHOLD) {
            lastPOIMap.remove(user.getId());
            countMap.remove(user.getId());
            return new POIResponse(false, null, null);
        }

        String lastPoi = lastPOIMap.get(user.getId());

        if (nearest.getName().equalsIgnoreCase(lastPoi)) {
            countMap.put(user.getId(),
                    countMap.getOrDefault(user.getId(), 0) + 1);
        } else {
            lastPOIMap.put(user.getId(), nearest.getName());
            countMap.put(user.getId(), 1);
        }

        int currentCount = countMap.get(user.getId());
        System.out.println("Stability Count: " + currentCount);

        // 👇 Not stable yet → no notification
        if (currentCount < STABILITY_COUNT) {
            return new POIResponse(false, null, null);
        }

        List<VisitedPOI> history = visitedPOIRepository.findByUserId(user.getId());

        POIDTO finalNearest = nearest;
        boolean recentlyVisited = history.stream()
                .anyMatch(v ->
                        v.getPoiName().equalsIgnoreCase(finalNearest.getName()) &&
                                v.getVisitedAt().isAfter(
                                        LocalDateTime.now().minusHours(COOLDOWN_HOURS)
                                )
                );

        if (recentlyVisited) {
            System.out.println("Cooldown active");
            return new POIResponse(false, null, null);
        }

        visitedPOIRepository.save(
                VisitedPOI.builder()
                        .poiName(nearest.getName())
                        .latitude(nearest.getLatitude())
                        .longitude(nearest.getLongitude())
                        .type(nearest.getType())
                        .visitedAt(LocalDateTime.now())
                        .user(user)
                        .build()
        );

        // reset stability after entry
        lastPOIMap.remove(user.getId());
        countMap.remove(user.getId());

        return new POIResponse(
                true,
                nearest.getName(),
                "Welcome to " + nearest.getName()
        );
    }

    private boolean shouldRefreshCache(double lat, double lon) {

        if (cachedPOIs.isEmpty()) return true;

        if (System.currentTimeMillis() - lastFetchTime > CACHE_DURATION) return true;

        double latDiff = Math.abs(lat - lastLat);
        double lonDiff = Math.abs(lon - lastLon);

        return latDiff > LOCATION_CHANGE_THRESHOLD || lonDiff > LOCATION_CHANGE_THRESHOLD;
    }

    private List<POIDTO> parsePOIs(String jsonResponse) {

        List<POIDTO> pois = new ArrayList<>();

        if (jsonResponse == null || !jsonResponse.trim().startsWith("{")) {
            return pois;
        }

        try {
            JsonNode root = mapper.readTree(jsonResponse);
            JsonNode elements = root.get("elements");

            if (elements != null && elements.isArray()) {

                for (JsonNode node : elements) {

                    String name = node.path("tags").path("name").asText("Unknown");

                    String type = node.path("tags").has("amenity") ?
                            node.path("tags").path("amenity").asText() :
                            node.path("tags").path("shop").asText("unknown");

                    // Handle both 'center' (Polygons like Malls) and direct lat/lon (Nodes)
                    double poiLat;
                    double poiLon;

                    if (node.has("center")) {
                        poiLat = node.path("center").get("lat").asDouble();
                        poiLon = node.path("center").get("lon").asDouble();
                    } else if (node.has("lat") && node.has("lon")) {
                        poiLat = node.get("lat").asDouble();
                        poiLon = node.get("lon").asDouble();
                    } else {
                        continue;
                    }

                    pois.add(new POIDTO(
                            name,
                            poiLat,
                            poiLon,
                            type
                    ));
                }
            }

        } catch (Exception e) {
            System.out.println("JSON parsing failed: " + e.getMessage());
        }

        return pois;
    }

    @Override
    public List<HistoryResponse> getUserHistory(Long userId) {
        return visitedPOIRepository.findByUserId(userId)
                .stream()
                .map(v -> new HistoryResponse(
                        v.getPoiName(),
                        v.getType(),
                        v.getVisitedAt()
                ))
                .toList();
    }

    @Override
    public List<NearbyPOIResponse> getNearbyPOIs(double lat, double lon) {

        if (shouldRefreshCache(lat, lon)) {
            try {
                String json = overpassClient.fetchPOIs(lat, lon);
                cachedPOIs = parsePOIs(json);
                lastLat = lat;
                lastLon = lon;
                lastFetchTime = System.currentTimeMillis();
            } catch (Exception e) {
                System.out.println("Failed to fetch POIs: " + e.getMessage());
            }
        }

        List<NearbyPOIResponse> result = new ArrayList<>();

        for (POIDTO poi : cachedPOIs) {

            double distance = DistanceUtil.calculate(
                    lat, lon,
                    poi.getLatitude(),
                    poi.getLongitude()
            );

            result.add(new NearbyPOIResponse(
                    poi.getName(),
                    poi.getLatitude(),
                    poi.getLongitude(),
                    poi.getType(),
                    distance
            ));
        }

        result.sort(Comparator.comparingDouble(NearbyPOIResponse::getDistance));
        return result;
    }
}
