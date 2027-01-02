package com.ck.ecommerce.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ck.ecommerce.config.GoogleScriptUrlCache;
import com.ck.ecommerce.dto.ApiResponse;
import com.ck.ecommerce.dto.SellerDetailsCacheDto;
import com.ck.ecommerce.service.SellerDetailsCacheService;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/cache")
public class CacheController {

	private final GoogleScriptUrlCache googleScriptUrlCache;
	private final SellerDetailsCacheService sellerDetailsCacheService;

	@PostMapping("/refresh-all-config-cache")
	public ResponseEntity<Map<String, Object>> refreshCache() {

		int totalUrls = googleScriptUrlCache.refreshCache();

		Map<String, Object> response = new HashMap<>();

		response.put("status", true);
		response.put("message", "Cache refreshed successfully");
		response.put("totalUrls", totalUrls);

		return ResponseEntity.ok(response);
	}

	// Refresh all seller details
	@PostMapping("/refresh-all-seller-details")
	public ResponseEntity<ApiResponse<Integer>> refreshAllSellerDetails() {

		int count = sellerDetailsCacheService.refreshAllSellerDetails();

		return ResponseEntity.ok(new ApiResponse<>(true, "All seller details cache refreshed successfully", count));
	}

	// Refresh seller details by mobile
	@PostMapping("/refresh-seller-details/{mobile}")
	public ResponseEntity<ApiResponse<SellerDetailsCacheDto>> refreshSellerDetails(@PathVariable String mobile) {

		SellerDetailsCacheDto details = sellerDetailsCacheService.refreshSellerDetails(mobile);

		return ResponseEntity.ok(new ApiResponse<>(true, "Seller details cache refreshed successfully", details));
	}

	// Get seller details from cache by mobile
	@GetMapping("/get-seller-details/{mobile}")
	public ResponseEntity<ApiResponse<SellerDetailsCacheDto>> getSellerDetails(@PathVariable String mobile) {

		SellerDetailsCacheDto details = sellerDetailsCacheService.getSellerDetails(mobile);

		return ResponseEntity.ok(new ApiResponse<>(true, "Seller details fetched successfully", details));
	}
}