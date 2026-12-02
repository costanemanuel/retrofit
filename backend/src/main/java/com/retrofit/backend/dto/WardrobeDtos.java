package com.retrofit.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;
import com.retrofit.backend.entity.WardrobeItem;

public final class WardrobeDtos {

    private WardrobeDtos() {}

    /** Ce trimite formularul "Add / Edit piece". */
    public record WardrobeItemRequest(
            @NotBlank(message = "Give the piece a name.")
            @Size(max = 120, message = "The name is too long.")
            String customName,
            @Size(max = 60) String category,
            @Size(max = 255) String color,
            @Size(max = 120) String fabric,
            @Size(max = 60) String pattern,
            @Size(max = 80) String fit,
            @Size(max = 80) String season,
            @Size(max = 2000, message = "Notes can have at most 2000 characters.") String notes,
            Long garmentId,
            @PositiveOrZero(message = "The price can't be negative.") Double price
    ) {}

    /** Poza reală a unei piese, trimisă ca text base64 (la fel ca pozele trimise AI-ului). */
    public record PhotoUpload(@NotBlank(message = "No photo received.") String data, String mimeType) {}

    /** Ce a recunoscut AI-ul într-o poză: valori deja validate față de listele din formular. */
    public record ScanResult(String name, String category, List<String> colors, String fabric, String pattern,
                             String fit, List<String> seasons, String notes) {}

    /**
     * O piesă găsită de „Add several at once” într-o poză cu mai multe haine.
     * box = unde e piesa în poză: [sus, stânga, jos, dreapta], de la 0 la 1000 (null dacă AI-ul nu știe);
     * aplicația o folosește ca să decupeze poza fiecărei piese.
     */
    public record QuickPiece(String name, String category, String color, String fabric, String pattern,
                             String fit, String season, List<Integer> box) {}

    /** Ce trimite jurnalul de ținute când salvezi o ținută. */
    public record OutfitRequest(
            @Size(max = 120) String title,
            @Size(max = 80) String occasion,
            LocalDate wornDate,
            @Size(max = 2000) String notes,
            @NotEmpty(message = "Select at least one piece for the outfit.") List<Long> itemIds
    ) {}
    /* Statistici */
    public record CategoryCount(String category, long count) {}
    public record WornItem(WardrobeItem item, long timesWorn) {}
}
