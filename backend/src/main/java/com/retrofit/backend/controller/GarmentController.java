package com.retrofit.backend.controller;

import com.retrofit.backend.entity.Garment;
import com.retrofit.backend.repository.GarmentRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Catalogul de piese de referință. Citire publică; modificare doar ADMIN. */
@RestController
@RequestMapping("/api/garments")
public class GarmentController {

    private final GarmentRepository garmentRepository;

    public GarmentController(GarmentRepository garmentRepository) {
        this.garmentRepository = garmentRepository;
    }

    @GetMapping
    public List<Garment> getAllGarments() {
        return garmentRepository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Garment> getGarmentById(@PathVariable Long id) {
        return garmentRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public Garment createGarment(@RequestBody Garment garment) {
        return garmentRepository.save(garment);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Garment> updateGarment(@PathVariable Long id, @RequestBody Garment garmentDetails) {
        return garmentRepository.findById(id).map(garment -> {
            garment.setName(garmentDetails.getName());
            garment.setDescription(garmentDetails.getDescription());
            garment.setFabric(garmentDetails.getFabric());
            garment.setColor(garmentDetails.getColor());
            garment.setImageUrl(garmentDetails.getImageUrl());
            garment.setCategory(garmentDetails.getCategory());
            return ResponseEntity.ok(garmentRepository.save(garment));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteGarment(@PathVariable Long id) {
        if (garmentRepository.existsById(id)) {
            garmentRepository.deleteById(id);
            return ResponseEntity.ok().build();
        }
        return ResponseEntity.notFound().build();
    }

    // --- OPERAȚII COMPLEXE (CUSTOM QUERIES) ---

    @GetMapping("/filter")
    public List<Garment> filterGarments(@RequestParam String category, @RequestParam String fabric) {
        return garmentRepository.findByCategoryAndFabric(category, fabric);
    }

    @GetMapping("/newest")
    public List<Garment> getNewestGarments() {
        return garmentRepository.findTop5NewestGarments();
    }
}