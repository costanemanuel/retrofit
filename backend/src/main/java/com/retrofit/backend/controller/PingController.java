package com.retrofit.backend.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * GET /api/ping — o adresă publică foarte simplă, care NU atinge baza de date.
 * O apelează cron-job.org la câteva minute ca serverul gratuit de pe Render să nu „adoarmă”,
 * fără să țină trează și baza de date de pe Neon (care are ore de calcul limitate pe planul gratuit).
 */
@RestController
public class PingController {

    @GetMapping("/api/ping")
    public Map<String, String> ping() {
        return Map.of("status", "ok");
    }
}
