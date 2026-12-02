package com.retrofit.backend.service;

import com.retrofit.backend.dto.WardrobeDtos.CategoryCount;
import com.retrofit.backend.dto.WardrobeDtos.WornItem;
import com.retrofit.backend.entity.WardrobeItem;
import com.retrofit.backend.repository.OutfitLogRepository;
import com.retrofit.backend.repository.WardrobeItemRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Operații complexe pe garderobă: statistici din jurnalul de ținute și sugestii de asortare. */
@Service
public class WardrobeStatsService {

    private final WardrobeItemRepository items;
    private final OutfitLogRepository outfits;
    private final WardrobeService wardrobeService;

    public WardrobeStatsService(WardrobeItemRepository items, OutfitLogRepository outfits,
                                WardrobeService wardrobeService) {
        this.items = items;
        this.outfits = outfits;
        this.wardrobeService = wardrobeService;
    }

    /** Câte piese ai pe fiecare categorie. */
    @Transactional(readOnly = true)
    public List<CategoryCount> countByCategory(Long userId) {
        return items.countByCategory(userId).stream()
                .map(row -> new CategoryCount(row[0] != null ? (String) row[0] : "Uncategorized",
                        ((Number) row[1]).longValue()))
                .toList();
    }

    /** Cele mai purtate piese, după jurnalul de ținute. */
    @Transactional(readOnly = true)
    public List<WornItem> mostWorn(Long userId, int limit) {
        List<Object[]> rows = outfits.countWearsPerItem(userId, PageRequest.of(0, Math.max(1, Math.min(limit, 50))));
        List<Long> ids = rows.stream().map(r -> ((Number) r[0]).longValue()).toList();
        Map<Long, WardrobeItem> byId = items.findAllById(ids).stream()
                .collect(Collectors.toMap(WardrobeItem::getId, Function.identity()));

        List<WornItem> result = new ArrayList<>();
        for (Object[] row : rows) {
            WardrobeItem item = byId.get(((Number) row[0]).longValue());
            if (item != null) result.add(new WornItem(item, ((Number) row[1]).longValue()));
        }
        return result;
    }

    /** Piesele pe care nu le-ai purtat niciodată (candidați pentru audit / donat). */
    @Transactional(readOnly = true)
    public List<WardrobeItem> neverWorn(Long userId) {
        return items.findNeverWorn(userId);
    }

    /**
     * Ce se potrivește cu o piesă: piese din alte categorii care se poartă în același sezon
     * (de ex. pentru un pantalon de lână de iarnă: pulovere, paltoane, ghete de iarnă sau all-season).
     */
    @Transactional(readOnly = true)
    public List<WardrobeItem> matchesFor(Long userId, Long itemId) {
        WardrobeItem base = wardrobeService.getOwned(userId, itemId);
        String category = base.getCategory() != null ? base.getCategory() : "";
        Set<String> baseSeasons = seasons(base.getSeason());

        return items.findFromOtherCategories(userId, itemId, category).stream()
                .filter(candidate -> seasonsOverlap(baseSeasons, seasons(candidate.getSeason())))
                .toList();
    }

    /** "Autumn, Winter" -> {autumn, winter}; gol sau "All-Season" -> set gol (= orice sezon). */
    private static Set<String> seasons(String value) {
        if (value == null || value.isBlank() || value.trim().equalsIgnoreCase("All-Season")) return Set.of();
        return Arrays.stream(value.split(","))
                .map(s -> s.trim().toLowerCase())
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
    }

    private static boolean seasonsOverlap(Set<String> a, Set<String> b) {
        if (a.isEmpty() || b.isEmpty()) return true; // all-season se potrivește cu orice
        return a.stream().anyMatch(b::contains);
    }
}