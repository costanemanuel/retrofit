package com.retrofit.backend.service;

import com.retrofit.backend.dto.WardrobeDtos.WardrobeItemRequest;
import com.retrofit.backend.entity.OutfitLog;
import com.retrofit.backend.entity.WardrobeItem;
import com.retrofit.backend.exception.ApiException;
import com.retrofit.backend.repository.GarmentRepository;
import com.retrofit.backend.repository.OutfitLogRepository;
import com.retrofit.backend.repository.WardrobeItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** Garderoba unui utilizator. Fiecare metodă primește id-ul userului logat și lucrează doar pe piesele lui. */
@Service
public class WardrobeService {

    /** Limită de bun-simț ca un singur cont să nu umple baza de date. */
    private static final int MAX_ITEMS_PER_USER = 500;

    private final WardrobeItemRepository items;
    private final OutfitLogRepository outfits;
    private final GarmentRepository garments;
    private final UserService userService;

    public WardrobeService(WardrobeItemRepository items, OutfitLogRepository outfits,
                           GarmentRepository garments, UserService userService) {
        this.items = items;
        this.outfits = outfits;
        this.garments = garments;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public List<WardrobeItem> list(Long userId) {
        return items.findByUserIdOrderByIdDesc(userId);
    }

    @Transactional
    public WardrobeItem create(Long userId, WardrobeItemRequest req) {
        if (items.countByUserId(userId) >= MAX_ITEMS_PER_USER) {
            throw ApiException.badRequest("Your archive is full (" + MAX_ITEMS_PER_USER + " pieces).");
        }
        WardrobeItem item = new WardrobeItem();
        item.setUser(userService.getById(userId));
        item.setAddedAt(LocalDateTime.now());
        apply(item, req);
        return items.save(item);
    }

    @Transactional
    public WardrobeItem update(Long userId, Long itemId, WardrobeItemRequest req) {
        WardrobeItem item = getOwned(userId, itemId);
        apply(item, req);
        return items.save(item);
    }

    @Transactional
    public void delete(Long userId, Long itemId) {
        WardrobeItem item = getOwned(userId, itemId);
        // Scoatem piesa din ținutele în care apare, apoi o ștergem
        for (OutfitLog outfit : outfits.findByItemsId(itemId)) {
            outfit.getItems().removeIf(i -> i.getId().equals(itemId));
            outfits.save(outfit);
        }
        items.delete(item);
    }

    /** „In the laundry”: o piesă intră / iese de la spălat. */
    @Transactional
    public WardrobeItem setLaundry(Long userId, Long itemId, boolean inLaundry) {
        WardrobeItem item = getOwned(userId, itemId);
        item.setInLaundry(inLaundry);
        return items.save(item);
    }

    /** „All clean”: toate piesele ies de la spălat. Întoarce câte au fost. */
    @Transactional
    public int clearLaundry(Long userId) {
        int n = 0;
        for (WardrobeItem item : items.findByUserIdOrderByIdDesc(userId)) {
            if (item.getInLaundry()) {
                item.setInLaundry(false);
                items.save(item);
                n++;
            }
        }
        return n;
    }

    public WardrobeItem getOwned(Long userId, Long itemId) {
        return items.findByIdAndUserId(itemId, userId).orElseThrow(() -> ApiException.notFound("Piece"));
    }

    private void apply(WardrobeItem item, WardrobeItemRequest req) {
        item.setCustomName(req.customName().trim());
        item.setCategory(blankToNull(req.category()));
        item.setColor(blankToNull(req.color()));
        item.setFabric(blankToNull(req.fabric()));
        item.setPattern(blankToNull(req.pattern()));
        item.setFit(blankToNull(req.fit()));
        item.setSeason(blankToNull(req.season()));
        item.setNotes(blankToNull(req.notes()));
        // prețul: dacă formularul nu-l trimite (ex. aplicația veche), îl păstrăm pe cel existent
        if (req.price() != null) item.setPrice(req.price());
        item.setGarment(req.garmentId() == null ? null
                : garments.findById(req.garmentId()).orElseThrow(() -> ApiException.notFound("Catalog garment")));
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
