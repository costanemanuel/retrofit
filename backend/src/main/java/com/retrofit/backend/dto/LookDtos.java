package com.retrofit.backend.dto;

import com.retrofit.backend.dto.WardrobeDtos.WardrobeItemRequest;
import com.retrofit.backend.entity.WardrobeItem;

import java.util.List;

/** „Recreate this look”: o ținută dintr-o poză (Pinterest, Instagram…) refăcută din garderoba ta. */
public final class LookDtos {

    private LookDtos() {}

    /**
     * O piesă din poză și ce ai tu în loc. quality = MATCH (același tip, aceeași culoare) | CLOSE (doar unul dintre ele)
     * | MISSING (n-ai nimic potrivit). piece = gata de trimis la „Should I buy it?”.
     */
    public record LookPiece(WardrobeItemRequest piece, WardrobeItem match, String quality, String note) {}

    public record LookResult(List<LookPiece> pieces, int exact, int close, int missing, String summary) {}
}
