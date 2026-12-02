package com.retrofit.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.retrofit.backend.dto.LookDtos.LookPiece;
import com.retrofit.backend.dto.LookDtos.LookResult;
import com.retrofit.backend.dto.WardrobeDtos.WardrobeItemRequest;
import com.retrofit.backend.entity.WardrobeItem;
import com.retrofit.backend.exception.ApiException;
import com.retrofit.backend.service.BuyCheckService.Piece;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

import static com.retrofit.backend.service.GarmentScanService.*;

/**
 * „Recreate this look”: pui poza unei ținute care îți place, iar aplicația îți spune cum o refaci din hainele tale.
 *  1. AI-ul (Gemini) recunoaște TOATE piesele din poză (până la 6): tip, culori, țesătură, model, croială.
 *  2. Codul caută în garderoba ta, pentru fiecare, piesa cea mai apropiată: același tip (+4), aceeași familie de
 *     culoare (+4), culori care se armonizează (+1), același model (+1), aceeași țesătură (+1).
 *  3. MATCH = ai exact piesa (tip + culoare), CLOSE = ai ceva apropiat, MISSING = îți lipsește
 *     → buton direct spre „Should I buy it?”.
 */
@Service
public class LookService {

    private static final int MAX_PIECES = 6;

    private final GeminiClient gemini;
    private final GarmentScanService scanner;
    private final WardrobeService wardrobe;

    public LookService(GeminiClient gemini, GarmentScanService scanner, WardrobeService wardrobe) {
        this.gemini = gemini;
        this.scanner = scanner;
        this.wardrobe = wardrobe;
    }

    public LookResult recreate(Long userId, String base64) {
        if (!gemini.isConfigured()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "The AI is not configured on the server.");
        }
        scanner.countScan(userId); // aceeași limită zilnică de scanări AI

        byte[] small = WardrobePhotoService.toSmallJpeg(WardrobePhotoService.decode(base64));
        String image = Base64.getEncoder().encodeToString(small);
        JsonNode json = gemini.generateJson(prompt(), new GeminiClient.Image("image/jpeg", image))
                .orElseThrow(() -> new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "The AI is busy right now. Try again in a minute."));
        if (!json.path("isOutfit").asBoolean(true) || json.path("pieces").isEmpty()) {
            throw ApiException.badRequest("I couldn't find an outfit in this photo. Try a photo where the clothes are clearly visible.");
        }

        // piesele tale, în forma folosită la calcule
        Map<WardrobeItem, Piece> mine = new LinkedHashMap<>();
        for (WardrobeItem i : wardrobe.list(userId)) {
            mine.put(i, Piece.of(i.getEffectiveName(), i.getEffectiveCategory(), i.getEffectiveColor(),
                    i.getEffectiveFabric(), i.getEffectivePattern(), i.getFit(), i.getSeason()));
        }

        List<LookPiece> out = new ArrayList<>();
        Set<Long> used = new HashSet<>();
        for (JsonNode p : json.path("pieces")) {
            if (out.size() >= MAX_PIECES) break;
            WardrobeItemRequest piece = toRequest(p);
            Piece look = Piece.of(piece.customName(), piece.category(), piece.color(), piece.fabric(), piece.pattern(),
                    piece.fit(), piece.season());
            out.add(match(piece, look, mine, used));
        }

        int exact = (int) out.stream().filter(l -> l.quality().equals("MATCH")).count();
        int close = (int) out.stream().filter(l -> l.quality().equals("CLOSE")).count();
        int missing = out.size() - exact - close;
        String summary = missing == 0
                ? (close == 0 ? "You can wear this look exactly as it is." : "You can recreate this look — " + close + " piece" + (close == 1 ? " is" : "s are") + " a close match.")
                : "You have " + (exact + close) + " of " + out.size() + " pieces — " + missing + " missing.";
        return new LookResult(out, exact, close, missing, summary);
    }

    /** Cea mai apropiată piesă din garderobă (fiecare piesă a ta e folosită o singură dată). */
    private static LookPiece match(WardrobeItemRequest piece, Piece look, Map<WardrobeItem, Piece> mine, Set<Long> used) {
        WardrobeItem best = null;
        int bestScore = -1;
        boolean bestKind = false, bestColour = false;
        for (Map.Entry<WardrobeItem, Piece> e : mine.entrySet()) {
            Piece p = e.getValue();
            if (!p.category().equals(look.category()) || used.contains(e.getKey().getId())) continue;
            // același tip doar dacă îl știm la amândouă; dacă nu-l știm la niciuna, contează doar categoria
            boolean kind = look.kind() != null && p.kind() != null && BuyCheckService.sameKind(look.kind(), p.kind());
            boolean unknownKind = look.kind() == null && p.kind() == null;
            boolean colour = p.family().equals(look.family());
            int score = (kind ? 4 : unknownKind ? 1 : 0) + (colour ? 4 : BuyCheckService.colorsHarmonise(look, p) ? 1 : 0)
                    + (p.pattern().equalsIgnoreCase(look.pattern()) ? 1 : 0)
                    + (!p.fabric().isEmpty() && p.fabric().equalsIgnoreCase(look.fabric()) ? 1 : 0);
            if (score > bestScore) {
                bestScore = score;
                best = e.getKey();
                bestKind = kind || unknownKind;
                bestColour = colour;
            }
        }
        String what = look.kind() != null ? look.kind().label().toLowerCase(Locale.ROOT) : look.category().toLowerCase(Locale.ROOT);
        if (best != null && bestKind && bestColour) {
            used.add(best.getId());
            return new LookPiece(piece, best, "MATCH", "You have it.");
        }
        // la accesorii, doar culoarea nu ajunge: un ceas gri nu e „aproape” de mănuși gri
        boolean accessory = "Accessories".equals(look.category());
        if (best != null && (bestKind || (bestColour && !accessory))) {
            used.add(best.getId());
            Piece p = mine.get(best);
            String note = bestKind
                    ? "Same piece, in " + p.family() + " instead of " + look.family() + "."
                    : "Same colour, but " + (p.kind() != null ? p.kind().label().toLowerCase(Locale.ROOT) : "a different style")
                      + " instead of " + what + ".";
            return new LookPiece(piece, best, "CLOSE", note);
        }
        return new LookPiece(piece, null, "MISSING", "Not in your wardrobe: " + look.family() + " " + what + ".");
    }

    /** Ce a recunoscut AI-ul → formularul unei piese (valori validate față de listele aplicației). */
    private static WardrobeItemRequest toRequest(JsonNode p) {
        String category = pick(p.path("category").asText(""), CATEGORIES, "Tops");
        List<String> fits = category.equals("Footwear") ? FOOTWEAR_STYLES
                : category.equals("Accessories") ? ACCESSORY_TYPES : GARMENT_FITS;
        List<String> colours = new ArrayList<>();
        for (JsonNode c : p.path("colors")) {
            String colour = pick(c.asText(""), COLORS, null);
            if (colour != null && !colours.contains(colour) && colours.size() < 3) colours.add(colour);
        }
        if (colours.isEmpty()) colours.add("Cream");
        String colour = colours.stream().map(n -> n + " (" + BuyCheckService.PALETTE.getOrDefault(n, "#BFB3A0") + ")")
                .collect(Collectors.joining(" + "));
        String name = p.path("name").asText("").trim();
        if (name.isEmpty()) name = colours.get(0) + " " + category.toLowerCase(Locale.ROOT);
        if (name.length() > 100) name = name.substring(0, 100);
        return new WardrobeItemRequest(name, category, colour,
                pick(p.path("fabric").asText(""), FABRICS, category.equals("Footwear") ? "Leather" : "Cotton"),
                pick(p.path("pattern").asText(""), PATTERNS, "Solid"),
                pick(p.path("fit").asText(""), fits, fits.get(category.equals("Footwear") || category.equals("Accessories") ? 0 : 1)),
                "All-Season", null, null, null);
    }

    private static String prompt() {
        return """
                You are a menswear expert. The photo shows an outfit someone wants to recreate.
                Identify every clothing item and accessory that is clearly visible on the person (top, layers,
                trousers, shoes, and visible accessories like a watch, belt, scarf or bag). Ignore the background,
                the person's body and hair. At most 6 items, most important first.

                Answer ONLY with a JSON object:
                {
                  "isOutfit": true | false,       // false if there is no visible outfit
                  "pieces": [
                    {
                      "name": string,             // short and specific, e.g. "Camel wool overcoat"
                      "category": one of %s,
                      "colors": array of 1 to 3 values from %s, main color first,
                      "fabric": one of %s,
                      "pattern": one of %s,
                      "fit": for Footwear one of %s; for Accessories one of %s; otherwise one of %s
                    }
                  ]
                }
                Use the values exactly as written in the lists. Do not add other keys or text.
                """.formatted(CATEGORIES, COLORS, FABRICS, PATTERNS, FOOTWEAR_STYLES, ACCESSORY_TYPES, GARMENT_FITS);
    }
}
