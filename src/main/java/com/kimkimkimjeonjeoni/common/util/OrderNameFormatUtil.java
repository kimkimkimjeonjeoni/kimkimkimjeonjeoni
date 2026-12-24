package com.kimkimkimjeonjeoni.common.util;

import java.util.List;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.OrderErrorCode;

import lombok.experimental.UtilityClass;

/**
 *
 * 형식: {첫 번째 상품명} 외 {나머지 개수}건
 * 예시) 상품 1 외 2건, 상품 1
 *
 */
@UtilityClass
public class OrderNameFormatUtil {
	public String format(List<String> productNames) {
		if (productNames == null || productNames.isEmpty()) {
			throw new BusinessException(OrderErrorCode.ORDER_ITEM_NOT_FOUND);
		}
		String firstProductName = productNames.get(0);
		int otherCount = productNames.size() - 1;
		return otherCount == 0 ? firstProductName : firstProductName + " 외 " + otherCount + "건";
	}

}
