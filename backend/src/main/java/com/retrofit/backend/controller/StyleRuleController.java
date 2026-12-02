package com.retrofit.backend.controller;

import com.retrofit.backend.entity.StyleRule;
import com.retrofit.backend.repository.StyleRuleRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Regulile de stil. Citire publică; modificare doar ADMIN (vezi SecurityConfig). */
@RestController
@RequestMapping("/api/rules")
public class StyleRuleController {

    private final StyleRuleRepository styleRuleRepository;

    public StyleRuleController(StyleRuleRepository styleRuleRepository) {
        this.styleRuleRepository = styleRuleRepository;
    }

    @GetMapping
    public List<StyleRule> getAllRules() {
        return styleRuleRepository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<StyleRule> getRuleById(@PathVariable Long id) {
        return styleRuleRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public StyleRule createRule(@RequestBody StyleRule rule) {
        return styleRuleRepository.save(rule);
    }

    @PutMapping("/{id}")
    public ResponseEntity<StyleRule> updateRule(@PathVariable Long id, @RequestBody StyleRule ruleDetails) {
        return styleRuleRepository.findById(id).map(rule -> {
            rule.setRuleNumber(ruleDetails.getRuleNumber());
            rule.setTitle(ruleDetails.getTitle());
            rule.setShortText(ruleDetails.getShortText());
            rule.setDetailedText(ruleDetails.getDetailedText());
            return ResponseEntity.ok(styleRuleRepository.save(rule));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRule(@PathVariable Long id) {
        if (styleRuleRepository.existsById(id)) {
            styleRuleRepository.deleteById(id);
            return ResponseEntity.ok().build();
        }
        return ResponseEntity.notFound().build();
    }
}