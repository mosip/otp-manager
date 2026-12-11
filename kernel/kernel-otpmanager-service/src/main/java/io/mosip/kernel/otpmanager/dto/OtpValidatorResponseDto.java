/*
 * Copyright (c) 2018-2026 MOSIP.
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package io.mosip.kernel.otpmanager.dto;

import lombok.Data;

/**
 * The DTO class for OTP Validation response.
 * 
 * @author Sagar Mahapatra
 * @since 1.0.0
 * 
 */
@Data
public class OtpValidatorResponseDto {
	/**
	 * The validation request status.
	 */
	private String status;
	/**
	 * The validation request message.
	 */
	private String message;
}
