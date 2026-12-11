/*
 * Copyright (c) 2018-2026 MOSIP.
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package io.mosip.kernel.otpmanager.dto;

import jakarta.validation.GroupSequence;

/**
 * This class contains group sequence levels for validation of key.
 * 
 * @author Sagar Mahapatra
 * @author Ritesh Sinha
 * @since 1.0.0
 */
public class GenerationDTOValidationLevels {
	@GroupSequence({ NullEmptyValidationLevel.class, InvalidLengthValidationLevel.class })
	public interface ValidationLevel {

	}

	public interface NullEmptyValidationLevel {
	}

	public interface InvalidLengthValidationLevel {
	}
}
