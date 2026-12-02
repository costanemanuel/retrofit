package com.retrofit.backend.service;

import com.retrofit.backend.dto.TodayDtos.TodayResult;
import com.retrofit.backend.dto.TodayDtos.WeatherView;
import com.retrofit.backend.entity.OutfitLog;
import com.retrofit.backend.entity.User;
import com.retrofit.backend.entity.WardrobeItem;
import com.retrofit.backend.repository.OutfitLogRepository;
import com.retrofit.backend.repository.UserRepository;
import com.retrofit.backend.service.BuyCheckService.Piece;
import com.retrofit.backend.service.OutfitPlanner.Climate;
import com.retrofit.backend.service.OutfitPlanner.Outfit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * "Today": ținuta zilei din garderoba ta, după vremea de azi și după ce ai purtat în ultimele zile.
 *  - vremea: Open-Meteo, pentru locul tău
 *  - nu repetă ce ai purtat ieri / alaltăieri; scoate în față piesele uitate (purtate demult sau niciodată)
 *  - aceleași reguli de potrivire ca la "Should I buy it?" (culori, anotimp, un singur model, max 3 culori)
 *  - "Another one" = următoarea variantă din listă; "I wore this" = se salvează în Outfit Journal
 */
@Service
public class TodayService {

    private static final int OPTIONS = 12;

    private final WeatherService weather;
    private final WardrobeService wardrobe;
    private final OutfitLogRepository logs;
    private final UserRepository users;

    public TodayService(WeatherService weather, WardrobeService wardrobe, OutfitLogRepository logs, UserRepository users) {
        this.weather = weather;
        this.wardrobe = wardrobe;
        this.logs = logs;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public TodayResult suggest(Long userId, double lat, double lon, int option, WeatherService.Day fromBrowser) {
        WeatherService.Day day = fromBrowser != null ? fromBrowser : weather.today(lat, lon);
        LocalDate today = LocalDate.now();
        Climate climate = OutfitPlanner.climate(day.feel());
        String season = OutfitPlanner.season(climate, today);

        Map<WardrobeItem, Piece> pieces = pieces(userId);
        // piesele de la spălat nu intră în ținute
        int inLaundry = (int) pieces.keySet().stream().filter(WardrobeItem::getInLaundry).count();
        pieces.keySet().removeIf(WardrobeItem::getInLaundry);
        Map<Long, LocalDate> lastWorn = lastWorn(userId);
        boolean wornToday = lastWorn.containsValue(today);
        String style = users.findById(userId).map(User::getPreferredStyle).orElse(null);

        List<Outfit> outfits = OutfitPlanner.best(pieces, climate, season, day.rainy(), style,
                item -> freshness(daysSince(lastWorn, item, today)), OPTIONS);

        WeatherView view = new WeatherView(day.date(), day.tempMin(), day.tempMax(), day.precipitation(), day.summary(),
                day.code(), false);
        if (outfits.isEmpty()) {
            return new TodayResult(view, climate.label, List.of(), List.of(),
                    OutfitPlanner.missing(pieces, climate, season, day.rainy()), 0, 0, wornToday, inLaundry);
        }

        int index = Math.floorMod(option, outfits.size());
        Outfit o = outfits.get(index);
        return new TodayResult(view, climate.label, o.items(), reasons(o, pieces, lastWorn, today, climate, day),
                null, index, outfits.size(), wornToday, inLaundry);
    }

    /** De ce ținuta asta: vremea, piesele uitate, culorile. */
    private static List<String> reasons(Outfit o, Map<WardrobeItem, Piece> pieces, Map<Long, LocalDate> lastWorn,
                                        LocalDate today, Climate climate, WeatherService.Day day) {
        List<String> out = new ArrayList<>();
        String advice = OutfitPlanner.climateText(climate, day.rainy()).substring(climate.label.length() + 2);
        out.add(String.format(Locale.ROOT, "%s today (%d° to %d°C). %s", climate.label, Math.round(day.tempMin()), Math.round(day.tempMax()),
                Character.toUpperCase(advice.charAt(0)) + advice.substring(1)));
        if (climate == Climate.COLD && o.layer() == null) out.add("You have no winter coat yet — worth adding one.");
        o.items().stream()
                .filter(i -> daysSince(lastWorn, i, today) >= 14)
                .sorted(Comparator.comparingLong((WardrobeItem i) -> daysSince(lastWorn, i, today)).reversed())
                .limit(2)
                .forEach(i -> {
                    long d = daysSince(lastWorn, i, today);
                    out.add(lastWorn.containsKey(i.getId())
                            ? "You haven't worn the " + i.getEffectiveName() + " in " + d + " days."
                            : "You've never logged the " + i.getEffectiveName() + " — time to wear it.");
                });
        List<String> colours = o.items().stream().map(i -> pieces.get(i).family()).distinct().toList();
        if (colours.size() <= 3) out.add("Colours: " + String.join(", ", colours) + " — three, no more.");
        return out;
    }

    /** Puncte după cât timp a trecut de la ultima purtare: ieri = minus mult, demult / niciodată = plus. */
    private static double freshness(long days) {
        if (days <= 1) return -12;
        if (days <= 3) return -6;
        if (days <= 7) return -2;
        return Math.min(4, days / 10.0);
    }

    private static long daysSince(Map<Long, LocalDate> lastWorn, WardrobeItem item, LocalDate today) {
        LocalDate d = lastWorn.get(item.getId());
        return d == null ? 60 : ChronoUnit.DAYS.between(d, today);
    }

    Map<WardrobeItem, Piece> pieces(Long userId) {
        Map<WardrobeItem, Piece> pieces = new LinkedHashMap<>();
        for (WardrobeItem item : wardrobe.list(userId)) {
            pieces.put(item, Piece.of(item.getEffectiveName(), item.getEffectiveCategory(), item.getEffectiveColor(),
                    item.getEffectiveFabric(), item.getEffectivePattern(), item.getFit(), item.getSeason()));
        }
        return pieces;
    }

    /** Ultima zi în care a fost purtată fiecare piesă (din Outfit Journal). */
    Map<Long, LocalDate> lastWorn(Long userId) {
        Map<Long, LocalDate> out = new HashMap<>();
        for (OutfitLog log : logs.findByUserId(userId)) {
            LocalDate d = log.getWornDate() != null ? log.getWornDate()
                    : log.getCreatedAt() != null ? log.getCreatedAt().toLocalDate() : null;
            if (d == null) continue;
            for (WardrobeItem i : log.getItems()) out.merge(i.getId(), d, (a, b) -> a.isAfter(b) ? a : b);
        }
        return out;
    }
}
