package com.marketplace.offer.repository;

import com.marketplace.offer.entity.ServiceOffer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ServiceOfferRepository extends JpaRepository<ServiceOffer, Long> {
    List<ServiceOffer> findByStatus(String status);
    List<ServiceOffer> findByCategoryNameIgnoreCaseAndStatus(String categoryName, String status);
    List<ServiceOffer> findByProviderId(Long providerId);
    List<ServiceOffer> findByProviderIdAndStatus(Long providerId, String status);
}
