package com.retrofit.backend.service;

import com.retrofit.backend.dto.WardrobeDtos.OutfitRequest;
import com.retrofit.backend.entity.OutfitLog;
import com.retrofit.backend.entity.WardrobeItem;
import com.retrofit.backend.exception.ApiException;
import com.retrofit.backend.repository.OutfitLogRepository;
import com.retrofit.backend.repository.WardrobeItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/** Jurnalul de ținute ("ce am purtat și când"). */
@Service
public class OutfitService {

    private final OutfitLogRepository outfits;
    private final WardrobeItemRepository items;
    private final UserService userService;

    public OutfitService(OutfitLogRepository outfits, WardrobeItemRepository items, UserService userService) {
        this.outfits = outfits;
        this.items = items;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public List<OutfitLog> list(Long userId) {
        List<OutfitLog> logs = outfits.findByUserIdOrderByWornDateDescCreatedAtDesc(userId);
        logs.forEach(l -> l.getItems().size()); // încărcăm piesele cât tranzacția e încă deschisă
        return logs;
    }

    @Transactional
    public OutfitLog create(Long userId, OutfitRequest req) {
        List<Long> ids = new ArrayList<>(new LinkedHashSet<>(req.itemIds())); // fără duplicate
        List<WardrobeItem> selected = items.findByIdInAndUserId(ids, userId);
        if (selected.size() != ids.size()) {
            throw ApiException.badRequest("Some selected pieces are no longer in your archive. Refresh and try again.");
        }

        OutfitLog log = new OutfitLog();
        log.setUser(userService.getById(userId));
        log.setTitle(hasText(req.title()) ? req.title().trim() : "Sartorial Ensemble");
        log.setOccasion(hasText(req.occasion()) ? req.occasion().trim() : "Everyday");
        log.setWornDate(req.wornDate() != null ? req.wornDate() : LocalDate.now());
        log.setCreatedAt(LocalDateTime.now());
        log.setNotes(hasText(req.notes()) ? req.notes().trim() : null);
        log.setItems(new ArrayList<>(selected));
        return outfits.save(log);
    }

    @Transactional
    public void delete(Long userId, Long outfitId) {
        OutfitLog log = outfits.findByIdAndUserId(outfitId, userId)
                .orElseThrow(() -> ApiException.notFound("Outfit"));
        outfits.delete(log);
    }

    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }
}
