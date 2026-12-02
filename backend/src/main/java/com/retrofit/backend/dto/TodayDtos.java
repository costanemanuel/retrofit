package com.retrofit.backend.dto;

import com.retrofit.backend.entity.WardrobeItem;

import java.time.LocalDate;
import java.util.List;

/** "Today" (ținuta zilei) și vremea. */
public final class TodayDtos {

    private TodayDtos() {}

    /** O zi de vreme, cum o trimitem site-ului. estimate = vremea tipică (anul trecut), nu prognoză. */
    public record WeatherView(LocalDate date, double tempMin, double tempMax, int precipitation, String summary,
                              int code, boolean estimate) {}

    public record PlaceView(String name, String country, double lat, double lon) {}

    /**
     * Ținuta zilei. items = piesele în ordinea în care le îmbraci (strat, top, jos, încălțăminte), goală dacă
     * nu se poate face nicio ținută (atunci message spune ce lipsește). option / options = a câta variantă e
     * ("Another one" trece la următoarea).
     */
    public record TodayResult(WeatherView weather, String climate, List<WardrobeItem> items, List<String> reasons,
                              String message, int option, int options, boolean wornToday, int inLaundry) {}
}
