package com.retrofit.backend.controller;

import com.retrofit.backend.dto.LookDtos.LookResult;
import com.retrofit.backend.dto.WardrobeDtos.PhotoUpload;
import com.retrofit.backend.security.AuthenticatedUser;
import com.retrofit.backend.service.LookService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** „Recreate this look”: poza unei ținute → cum o refaci din garderoba ta. */
@RestController
public class LookController {

    private final LookService looks;

    public LookController(LookService looks) {
        this.looks = looks;
    }

    @PostMapping("/api/looks/recreate")
    public LookResult recreate(@AuthenticationPrincipal AuthenticatedUser me, @Valid @RequestBody PhotoUpload request) {
        return looks.recreate(me.id(), request.data());
    }
}
