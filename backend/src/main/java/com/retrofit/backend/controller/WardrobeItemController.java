package com.retrofit.backend.controller;

import com.retrofit.backend.dto.WardrobeDtos.WardrobeItemRequest;
import com.retrofit.backend.entity.WardrobeItem;
import com.retrofit.backend.security.AuthenticatedUser;
import com.retrofit.backend.service.WardrobeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.concurrent.TimeUnit;

import com.retrofit.backend.dto.WardrobeDtos.PhotoUpload;
import com.retrofit.backend.entity.WardrobePhoto;
import com.retrofit.backend.service.WardrobePhotoService;
import com.retrofit.backend.dto.WardrobeDtos.ScanResult;
import com.retrofit.backend.service.GarmentScanService;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import com.retrofit.backend.dto.WardrobeDtos.CategoryCount;
import com.retrofit.backend.dto.WardrobeDtos.WornItem;
import com.retrofit.backend.service.WardrobeStatsService;

/** Garderoba userului logat. Id-ul userului vine din token, nu din URL. */
@RestController
@RequestMapping("/api/wardrobe")
public class WardrobeItemController {

    private final WardrobeService wardrobeService;
    private final WardrobeStatsService statsService;
    private final WardrobePhotoService photoService;
    private final GarmentScanService scanService;

    public WardrobeItemController(WardrobeService wardrobeService, WardrobeStatsService statsService,
                                  WardrobePhotoService photoService, GarmentScanService scanService) {
        this.wardrobeService = wardrobeService;
        this.statsService = statsService;
        this.photoService = photoService;
        this.scanService = scanService;
    }

    /** "Scan a piece": AI-ul recunoaște haina din poză și întoarce câmpurile formularului (nu salvează nimic). */
    @PostMapping("/scan")
    public ScanResult scan(@AuthenticationPrincipal AuthenticatedUser me, @Valid @RequestBody PhotoUpload request) {
        return scanService.scan(me.id(), request.data());
    }

    @GetMapping
    public List<WardrobeItem> list(@AuthenticationPrincipal AuthenticatedUser me) {
        return wardrobeService.list(me.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WardrobeItem create(@AuthenticationPrincipal AuthenticatedUser me,
                               @Valid @RequestBody WardrobeItemRequest request) {
        return wardrobeService.create(me.id(), request);
    }

    @PutMapping("/{id}")
    public WardrobeItem update(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable Long id,
                               @Valid @RequestBody WardrobeItemRequest request) {
        return wardrobeService.update(me.id(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable Long id) {
        wardrobeService.delete(me.id(), id);
    }
    // --- „In the laundry” ---

    /** Body: {"inLaundry": true | false}. Răspunde cu piesa actualizată. */
    @PutMapping("/{id}/laundry")
    public WardrobeItem laundry(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable Long id,
                                @RequestBody java.util.Map<String, Boolean> body) {
        return wardrobeService.setLaundry(me.id(), id, Boolean.TRUE.equals(body.get("inLaundry")));
    }

    /** „All clean”: scoate toate piesele de la spălat. */
    @PostMapping("/laundry/clear")
    public java.util.Map<String, Integer> clearLaundry(@AuthenticationPrincipal AuthenticatedUser me) {
        return java.util.Map.of("cleared", wardrobeService.clearLaundry(me.id()));
    }

    // --- Poza reală a piesei ---

    /** Încarcă / înlocuiește poza. Răspunde cu piesa actualizată (cu photoVersion nou). */
    @PutMapping("/{id}/photo")
    public WardrobeItem uploadPhoto(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable Long id,
                                    @Valid @RequestBody PhotoUpload request) {
        return photoService.upload(me.id(), id, request.data());
    }

    /** Poza ca imagine JPEG. Poate sta în cache oricât: la o poză nouă se schimbă ?v= din URL. */
    @GetMapping("/{id}/photo")
    public ResponseEntity<byte[]> photo(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable Long id) {
        WardrobePhoto photo = photoService.get(me.id(), id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.getContentType()))
                .cacheControl(CacheControl.maxAge(365, TimeUnit.DAYS).cachePrivate())
                .body(photo.getData());
    }

    @DeleteMapping("/{id}/photo")
    public WardrobeItem removePhoto(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable Long id) {
        return photoService.remove(me.id(), id);
    }

    // --- Operații complexe (custom queries) ---

    @GetMapping("/stats/categories")
    public List<CategoryCount> countByCategory(@AuthenticationPrincipal AuthenticatedUser me) {
        return statsService.countByCategory(me.id());
    }

    @GetMapping("/stats/most-worn")
    public List<WornItem> mostWorn(@AuthenticationPrincipal AuthenticatedUser me,
                                   @RequestParam(defaultValue = "5") int limit) {
        return statsService.mostWorn(me.id(), limit);
    }

    @GetMapping("/stats/never-worn")
    public List<WardrobeItem> neverWorn(@AuthenticationPrincipal AuthenticatedUser me) {
        return statsService.neverWorn(me.id());
    }

    @GetMapping("/{id}/matches")
    public List<WardrobeItem> matches(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable Long id) {
        return statsService.matchesFor(me.id(), id);
    }
}
