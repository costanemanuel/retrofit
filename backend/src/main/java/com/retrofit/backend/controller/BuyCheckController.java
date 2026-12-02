package com.retrofit.backend.controller;

import com.retrofit.backend.dto.BuyCheckDtos.*;
import com.retrofit.backend.entity.WardrobeItem;
import com.retrofit.backend.security.AuthenticatedUser;
import com.retrofit.backend.service.BuyCheckService;
import com.retrofit.backend.service.WishlistService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.concurrent.TimeUnit;

/** "Should I buy it?" + Wishlist. */
@RestController
public class BuyCheckController {

    private final BuyCheckService buyCheck;
    private final WishlistService wishlist;

    public BuyCheckController(BuyCheckService buyCheck, WishlistService wishlist) {
        this.buyCheck = buyCheck;
        this.wishlist = wishlist;
    }

    /** Poza din magazin → AI recunoaște piesa → analiza față de garderoba ta. */
    @PostMapping("/api/buy-check")
    public BuyCheckResult check(@AuthenticationPrincipal AuthenticatedUser me, @Valid @RequestBody BuyCheckRequest request) {
        return buyCheck.scanAndAnalyze(me.id(), request.data(), request.price());
    }

    /** Analiză din nou, după ce ai corectat ce a recunoscut AI-ul (fără poză). */
    @PostMapping("/api/buy-check/analyze")
    public BuyCheckResult analyze(@AuthenticationPrincipal AuthenticatedUser me, @Valid @RequestBody AnalyzeRequest request) {
        return buyCheck.analyze(me.id(), request.piece(), request.price());
    }

    /** „Your next best buy”: piesele care ar aduce cele mai multe ținute noi în garderoba ta. */
    @GetMapping("/api/buy-check/next-best")
    public List<NextBuy> nextBest(@AuthenticationPrincipal AuthenticatedUser me) {
        return buyCheck.nextBestBuys(me.id());
    }

    // --- Wishlist ---

    @GetMapping("/api/wishlist")
    public List<WishlistResponse> list(@AuthenticationPrincipal AuthenticatedUser me) {
        return wishlist.list(me.id());
    }

    @PostMapping("/api/wishlist")
    @ResponseStatus(HttpStatus.CREATED)
    public WishlistResponse add(@AuthenticationPrincipal AuthenticatedUser me, @Valid @RequestBody WishlistRequest request) {
        return wishlist.add(me.id(), request);
    }

    @GetMapping("/api/wishlist/{id}/photo")
    public ResponseEntity<byte[]> photo(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable Long id) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .cacheControl(CacheControl.maxAge(365, TimeUnit.DAYS).cachePrivate())
                .body(wishlist.photo(me.id(), id));
    }

    @DeleteMapping("/api/wishlist/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable Long id) {
        wishlist.remove(me.id(), id);
    }

    /** "I bought it": mută piesa din Wishlist în garderobă. */
    @PostMapping("/api/wishlist/{id}/bought")
    public WardrobeItem bought(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable Long id) {
        return wishlist.bought(me.id(), id);
    }
}
