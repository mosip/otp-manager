/*
 * Copyright (c) 2018-2026 MOSIP.
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package io.mosip.kernel.otpmanager.test.controller;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import io.mosip.kernel.otpmanager.controller.OtpValidatorController;
import io.mosip.kernel.otpmanager.dto.OtpValidatorResponseDto;
import io.mosip.kernel.otpmanager.service.impl.OtpValidatorServiceImpl;
import io.mosip.kernel.otpmanager.test.OtpmanagerTestBootApplication;

@RunWith(MockitoJUnitRunner.class)
@AutoConfigureMockMvc
@SpringBootTest(classes = OtpmanagerTestBootApplication.class)
public class OtpValidatorControllerTest {
	@Mock
	private OtpValidatorServiceImpl service;

	@InjectMocks
	private OtpValidatorController controller;

	@Test
	public void testOtpValidationController() throws Exception {
		String key = "testKey";
		String otp = "1234";
		OtpValidatorResponseDto responseDto = new OtpValidatorResponseDto();
		responseDto.setMessage("VALIDATION UNSUCCESSFUL");
		responseDto.setStatus("false");
		ResponseEntity<OtpValidatorResponseDto> validationResponseEntity = new ResponseEntity<>(responseDto,
				HttpStatus.OK);
		given(service.validateOtp(key, otp)).willReturn(validationResponseEntity);
		controller.validateOtp(key, otp);
		verify(service, times(1)).validateOtp(key, otp);
	}
}
