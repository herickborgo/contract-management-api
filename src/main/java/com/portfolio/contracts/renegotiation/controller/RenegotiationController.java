package com.portfolio.contracts.renegotiation.controller;

import com.portfolio.contracts.renegotiation.application.RenegotiationService;
import com.portfolio.contracts.renegotiation.application.dto.RenegotiationResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/renegotiations")
public class RenegotiationController {

    private final RenegotiationService renegotiationService;

    public RenegotiationController(RenegotiationService renegotiationService) {
        this.renegotiationService = renegotiationService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<RenegotiationResponse> get(@PathVariable UUID id) {
        return ResponseEntity.ok(renegotiationService.get(id));
    }

    @GetMapping
    public ResponseEntity<Page<RenegotiationResponse>> list(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(renegotiationService.list(pageable));
    }
}
