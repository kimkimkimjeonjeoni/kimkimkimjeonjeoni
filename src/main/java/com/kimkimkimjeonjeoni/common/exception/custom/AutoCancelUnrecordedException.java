package com.kimkimkimjeonjeoni.common.exception.custom;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.PaymentErrorCode;

public class AutoCancelUnrecordedException extends BusinessException {
	public AutoCancelUnrecordedException(PaymentErrorCode errorCode) {
		super(errorCode);
	}
}
