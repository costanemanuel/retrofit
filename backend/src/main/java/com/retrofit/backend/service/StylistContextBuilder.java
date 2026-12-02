package com.retrofit.backend.service;

import com.retrofit.backend.entity.OutfitLog;
import com.retrofit.backend.entity.User;
import com.retrofit.backend.entity.WardrobeItem;
import com.retrofit.backend.repository.OutfitLogRepository;
import com.retrofit.backend.repository.WardrobeItemRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Strânge tot ce trebuie să știe AI-ul despre user: profilul, data și anotimpul,
 * garderoba (cu de câte ori și când a fost purtată fiecare piesă) și ultimele ținute din jurnal.
 * E o clasă separată ca citirile din baza de date să ruleze într-o tranzacție (piesele ținutelor se încarcă leneș).
 */
@Component
public class StylistContextBuilder {

    private static final ZoneId ZONE = ZoneId.of("Europe/Bucharest");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);
    private static final int RECENT_OUTFITS = 8;

    public record Context(String profile, String wardrobe, String journal) {}

    private final WardrobeItemRepository items;
    private final OutfitLogRepository outfits;
    private final UserService userService;

    public StylistContextBuilder(WardrobeItemRepository items, OutfitLogRepository outfits, UserService userService) {
        this.items = items;
        this.outfits = outfits;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public Context build(Long userId) {
        User user = userService.getById(userId);
        LocalDate today = LocalDate.now(ZONE);
        List<WardrobeItem> wardrobe = items.findByUserIdOrderByIdDesc(userId);
        List<OutfitLog> logs = outfits.findByUserIdOrderByWornDateDescCreatedAtDesc(userId);

        // De câte ori și când a fost purtată ultima dată fiecare piesă
        Map<Long, Integer> wearCount = new HashMap<>();
        Map<Long, LocalDate> lastWorn = new HashMap<>();
        for (OutfitLog log : logs) {
            for (WardrobeItem item : log.getItems()) {
                wearCount.merge(item.getId(), 1, Integer::sum);
                if (log.getWornDate() != null) lastWorn.merge(item.getId(), log.getWornDate(), (a, b) -> a.isAfter(b) ? a : b);
            }
        }

        return new Context(
                profile(user, today, wardrobe.size(), logs.size()),
                wardrobe(wardrobe, wearCount, lastWorn, today),
                journal(logs, today));
    }

    private String profile(User user, LocalDate today, int pieces, int outfitsLogged) {
        return "USER PROFILE:\n"
                + "- Name: " + user.getUsername() + "\n"
                + "- Today: " + today.format(DATE) + " (" + today.getDayOfWeek().toString().toLowerCase() + ")\n"
                + "- Current season (Romania, northern hemisphere): " + season(today) + "\n"
                + "- Pieces in wardrobe: " + pieces + "; outfits logged in the journal: " + outfitsLogged
                + (user.getPreferredStyle() != null ? "\n- Preferred style (chosen by the user): " + user.getPreferredStyle() : "")
                + (user.getUsualOccasions() != null ? "\n- Usual occasions (chosen by the user): " + user.getUsualOccasions() : "");
    }

    private String wardrobe(List<WardrobeItem> wardrobe, Map<Long, Integer> wearCount,
                            Map<Long, LocalDate> lastWorn, LocalDate today) {
        if (wardrobe.isEmpty()) {
            return "USER'S WARDROBE: EMPTY. No pieces are saved in My Wardrobe yet.";
        }
        String list = wardrobe.stream().map(item -> {
            int worn = wearCount.getOrDefault(item.getId(), 0);
            LocalDate last = lastWorn.get(item.getId());
            String usage = worn == 0 ? "never worn (not in any logged outfit)"
                    : "worn " + worn + "x, last on " + last.format(DATE)
                      + " (" + ChronoUnit.DAYS.between(last, today) + " days ago)";
            return String.format("- [%s] %s | Color(s): %s | Fabric: %s | Pattern: %s | Cut: %s | Season(s): %s | %s%s",
                    item.getEffectiveCategory(),
                    item.getEffectiveName(),
                    item.getEffectiveColor(),
                    item.getEffectiveFabric(),
                    item.getEffectivePattern(),
                    item.getFit() != null ? item.getFit() : "Regular",
                    item.getSeason() != null ? item.getSeason() : "All-Season",
                    usage,
                    ((item.getNotes() != null && !item.getNotes().isBlank()) ? " | Notes: " + item.getNotes() : "")
                            + (item.getInLaundry() ? " | IN THE LAUNDRY TODAY (do not suggest it)" : ""));
        }).collect(Collectors.joining("\n"));
        return "USER'S WARDROBE (" + wardrobe.size() + " pieces):\n" + list;
    }

    private String journal(List<OutfitLog> logs, LocalDate today) {
        if (logs.isEmpty()) return "OUTFIT JOURNAL: no outfits logged yet.";
        String list = logs.stream().limit(RECENT_OUTFITS).map(log -> {
            String pieces = log.getItems().stream().map(WardrobeItem::getEffectiveName).collect(Collectors.joining(", "));
            String when = log.getWornDate() != null ? log.getWornDate().format(DATE) : "unknown date";
            return "- " + when + " | " + nullToDash(log.getOccasion()) + " | \"" + nullToDash(log.getTitle()) + "\": " + pieces;
        }).collect(Collectors.joining("\n"));
        return "OUTFIT JOURNAL (most recent " + Math.min(logs.size(), RECENT_OUTFITS) + " of " + logs.size() + "):\n" + list;
    }

    static String season(LocalDate date) {
        return switch (date.getMonth()) {
            case DECEMBER, JANUARY, FEBRUARY -> "Winter";
            case MARCH, APRIL, MAY -> "Spring";
            case JUNE, JULY, AUGUST -> "Summer";
            default -> "Autumn";
        };
    }

    private static String nullToDash(String s) {
        return s == null || s.isBlank() ? "-" : s;
    }
}
