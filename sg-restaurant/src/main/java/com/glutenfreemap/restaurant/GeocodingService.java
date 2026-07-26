package com.glutenfreemap.restaurant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
class GeocodingService {
    private final RestClient client;
    record Location(double latitude, double longitude, double bboxSouth, double bboxNorth, double bboxWest, double bboxEast) {}
    GeocodingService(@Value("${nominatim.url:https://nominatim.openstreetmap.org}") String url, @Value("${nominatim.user-agent:GlutenFreeMap/1.0 (contact@glutenfreemap.local)}") String userAgent) {
        var factory=new org.springframework.http.client.SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) Duration.ofSeconds(3).toMillis());
        factory.setReadTimeout((int) Duration.ofSeconds(3).toMillis());
        this.client=RestClient.builder().baseUrl(url).requestFactory(factory).defaultHeader(HttpHeaders.USER_AGENT, userAgent).defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE).build();
    }
    Optional<Location> geocode(String address, String postalCode, String locality) {
        try {
            List<?> results=client.get().uri(uri -> uri.path("/search").queryParam("street", address).queryParam("postalcode", postalCode).queryParam("city", locality).queryParam("country", "Spain").queryParam("countrycodes", "es").queryParam("format", "json").queryParam("limit", 1).queryParam("addressdetails", 1).build()).retrieve().body(List.class);
            if (results==null || results.isEmpty()) return Optional.empty();
            Object first=results.get(0);
            if (!(first instanceof Map<?,?> map)) return Optional.empty();
            Object lat=map.get("lat"); Object lon=map.get("lon");
            if (lat==null || lon==null) return Optional.empty();
            List<?> bbox=map.get("boundingbox") instanceof List<?> b ? b : null;
            if (bbox==null || bbox.size()<4) return Optional.of(new Location(parseDouble(lat), parseDouble(lon), parseDouble(lat), parseDouble(lat), parseDouble(lon), parseDouble(lon)));
            double south=parseDouble(bbox.get(0)), north=parseDouble(bbox.get(1)), west=parseDouble(bbox.get(2)), east=parseDouble(bbox.get(3));
            return Optional.of(new Location(parseDouble(lat), parseDouble(lon), south, north, west, east));
        } catch (RestClientException | NumberFormatException exception) { return Optional.empty(); }
    }
    private double parseDouble(Object value) { return value==null?0:Double.parseDouble(value.toString()); }
}
