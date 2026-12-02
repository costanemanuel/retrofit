package com.retrofit.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.retrofit.backend.exception.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Vremea, de la Open-Meteo (gratuit, fără cheie API): https://open-meteo.com
 *  - forecast: prognoza pe zile (până la 16 zile în viitor)
 *  - archive: vremea reală din trecut — pentru o călătorie mai departe de 16 zile folosim aceleași date de anul trecut,
 *    ca estimare ("vremea tipică")
 *  - geocoding: numele unui oraș → coordonate
 * Răspunsurile se păstrează 30 de minute în memorie (cache), ca să nu întrebăm de zeci de ori același lucru.
 */
@Service
public class WeatherService {

    private static final Logger log = LoggerFactory.getLogger(WeatherService.class);
    private static final String FORECAST = "https://api.open-meteo.com/v1/forecast";
    private static final String ARCHIVE = "https://archive-api.open-meteo.com/v1/archive";
    private static final String GEOCODE = "https://geocoding-api.open-meteo.com/v1/search";
    private static final String DAILY = "temperature_2m_max,temperature_2m_min,precipitation_probability_max,precipitation_sum,weather_code";
    private static final long CACHE_MS = 30 * 60 * 1000L;

    /** O zi de vreme. precipitation = șansa de ploaie în % (la estimări: 80 dacă a plouat în ziua aceea anul trecut). */
    public record Day(LocalDate date, double tempMin, double tempMax, int precipitation, int code, String summary,
                      boolean estimate) {
        /** Temperatura "de purtat": mai aproape de maxima zilei, dar ținând cont și de dimineața rece. */
        public double feel() { return tempMin * 0.4 + tempMax * 0.6; }
        public boolean rainy() { return precipitation >= 50; }

        /** Vremea de azi primită din browser. */
        public static Day of(double tempMin, double tempMax, int precipitation, int code) {
            return new Day(LocalDate.now(), tempMin, tempMax, Math.max(0, Math.min(100, precipitation)), code, WeatherService.summary(code), false);
        }
    }

    public record Place(String name, String country, double lat, double lon) {}

    private record Cached(Object value, long at) {}

    private final RestTemplate http;
    private final ObjectMapper mapper = new ObjectMapper();
    private final Map<String, Cached> cache = new ConcurrentHashMap<>();

    public WeatherService(RestTemplate http) {
        this.http = http;
    }

    /** Vremea de azi într-un loc. */
    public Day today(double lat, double lon) {
        List<Day> days = days(lat, lon, LocalDate.now(), LocalDate.now());
        if (days.isEmpty()) throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Could not get the weather right now.");
        return days.get(0);
    }

    /**
     * Vremea pe un interval. Zilele din următoarele 16 vin din prognoză; cele mai îndepărtate sunt estimate
     * din aceleași date de anul trecut (estimate = true).
     */
    public List<Day> days(double lat, double lon, LocalDate from, LocalDate to) {
        List<Day> out = new ArrayList<>();
        LocalDate lastForecast = LocalDate.now().plusDays(15);
        if (!from.isAfter(lastForecast)) {
            LocalDate end = to.isAfter(lastForecast) ? lastForecast : to;
            out.addAll(fetch(FORECAST, lat, lon, from, end, false));
        }
        if (to.isAfter(lastForecast)) {
            LocalDate start = from.isAfter(lastForecast) ? from : lastForecast.plusDays(1);
            for (Day d : fetch(ARCHIVE, lat, lon, start.minusYears(1), to.minusYears(1), true)) {
                out.add(new Day(d.date().plusYears(1), d.tempMin(), d.tempMax(), d.precipitation(), d.code(), d.summary(), true));
            }
        }
        return out;
    }

    /** Numele unui oraș → locul cel mai probabil (sau excepție dacă nu există). */
    public Place geocode(String name) {
        String key = "geo:" + name.trim().toLowerCase(Locale.ROOT);
        Object hit = fromCache(key);
        if (hit instanceof Place p) return p;
        URI uri = UriComponentsBuilder.fromUriString(GEOCODE)
                .queryParam("name", name.trim()).queryParam("count", 1).queryParam("language", "en")
                .build().encode().toUri();
        try {
            JsonNode first = mapper.readTree(http.getForObject(uri, String.class)).path("results").path(0);
            if (first.isMissingNode()) throw new ApiException(HttpStatus.NOT_FOUND, "We couldn't find “" + name.trim() + "”.");
            Place p = new Place(first.path("name").asText(), first.path("country").asText(""),
                    first.path("latitude").asDouble(), first.path("longitude").asDouble());
            cache.put(key, new Cached(p, System.currentTimeMillis()));
            return p;
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Geocoding failed: {}", e.getMessage());
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Could not look up that place right now.");
        }
    }

    @SuppressWarnings("unchecked")
    private List<Day> fetch(String base, double lat, double lon, LocalDate from, LocalDate to, boolean archive) {
        String key = base + ":" + Math.round(lat * 100) + ":" + Math.round(lon * 100) + ":" + from + ":" + to;
        Object hit = fromCache(key);
        if (hit != null) return (List<Day>) hit;

        UriComponentsBuilder b = UriComponentsBuilder.fromUriString(base)
                .queryParam("latitude", lat).queryParam("longitude", lon)
                .queryParam("daily", archive ? "temperature_2m_max,temperature_2m_min,precipitation_sum,weather_code" : DAILY)
                .queryParam("timezone", "auto")
                .queryParam("start_date", from).queryParam("end_date", to);
        try {
            JsonNode daily = mapper.readTree(http.getForObject(b.build().toUri(), String.class)).path("daily");
            List<Day> out = new ArrayList<>();
            for (int i = 0; i < daily.path("time").size(); i++) {
                int code = daily.path("weather_code").path(i).asInt(0);
                int rain = archive
                        ? (daily.path("precipitation_sum").path(i).asDouble(0) >= 1 ? 80 : 10)
                        : daily.path("precipitation_probability_max").path(i).asInt(0);
                out.add(new Day(LocalDate.parse(daily.path("time").path(i).asText()),
                        daily.path("temperature_2m_min").path(i).asDouble(), daily.path("temperature_2m_max").path(i).asDouble(),
                        rain, code, summary(code), archive));
            }
            cache.put(key, new Cached(out, System.currentTimeMillis()));
            return out;
        } catch (Exception e) {
            log.warn("Weather request failed ({}): {}", base, e.getMessage());
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Could not get the weather right now.");
        }
    }

    private Object fromCache(String key) {
        Cached c = cache.get(key);
        return c != null && System.currentTimeMillis() - c.at() < CACHE_MS ? c.value() : null;
    }

    /** Codurile meteo WMO → cuvinte. */
    static String summary(int code) {
        if (code == 0) return "Clear";
        if (code <= 3) return "Partly cloudy";
        if (code <= 48) return "Fog";
        if (code <= 57) return "Drizzle";
        if (code <= 67) return "Rain";
        if (code <= 77) return "Snow";
        if (code <= 82) return "Showers";
        if (code <= 86) return "Snow showers";
        return "Thunderstorm";
    }
}
