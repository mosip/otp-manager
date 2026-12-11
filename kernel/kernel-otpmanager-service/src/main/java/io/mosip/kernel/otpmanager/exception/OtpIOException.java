/*
 * Copyright (c) 2018-2026 MOSIP.
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package io.mosip.kernel.otpmanager.exception;

import io.mosip.kernel.core.exception.BaseUncheckedException;

/**
 * Exception class for Otp IO exception.
 * 
 * @author Ritesh Sinha
 * @since 1.0.0
 */
public class OtpIOException extends BaseUncheckedException {

	/**
	 * 
	 */
	private static final long serialVersionUID = -8462152397501555128L;

	/**
	 * Constructor for OtpIOException.
	 * 
	 * @param errorCode    the error code.
	 * @param errorMessage the error message.
	 * @param rootCause    the root cause.
	 */
	public OtpIOException(String errorCode, String errorMessage, Throwable rootCause) {
		super(errorCode, errorMessage, rootCause);
	}

}
