
package com.ck.ecommerce.service;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ck.ecommerce.dto.CategoryCacheDto;
import com.ck.ecommerce.dto.SellerDetailsCacheDto;
import com.ck.ecommerce.entity.SellerMaster;
import com.ck.ecommerce.entity.ShopMaster;
import com.ck.ecommerce.enums.SellerLoginStatus;
import com.ck.ecommerce.repository.CategoryMasterRepository;
import com.ck.ecommerce.repository.SellerMasterRepository;
import com.ck.ecommerce.repository.ShopMasterRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SellerDetailsCacheService {

	private static final String CACHE_NAME = "sellerDetails";

	private static final Set<SellerLoginStatus> ACTIVE_STATUSES = EnumSet.of(SellerLoginStatus.ACTIVE,
			SellerLoginStatus.TOPUP_AMOUNT_PENDING, SellerLoginStatus.TOPUP_AMOUNT_CONFIRMATION_PENDING,
			SellerLoginStatus.MONTHLY_PAYMENT_DUE, SellerLoginStatus.ADDITIONAL_AMOUNT_PENDING,
			SellerLoginStatus.ADDITIONAL_AMOUNT_CONFIRMATION_PENDING);

	private final CacheManager cacheManager;
	private final SellerMasterRepository sellerMasterRepository;
	private final ShopMasterRepository shopMasterRepository;
	private final CategoryMasterRepository categoryMasterRepository;
	private final MessageSource messageSource;

	private Cache getSellerDetailsCache() {

		Cache cache = cacheManager.getCache(CACHE_NAME);

		if (cache == null) {
			throw new IllegalStateException("Seller details cache is not configured");
		}

		return cache;
	}

	// Refresh all seller details
	@Transactional(readOnly = true)
	public int refreshAllSellerDetails() {

		List<SellerMaster> sellers = sellerMasterRepository.findAll();

		Cache cache = getSellerDetailsCache();

		cache.clear();

		for (SellerMaster seller : sellers) {
			SellerDetailsCacheDto details = buildSellerDetails(seller);

			cache.put(seller.getMobile(), details);
		}

		return sellers.size();
	}

	// Refresh seller details by mobile
	@Transactional(readOnly = true)
	public SellerDetailsCacheDto refreshSellerDetails(String mobile) {

		mobile = validateMobile(mobile);

		// Always search database during refresh
		SellerMaster seller = sellerMasterRepository.findById(mobile).orElse(null);

		SellerDetailsCacheDto details = buildSellerDetails(seller);

		// Cache ACTIVE, INACTIVE or NOT_FOUND
		getSellerDetailsCache().put(mobile, details);

		return details;
	}

	// Get seller details from cache; DB fallback on cache miss
	public SellerDetailsCacheDto getSellerDetails(String mobile) {

		mobile = validateMobile(mobile);

		Cache cache = getSellerDetailsCache();

		// First check Redis
		SellerDetailsCacheDto cachedDetails = cache.get(mobile, SellerDetailsCacheDto.class);

		if (cachedDetails != null) {
			return cachedDetails;
		}

		// Redis miss: search database and populate Redis
		return refreshSellerDetails(mobile);
	}

	private SellerDetailsCacheDto buildSellerDetails(SellerMaster seller) {

		if (seller == null) {

			return emptyDetails("NOT_FOUND", getMessage("seller.not.found"));
		}

		SellerLoginStatus sellerStatus = SellerLoginStatus.fromSellerStatus(seller.getSellerStatus());

		if (!ACTIVE_STATUSES.contains(sellerStatus)) {

			return emptyDetails("INACTIVE", getMessage("seller.unavailable"));
		}

		// Fetch shop details
		ShopMaster shop = shopMasterRepository.findById(seller.getMobile()).orElse(null);

		String shopName = shop != null ? safeValue(shop.getShopName()) : "";

		String bannerImage = shop != null ? safeValue(shop.getBannerImage()) : "";

		String aboutUs = shop != null ? safeValue(shop.getAboutUs()) : "";

		String sellerNote = shop != null ? safeValue(shop.getSellerNote()) : "";

		// Fetch seller categories
		List<CategoryCacheDto> categories = categoryMasterRepository
				.findBySellerMobileOrderByCategoryIdAsc(seller.getMobile()).stream()
				.map(category -> new CategoryCacheDto(category.getCategoryId(), safeValue(category.getCategoryName())))
				.toList();

		return new SellerDetailsCacheDto("ACTIVE", getMessage("seller.details.available"), shopName, bannerImage,
				aboutUs, sellerNote, categories);
	}

	private SellerDetailsCacheDto emptyDetails(String status, String message) {

		return new SellerDetailsCacheDto(status, message, "", "", "", "", List.of());
	}

	private String safeValue(String value) {

		return value == null ? "" : value.trim();
	}

	private String getMessage(String key) {

		return messageSource.getMessage(key, null, Locale.getDefault());
	}

	private String validateMobile(String mobile) {

		if (mobile == null || !mobile.trim().matches("\\d{10}")) {
			throw new IllegalArgumentException("Valid 10 digit mobile number is required");
		}

		return mobile.trim();
	}
}
