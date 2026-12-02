package com.retrofit.backend.controller;

import com.retrofit.backend.dto.WardrobeDtos.PhotoUpload;
import com.retrofit.backend.dto.WardrobeDtos.QuickPiece;
import com.retrofit.backend.security.AuthenticatedUser;
import com.retrofit.backend.service.QuickScanService;
import com.retrofit.backend.service.SampleWardrobeService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Pornirea rapidă, ca nimeni să nu renunțe pentru că trebuie să-și fotografieze toată garderoba:
 *  - POST   /api/wardrobe/sample     → adaugă garderoba demo (piese marcate SAMPLE)
 *  - DELETE /api/wardrobe/sample     → șterge toate piesele demo (piesele tale rămân)
 *  - POST   /api/wardrobe/scan-many  → mai multe haine dintr-o singură poză (nu salvează nimic)
 */
@RestController
@RequestMapping("/api/wardrobe")
public class WardrobeQuickStartController {

    private final SampleWardrobeService samples;
    private final QuickScanService quickScan;

    public WardrobeQuickStartController(SampleWardrobeService samples, QuickScanService quickScan) {
        this.samples = samples;
        this.quickScan = quickScan;
    }

    @PostMapping("/sample")
    public Map<String, Integer> addSample(@AuthenticationPrincipal AuthenticatedUser me) {
        return Map.of("added", samples.add(me.id()));
    }

    @DeleteMapping("/sample")
    public Map<String, Integer> removeSample(@AuthenticationPrincipal AuthenticatedUser me) {
        return Map.of("removed", samples.remove(me.id()));
    }

    @PostMapping("/scan-many")
    public List<QuickPiece> scanMany(@AuthenticationPrincipal AuthenticatedUser me, @Valid @RequestBody PhotoUpload request) {
        return quickScan.scan(me.id(), request.data());
    }
}
