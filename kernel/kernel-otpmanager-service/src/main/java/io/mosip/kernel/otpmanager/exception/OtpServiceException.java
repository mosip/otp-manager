/*
 * Copyright (c) 2018-2026 MOSIP.
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package io.mosip.kernel.otpmanager.exception;

import io.mosip.kernel.core.exception.BaseUncheckedException;

public class OtpServiceException extends BaseUncheckedException {

	/**
	 * 
	 */
	private static final long serialVersionUID = 6963954493840799987L;

	public OtpServiceException(String errorCode, String errorMessage, Throwable rootCause) {
		super(errorCode, errorMessage, rootCause);
	}

}
