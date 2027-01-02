
package com.ck.ecommerce.dto;

import java.io.Serializable;

public record CategoryCacheDto(Long categoryId, String categoryName) implements Serializable {

	private static final long serialVersionUID = 1L;
}
