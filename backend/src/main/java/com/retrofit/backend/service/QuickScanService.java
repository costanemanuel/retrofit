package com.retrofit.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.retrofit.backend.dto.WardrobeDtos.QuickPiece;
import com.retrofit.backend.dto.WardrobeDtos.WardrobeItemRequest;
import com.retrofit.backend.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

import static com.retrofit.backend.service.GarmentScanService.*;

/**
 * „Add several at once”: pui mai multe haine pe pat, faci o singură poză, iar AI-ul le recunoaște pe toate.
 * Pentru fiecare piesă întoarce câmpurile formularului + unde se află în poză, ca aplicația să decupeze
 * poza fiecărei piese. Nu salvează nimic: utilizatorul alege apoi ce adaugă.
 */
@Service
public class QuickScanService {

    private static final int MAX_PIECES = 8;

    private final GeminiClient gemini;
    private final GarmentScanService scanner;

    public QuickScanService(GeminiClient gemini, GarmentScanService scanner) {
        this.gemini = gemini;
        this.scanner = scanner;
    }

    public List<QuickPiece> scan(Long userId, String base64) {
        if (!gemini.isConfigured()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "The AI is not configured on the server.");
        }
        scanner.countScan(userId); // aceeași limită zilnică de scanări AI

        // poza micșorată ajunge pentru recunoaștere; coordonatele sunt relative (0–1000), deci se potrivesc și pe poza mare
        byte[] small = WardrobePhotoService.toSmallJpeg(WardrobePhotoService.decode(base64));
        JsonNode json = gemini.generateJson(prompt(), new GeminiClient.Image("image/jpeg", Base64.getEncoder().encodeToString(small)))
                .orElseThrow(() -> new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "The AI is busy right now. Try again in a minute."));

        List<QuickPiece> out = new ArrayList<>();
        for (JsonNode p : json.path("pieces")) {
            if (out.size() >= MAX_PIECES) break;
            WardrobeItemRequest r = LookService.toRequest(p);
            out.add(new QuickPiece(r.customName(), r.category(), r.color(), r.fabric(), r.pattern(), r.fit(),
                    seasons(p.path("seasons")), box(p.path("box_2d"))));
        }
        if (out.isEmpty()) {
            throw ApiException.badRequest("I couldn't find any clothes in this photo. Lay them out flat, with a little space between them.");
        }
        return out;
    }

    /** „Autumn, Winter” sau „All-Season”, ca în formular. */
    private static String seasons(JsonNode node) {
        List<String> list = new ArrayList<>();
        for (JsonNode s : node) {
            String season = pick(s.asText(""), SEASONS, null);
            if (season != null && !list.contains(season)) list.add(season);
        }
        return list.isEmpty() || list.size() == 4 ? "All-Season" : String.join(", ", list);
    }

    /** [sus, stânga, jos, dreapta] între 0 și 1000, sau null dacă lipsește / nu are sens. */
    private static List<Integer> box(JsonNode node) {
        if (!node.isArray() || node.size() != 4) return null;
        List<Integer> b = new ArrayList<>();
        for (JsonNode v : node) b.add(Math.max(0, Math.min(1000, v.asInt(-1))));
        if (b.get(2) - b.get(0) < 30 || b.get(3) - b.get(1) < 30) return null;
        return b;
    }

    private static String prompt() {
        return """
                You are a menswear expert helping someone add their clothes to a digital wardrobe.
                The photo shows several separate clothing items and accessories, usually laid out on a bed,
                the floor or a rail. Identify each separate item (at most %d). Ignore the background and anything
                that is not clothing, shoes or a fashion accessory. A pair of shoes is ONE item.

                Answer ONLY with a JSON object:
                {
                  "pieces": [
                    {
                      "name": string,             // short and specific, e.g. "Navy merino crewneck"
                      "category": one of %s,
                      "colors": array of 1 to 3 values from %s, main color first,
                      "fabric": one of %s,
                      "pattern": one of %s,
                      "fit": for Footwear one of %s; for Accessories one of %s; otherwise one of %s,
                      "seasons": array of values from %s (all four if it works all year),
                      "box_2d": [ymin, xmin, ymax, xmax]   // where the item is in the photo, integers 0-1000
                    }
                  ]
                }
                Use the values exactly as written in the lists. Do not add other keys or text.
                """.formatted(MAX_PIECES, CATEGORIES, COLORS, FABRICS, PATTERNS, FOOTWEAR_STYLES, ACCESSORY_TYPES,
                GARMENT_FITS, SEASONS);
    }
}
