package com.retrofit.backend.controller;

import com.retrofit.backend.dto.WardrobeDtos.PhotoUpload;
import com.retrofit.backend.security.AuthenticatedUser;
import com.retrofit.backend.service.VoiceService;
import com.retrofit.backend.service.VoiceService.Transcript;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Mesaje vocale pentru AI Stylist: înregistrarea → textul, în limba în care ai vorbit. */
@RestController
public class VoiceController {

    private final VoiceService voice;

    public VoiceController(VoiceService voice) {
        this.voice = voice;
    }

    /** Body: {"data": "<WAV în base64>", "mimeType": "audio/wav"} (aceeași formă ca pozele). */
    @PostMapping("/api/ai/transcribe")
    public Transcript transcribe(@AuthenticationPrincipal AuthenticatedUser me, @Valid @RequestBody PhotoUpload request) {
        return voice.transcribe(me.id(), request.data(), request.mimeType());
    }
}
