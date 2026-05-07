package com.marketplace.offer.controller;

import com.marketplace.offer.entity.ServiceCategory;
import com.marketplace.offer.repository.ServiceCategoryRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final ServiceCategoryRepository categoryRepo;

    public CategoryController(ServiceCategoryRepository categoryRepo) {
        this.categoryRepo = categoryRepo;
    }

    // GET /api/categories
    @GetMapping
    public List<ServiceCategory> getAllCategories() {
        return categoryRepo.findAll();
    }

    // POST /api/categories — Admin adds a new category
    @PostMapping
    public ResponseEntity<?> createCategory(@RequestBody Map<String, String> body) {
        String name = body.get("name");
        String description = body.get("description");

        if (categoryRepo.findByNameIgnoreCase(name).isPresent()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Category already exists: " + name));
        }

        ServiceCategory cat = new ServiceCategory();
        cat.setName(name);
        cat.setDescription(description);
        return ResponseEntity.status(201).body(categoryRepo.save(cat));
    }
}
