package com.retrofit.backend.dto;

import com.retrofit.backend.dto.WardrobeDtos.WardrobeItemRequest;
import com.retrofit.backend.entity.WardrobeItem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.time.LocalDateTime;
import java.util.List;

/** "Should I buy it?" și Wishlist. */
public final class BuyCheckDtos {

    private BuyCheckDtos() {}

    /** Poza din magazin (base64) + prețul, opțional. */
    public record BuyCheckRequest(@NotBlank(message = "No photo received.") String data, String mimeType,
                                  @PositiveOrZero Double price) {}

    /** Re-analiză după ce userul corectează ce a recunoscut AI-ul (fără poză, fără scanare). */
    public record AnalyzeRequest(@NotNull @Valid WardrobeItemRequest piece, @PositiveOrZero Double price) {}

    /**
     * Rezultatul analizei. Cifrele (dubluri, potriviri, ținute, goluri, cost per wear, scor) sunt calculate
     * de cod din garderoba reală; AI-ul doar a recunoscut piesa și scrie "advice" pe baza acestor cifre.
     */
    public record BuyCheckResult(
            WardrobeItemRequest piece,
            int score,
            String verdict,              // BUY | THINK | SKIP
            String headline,
            String advice,
            List<String> reasons,
            List<WardrobeItem> similar,
            int matchCount,
            List<WardrobeItem> matches,
            int newOutfits,
            List<List<WardrobeItem>> exampleOutfits,
            List<String> gaps,
            List<RuleCheck> rules,       // verificarea regulilor din Rules of Fashion
            List<ColourOption> bestColours, // cele mai bune culori pentru piesa asta, în garderoba ta
            List<Alternative> alternatives, // alte tipuri, fiecare în culoarea lui cea mai bună
            List<String> suggestions,    // alte lucruri care lipsesc din garderobă
            Double price,
            Integer wearsPerYear,
            Double costPerWear
    ) {}

    /** O regulă verificată: status = PASS (respectă) | FAIL (încalcă) | TIP (sfat). */
    public record RuleCheck(String rule, String status, String text) {}

    /** O culoare "probată": scorul piesei dacă ar fi în culoarea asta. */
    public record ColourOption(String name, String hex, int score, int newOutfits, int duplicates) {}

    /** O alternativă mai bună: tipul, culoarea recomandată, scorul și de ce. */
    public record Alternative(String label, String colour, String hex, int score, int newOutfits, String why) {}

    /**
     * „Your next best buy”: o piesă pe care n-o ai și care ar adăuga cele mai multe ținute / ar umple cele mai mari goluri.
     * piece = gata de trimis la „Should I buy it?” (analiză fără poză).
     */
    public record NextBuy(WardrobeItemRequest piece, String label, String colour, String hex, int score, int newOutfits,
                          int matches, List<String> reasons) {}

    /** Salvarea în Wishlist: piesa (ca în formular), prețul, verdictul și poza. */
    public record WishlistRequest(@NotNull @Valid WardrobeItemRequest piece, @PositiveOrZero Double price,
                                  Integer score, String verdict, String photoData, String photoMimeType) {}

    public record WishlistResponse(Long id, String name, String category, String color, String fabric, String pattern,
                                   String fit, String season, String notes, Double price, Integer score, String verdict,
                                   boolean hasPhoto, LocalDateTime createdAt) {}
}
