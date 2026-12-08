package com.example.AutoSosBack.service;

import com.example.AutoSosBack.dto.HospitalAlertDTO;
import com.example.AutoSosBack.model.CrashEvent;
import com.example.AutoSosBack.model.UserProfile;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.maps.GeoApiContext;
import com.google.maps.PlacesApi;
import com.google.maps.model.LatLng;
import com.google.maps.model.PlaceDetails;
import com.google.maps.model.PlaceType;
import com.google.maps.model.PlacesSearchResponse;
import com.google.maps.model.PlacesSearchResult;
import com.google.maps.model.RankBy;
import com.google.maps.PlaceDetailsRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class HospitalService {

    private static final Logger log = LoggerFactory.getLogger(HospitalService.class);

    private static final String[] ENDPOINTS = {
            "https://ovp.dresel.systems/api-as/interpreter",
            "https://overpass.private.coffee/api/interpreter",
            "https://overpass-api.de/api/interpreter"
    };
    private static final int[] RADII_METERS = {5000, 15000, 30000};
    private static final int MAX_EMAIL_LOOKUP_CANDIDATES = 5;

    private static final Pattern MAILTO_PATTERN =
            Pattern.compile("mailto:([a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,})", Pattern.CASE_INSENSITIVE);
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}");
    private static final Pattern CONTACT_LINK_PATTERN =
            Pattern.compile("href\\s*=\\s*[\"']([^\"']*contact[^\"']*)[\"']", Pattern.CASE_INSENSITIVE);

    private static final Set<String> IGNORED_EMAIL_DOMAINS = Set.of(
            "example.com", "example.org", "example.net", "test.com",
            "sentry.io", "wixpress.com", "w3.org", "schema.org", "googleapis.com"
    );
    private static final Set<String> IGNORED_TLDS = Set.of(
            "png", "jpg", "jpeg", "gif", "svg", "webp", "ico", "css", "js", "woff", "woff2", "ttf", "pdf"
    );
    private static final List<String> PREFERRED_PREFIXES = List.of(
            "emergency", "er", "trauma", "casualty", "ambulance", "info", "contact", "hospital", "care", "help", "support", "reception"
    );

    private final RestTemplate overpassRest;
    private final RestTemplate websiteRest;
    private final ObjectMapper mapper = new ObjectMapper();

    @Value("${google.maps.api-key:}")
    private String googleMapsApiKey;

    @Autowired
    public HospitalService() {
        this(createRestTemplate(5000, 20000), createRestTemplate(3000, 4000));
    }

    HospitalService(RestTemplate overpassRest, RestTemplate websiteRest) {
        this.overpassRest = overpassRest;
        this.websiteRest = websiteRest;
    }

    private static RestTemplate createRestTemplate(int connectTimeoutMs, int readTimeoutMs) {
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(connectTimeoutMs);
        f.setReadTimeout(readTimeoutMs);
        return new RestTemplate(f);
    }

    public HospitalAlertDTO findNearestHospital(double latitude, double longitude) throws Exception {
        CrashEvent dummyCrash = new CrashEvent();
        dummyCrash.setLatitude(latitude);
        dummyCrash.setLongitude(longitude);
        return findNearestHospital(dummyCrash, List.of());
    }

    public HospitalAlertDTO findNearestHospital(CrashEvent crash, List<UserProfile> users) throws Exception {
        double lat = crash.getLatitude();
        double lon = crash.getLongitude();
        validateCoordinates(lat, lon);

        Hospital overpassBest = null;
        Exception overpassError = null;
        try {
            for (int radius : RADII_METERS) {
                List<Hospital> found = queryOverpass(lat, lon, radius);
                if (!found.isEmpty()) {
                    found.sort(Comparator.comparingDouble(h -> h.distanceKm));
                    overpassBest = selectBestHospital(found);
                    break;
                }
            }
        } catch (Exception e) {
            overpassError = e;
            log.warn("Overpass hospital lookup failed: {}", e.getMessage());
        }

        if (overpassBest != null && isValidEmail(overpassBest.email)) {
            return toAlertDto(overpassBest, crash, users);
        }

        if (googleMapsApiKey != null && !googleMapsApiKey.isBlank()) {
            Hospital googleHospital = lookupViaGooglePlaces(lat, lon);
            if (googleHospital != null && (overpassBest == null || isValidEmail(googleHospital.email))) {
                return toAlertDto(googleHospital, crash, users);
            }
        }

        if (overpassBest != null) {
            return toAlertDto(overpassBest, crash, users);
        }
        if (overpassError != null) {
            throw overpassError;
        }
        throw new RuntimeException("No hospital found within 30 km");
    }

    private void validateCoordinates(double lat, double lon) {
        if (Double.isNaN(lat) || Double.isNaN(lon) || lat < -90 || lat > 90 || lon < -180 || lon > 180) {
            throw new IllegalArgumentException("Invalid GPS coordinates: (" + lat + ", " + lon + ")");
        }
        if (lat == 0.0 && lon == 0.0) {
            throw new IllegalArgumentException("GPS coordinates are (0.0, 0.0); location fix not yet available");
        }
    }

    private HospitalAlertDTO toAlertDto(Hospital h, CrashEvent crash, List<UserProfile> users) {
        return new HospitalAlertDTO(
                h.name,
                h.address,
                h.distanceKm,
                h.phone,
                h.email,
                h.website,
                h.latitude,
                h.longitude,
                crash,
                users
        );
    }

    private Hospital lookupViaGooglePlaces(double lat, double lon) {
        GeoApiContext context = null;
        try {
            context = new GeoApiContext.Builder().apiKey(googleMapsApiKey.trim()).build();
            PlacesSearchResponse search = PlacesApi.nearbySearchQuery(context, new LatLng(lat, lon))
                    .type(PlaceType.HOSPITAL)
                    .rankby(RankBy.DISTANCE)
                    .await();

            if (search.results == null || search.results.length == 0) {
                return null;
            }

            Hospital fallback = null;
            int limit = Math.min(search.results.length, MAX_EMAIL_LOOKUP_CANDIDATES);
            for (int i = 0; i < limit; i++) {
                PlacesSearchResult res = search.results[i];
                PlaceDetails details = PlacesApi.placeDetails(context, res.placeId)
                        .fields(
                                PlaceDetailsRequest.FieldMask.NAME,
                                PlaceDetailsRequest.FieldMask.FORMATTED_ADDRESS,
                                PlaceDetailsRequest.FieldMask.FORMATTED_PHONE_NUMBER,
                                PlaceDetailsRequest.FieldMask.WEBSITE,
                                PlaceDetailsRequest.FieldMask.GEOMETRY
                        )
                        .await();

                Hospital h = new Hospital();
                h.name = details.name != null ? details.name : res.name;
                h.address = details.formattedAddress;
                h.phone = details.formattedPhoneNumber;
                h.website = details.website != null ? details.website.toString() : null;
                if (details.geometry != null && details.geometry.location != null) {
                    h.latitude = details.geometry.location.lat;
                    h.longitude = details.geometry.location.lng;
                    h.distanceKm = haversineKm(lat, lon, h.latitude, h.longitude);
                }
                if (h.website != null) {
                    h.email = extractEmailFromWebsite(h.website);
                }
                if (fallback == null) {
                    fallback = h;
                }
                if (isValidEmail(h.email)) {
                    return h;
                }
            }
            return fallback;
        } catch (Exception e) {
            log.warn("Google Places hospital lookup failed: {}", e.getMessage());
            return null;
        } finally {
            if (context != null) {
                context.shutdown();
            }
        }
    }

    private Hospital selectBestHospital(List<Hospital> sortedHospitals) {
        int limit = Math.min(sortedHospitals.size(), MAX_EMAIL_LOOKUP_CANDIDATES);
        for (int i = 0; i < limit; i++) {
            Hospital candidate = sortedHospitals.get(i);
            if (isValidEmail(candidate.email)) {
                return candidate;
            }
            if (candidate.website != null && !candidate.website.isBlank()) {
                String extracted = extractEmailFromWebsite(candidate.website);
                if (isValidEmail(extracted)) {
                    candidate.email = extracted;
                    return candidate;
                }
            }
        }
        return sortedHospitals.get(0);
    }

    private List<Hospital> queryOverpass(double lat, double lon, int radius) throws Exception {
        String ql = """
                [out:json][timeout:15];
                (
                  node["amenity"="hospital"](around:%d,%f,%f);
                  way["amenity"="hospital"](around:%d,%f,%f);
                  relation["amenity"="hospital"](around:%d,%f,%f);
                  node["healthcare"="hospital"](around:%d,%f,%f);
                  way["healthcare"="hospital"](around:%d,%f,%f);
                  relation["healthcare"="hospital"](around:%d,%f,%f);
                );
                out center tags;
                """.formatted(
                radius, lat, lon,
                radius, lat, lon,
                radius, lat, lon,
                radius, lat, lon,
                radius, lat, lon,
                radius, lat, lon
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        headers.set("User-Agent", "AutoSosBack/1.0");

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("data", ql);

        String json = null;
        Exception last = null;
        for (String endpoint : ENDPOINTS) {
            try {
                json = overpassRest.postForObject(endpoint, new HttpEntity<>(body, headers), String.class);
                if (json != null && !json.isBlank()) {
                    break;
                }
            } catch (Exception e) {
                last = e;
            }
        }
        if (json == null) {
            throw new RuntimeException("Overpass unavailable", last);
        }

        Map<String, Hospital> deduplicated = new LinkedHashMap<>();
        for (JsonNode el : mapper.readTree(json).path("elements")) {
            JsonNode tags = el.path("tags");
            double hLat = el.has("lat") ? el.get("lat").asDouble() : el.path("center").path("lat").asDouble(Double.NaN);
            double hLon = el.has("lon") ? el.get("lon").asDouble() : el.path("center").path("lon").asDouble(Double.NaN);
            if (Double.isNaN(hLat) || Double.isNaN(hLon)) continue;

            String osmKey = el.path("type").asText("") + ":" + el.path("id").asText("");
            if (deduplicated.containsKey(osmKey)) continue;

            Hospital h = new Hospital();
            String name = firstTag(tags, "name", "official_name", "short_name");
            h.name = name != null ? name : "Unnamed hospital";
            h.phone = firstTag(tags, "phone", "contact:phone", "emergency:phone", "mobile", "contact:mobile");
            h.email = parseFirstValidEmail(firstTag(tags, "email", "contact:email", "emergency:email"));
            h.website = firstTag(tags, "website", "contact:website", "url");
            h.address = buildAddress(tags);
            h.latitude = hLat;
            h.longitude = hLon;
            h.distanceKm = haversineKm(lat, lon, hLat, hLon);
            deduplicated.put(osmKey, h);
        }
        return new ArrayList<>(deduplicated.values());
    }

    String extractEmailFromWebsite(String rawUrl) {
        String normalized = normalizeHttpUrl(rawUrl);
        if (normalized == null) return null;

        String html = fetchPage(normalized);
        if (html == null) return null;

        String email = pickBestEmailFromHtml(html);
        if (email != null) return email;

        Matcher contactMatcher = CONTACT_LINK_PATTERN.matcher(html);
        if (contactMatcher.find()) {
            String contactHref = contactMatcher.group(1);
            String resolvedContactUrl = resolveRelativeUrl(normalized, contactHref);
            if (resolvedContactUrl != null && !resolvedContactUrl.equals(normalized)) {
                String contactHtml = fetchPage(resolvedContactUrl);
                if (contactHtml != null) {
                    return pickBestEmailFromHtml(contactHtml);
                }
            }
        }
        return null;
    }

    private String fetchPage(String url) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("User-Agent", "Mozilla/5.0 (compatible; AutoSosBack/1.0)");
            ResponseEntity<String> response = websiteRest.exchange(
                    url, HttpMethod.GET, new HttpEntity<>(headers), String.class
            );
            return response.getBody();
        } catch (Exception e) {
            return null;
        }
    }

    private String pickBestEmailFromHtml(String html) {
        Set<String> candidates = new LinkedHashSet<>();

        Matcher mailto = MAILTO_PATTERN.matcher(html);
        while (mailto.find()) {
            String candidate = mailto.group(1).trim().toLowerCase(Locale.ROOT);
            if (isValidEmail(candidate)) {
                candidates.add(candidate);
            }
        }

        Matcher plain = EMAIL_PATTERN.matcher(html);
        while (plain.find()) {
            String candidate = plain.group().trim().toLowerCase(Locale.ROOT);
            if (isValidEmail(candidate)) {
                candidates.add(candidate);
            }
        }

        for (String prefix : PREFERRED_PREFIXES) {
            for (String candidate : candidates) {
                if (candidate.startsWith(prefix)) {
                    return candidate;
                }
            }
        }
        return candidates.stream().findFirst().orElse(null);
    }

    private String normalizeHttpUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) return null;
        String trimmed = rawUrl.trim();
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            trimmed = "https://" + trimmed;
        }
        try {
            URI uri = URI.create(trimmed);
            String scheme = uri.getScheme();
            if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
                return null;
            }
            if (uri.getHost() == null || uri.getHost().isBlank()) {
                return null;
            }
            return uri.toString();
        } catch (Exception e) {
            return null;
        }
    }

    private String resolveRelativeUrl(String baseUrl, String href) {
        try {
            URI resolved = URI.create(baseUrl).resolve(href.trim());
            String scheme = resolved.getScheme();
            if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
                return null;
            }
            return resolved.toString();
        } catch (Exception e) {
            return null;
        }
    }

    private String parseFirstValidEmail(String raw) {
        if (raw == null || raw.isBlank()) return null;
        for (String part : raw.split("[;,]")) {
            String trimmed = part.trim();
            if (isValidEmail(trimmed)) {
                return trimmed;
            }
        }
        return null;
    }

    static boolean isValidEmail(String email) {
        if (email == null || email.isBlank()) return false;
        String lower = email.trim().toLowerCase(Locale.ROOT);
        if (!EMAIL_PATTERN.matcher(lower).matches()) return false;

        int at = lower.indexOf('@');
        String domain = lower.substring(at + 1);
        if (IGNORED_EMAIL_DOMAINS.contains(domain)) return false;

        int lastDot = domain.lastIndexOf('.');
        if (lastDot < 0 || lastDot == domain.length() - 1) return false;
        String tld = domain.substring(lastDot + 1);
        return !IGNORED_TLDS.contains(tld);
    }

    private String firstTag(JsonNode tags, String... keys) {
        for (String k : keys) {
            if (tags.hasNonNull(k)) {
                String value = tags.get(k).asText("").trim();
                if (!value.isEmpty()) return value;
            }
        }
        return null;
    }

    private String buildAddress(JsonNode tags) {
        if (tags.hasNonNull("addr:full")) {
            String full = tags.get("addr:full").asText("").trim();
            if (!full.isEmpty()) return full;
        }
        List<String> parts = new ArrayList<>();
        for (String k : new String[]{"addr:housenumber", "addr:street", "addr:suburb", "addr:city", "addr:state", "addr:postcode"}) {
            if (tags.hasNonNull(k)) {
                String val = tags.get(k).asText("").trim();
                if (!val.isEmpty()) parts.add(val);
            }
        }
        return parts.isEmpty() ? null : String.join(", ", parts);
    }

    private double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double R = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private static class Hospital {
        String name, address, phone, email, website;
        double latitude, longitude, distanceKm;
    }
}
