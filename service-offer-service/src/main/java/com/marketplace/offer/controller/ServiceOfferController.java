package com.marketplace.offer.controller;

import com.marketplace.offer.entity.ServiceCategory;
import com.marketplace.offer.entity.ServiceOffer;
import com.marketplace.offer.repository.ServiceCategoryRepository;
import com.marketplace.offer.repository.ServiceOfferRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/offers")
public class ServiceOfferController {

    private final ServiceOfferRepository offerRepo;
    private final ServiceCategoryRepository categoryRepo;

    public ServiceOfferController(ServiceOfferRepository offerRepo, ServiceCategoryRepository categoryRepo) {
        this.offerRepo = offerRepo;
        this.categoryRepo = categoryRepo;
    }

    // POST /api/offers — Provider creates a service offer
    @PostMapping
    public ResponseEntity<?> createOffer(@RequestBody Map<String, Object> body) {
        Long providerId = ((Number) body.get("providerId")).longValue();
        String providerUsername = (String) body.get("providerUsername");
        String categoryName = (String) body.get("category");
        double price = ((Number) body.get("price")).doubleValue();
        String availableDateStr = (String) body.get("availableDate");
        String description = (String) body.get("description");

        Optional<ServiceCategory> catOpt = categoryRepo.findByNameIgnoreCase(categoryName);
        if (catOpt.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Category not found: " + categoryName));
        }

        ServiceOffer offer = new ServiceOffer();
        offer.setProviderId(providerId);
        offer.setProviderUsername(providerUsername);
        offer.setCategory(catOpt.get());
        offer.setPrice(price);
        offer.setAvailableDate(LocalDate.parse(availableDateStr));
        offer.setDescription(description);
        offer.setStatus("ACTIVE");

        return ResponseEntity.status(201).body(offerRepo.save(offer));
    }

    // GET /api/offers — All active offers
    @GetMapping
    public List<ServiceOffer> getAllActiveOffers() {
        return offerRepo.findByStatus("ACTIVE");
    }

    // GET /api/offers/category/{categoryName} — Browse by category
    @GetMapping("/category/{categoryName}")
    public List<ServiceOffer> getOffersByCategory(@PathVariable String categoryName) {
        return offerRepo.findByCategoryNameIgnoreCaseAndStatus(categoryName, "ACTIVE");
    }

    // GET /api/offers/{id}
    @GetMapping("/{id}")
    public ResponseEntity<?> getOffer(@PathParam("id") @PathVariable Long id) {
        return offerRepo.findById(id)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    // PUT /api/offers/{id} — Provider updates price and availability
    @PutMapping("/{id}")
    public ResponseEntity<?> updateOffer(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Optional<ServiceOffer> opt = offerRepo.findById(id);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();

        ServiceOffer offer = opt.get();

        if (body.containsKey("price")) {
            offer.setPrice(((Number) body.get("price")).doubleValue());
        }
        if (body.containsKey("availableDate")) {
            offer.setAvailableDate(LocalDate.parse((String) body.get("availableDate")));
        }
        if (body.containsKey("description")) {
            offer.setDescription((String) body.get("description"));
        }

        return ResponseEntity.ok(offerRepo.save(offer));
    }

    // GET /api/offers/provider/{providerId} — Provider views their own offers
    @GetMapping("/provider/{providerId}")
    public List<ServiceOffer> getProviderOffers(@PathVariable Long providerId) {
        return offerRepo.findByProviderId(providerId);
    }

    // GET /api/offers/provider/{providerId}/completed — Provider views completed services
    @GetMapping("/provider/{providerId}/completed")
    public List<ServiceOffer> getProviderCompletedOffers(@PathVariable Long providerId) {
        return offerRepo.findByProviderIdAndStatus(providerId, "COMPLETED");
    }

    // PATCH /api/offers/{id}/status — Internal: booking-service updates offer status
    @PatchMapping("/{id}/status")
    public ResponseEntity<?> updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        Optional<ServiceOffer> opt = offerRepo.findById(id);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();

        ServiceOffer offer = opt.get();
        offer.setStatus(body.get("status"));
        return ResponseEntity.ok(offerRepo.save(offer));
    }

    // PATCH /api/offers/{id}/complete — Internal: mark offer as completed with customer info
    @PatchMapping("/{id}/complete")
    public ResponseEntity<?> completeOffer(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Optional<ServiceOffer> opt = offerRepo.findById(id);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();

        ServiceOffer offer = opt.get();
        offer.setStatus("COMPLETED");
        return ResponseEntity.ok(offerRepo.save(offer));
    }
}
