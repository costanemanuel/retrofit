package com.retrofit.backend.controller;

import com.retrofit.backend.dto.TodayDtos.PlaceView;
import com.retrofit.backend.dto.TodayDtos.TodayResult;
import com.retrofit.backend.security.AuthenticatedUser;
import com.retrofit.backend.service.TodayService;
import com.retrofit.backend.service.WeatherService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** "Today" (ținuta zilei) + căutarea unui oraș pentru vreme. */
@RestController
public class TodayController {

    private final TodayService today;
    private final WeatherService weather;

    public TodayController(TodayService today, WeatherService weather) {
        this.today = today;
        this.weather = weather;
    }

    /** Ținuta zilei pentru locul dat. option = a câta variantă ("Another one" crește numărul). */
    @GetMapping("/api/today")
    public TodayResult today(@AuthenticationPrincipal AuthenticatedUser me, @RequestParam double lat,
                             @RequestParam double lon, @RequestParam(defaultValue = "0") int option,
                             @RequestParam(required = false) Double tmin, @RequestParam(required = false) Double tmax,
                             @RequestParam(required = false) Integer rain, @RequestParam(required = false) Integer code) {
        // vremea vine de obicei din browser (Open-Meteo limitează cererile pe IP, iar serverul gratuit împarte IP-ul)
        WeatherService.Day weather = tmin != null && tmax != null
                ? WeatherService.Day.of(tmin, tmax, rain == null ? 0 : rain, code == null ? 0 : code)
                : null;
        return today.suggest(me.id(), lat, lon, option, weather);
    }

    /** Numele unui oraș → coordonatele lui (pentru "Change city"). */
    @GetMapping("/api/weather/place")
    public PlaceView place(@RequestParam String name) {
        WeatherService.Place p = weather.geocode(name);
        return new PlaceView(p.name(), p.country(), p.lat(), p.lon());
    }
}
