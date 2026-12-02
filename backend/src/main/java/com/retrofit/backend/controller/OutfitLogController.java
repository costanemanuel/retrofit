package com.retrofit.backend.controller;

import com.retrofit.backend.dto.WardrobeDtos.OutfitRequest;
import com.retrofit.backend.entity.OutfitLog;
import com.retrofit.backend.security.AuthenticatedUser;
import com.retrofit.backend.service.OutfitService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Jurnalul de ținute al userului logat. */
@RestController
@RequestMapping("/api/outfits")
public class OutfitLogController {

    private final OutfitService outfitService;

    public OutfitLogController(OutfitService outfitService) {
        this.outfitService = outfitService;
    }

    @GetMapping
    public List<OutfitLog> list(@AuthenticationPrincipal AuthenticatedUser me) {
        return outfitService.list(me.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OutfitLog create(@AuthenticationPrincipal AuthenticatedUser me, @Valid @RequestBody OutfitRequest request) {
        return outfitService.create(me.id(), request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable Long id) {
        outfitService.delete(me.id(), id);
    }
}
