
package com.ck.ecommerce.dto;

import java.io.Serializable;
import java.util.List;

public record SellerDetailsCacheDto(String status, String message, String shopName, String bannerImage, String aboutUs,
		String sellerNote, List<CategoryCacheDto> categories) implements Serializable {

	private static final long serialVersionUID = 1L;
}
