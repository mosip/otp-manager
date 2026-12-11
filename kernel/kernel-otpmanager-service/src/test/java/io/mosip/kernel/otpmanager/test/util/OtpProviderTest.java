/*
 * Copyright (c) 2018-2026 MOSIP.
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package io.mosip.kernel.otpmanager.test.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.security.SecureRandom;

import org.junit.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import io.mosip.kernel.otpmanager.exception.CryptoFailureException;
import io.mosip.kernel.otpmanager.util.OtpProvider;

public class OtpProviderTest {

	@Test
	public void computeOtpDrawsEachDigitFromTheCharset() {
		SecureRandom random = Mockito.mock(SecureRandom.class);
		when(random.nextInt(10)).thenReturn(0, 0, 0, 0, 4, 2);
		OtpProvider provider = new OtpProvider(random);

		assertEquals("000042", provider.computeOtp(6));
		verify(random, Mockito.times(6)).nextInt(10);
	}

	@Test
	public void computeOtpUsesOnlyTheRequestedLength() {
		SecureRandom random = Mockito.mock(SecureRandom.class);
		when(random.nextInt(10)).thenReturn(7);
		OtpProvider provider = new OtpProvider(random);

		assertEquals("7", provider.computeOtp(1));
	}

	@Test
	public void computeOtpUsesConfiguredCharset() {
		SecureRandom random = Mockito.mock(SecureRandom.class);
		when(random.nextInt(3)).thenReturn(0, 2, 1);
		OtpProvider provider = new OtpProvider(random);
		ReflectionTestUtils.setField(provider, "charset", "ABC");
		ReflectionTestUtils.setField(provider, "minOtpLength", 1);
		ReflectionTestUtils.setField(provider, "maxOtpLength", 9);

		assertEquals("ACB", provider.computeOtp(3));
	}

	@Test
	public void liveRandomOtpIsNumericAndNotConstant() {
		OtpProvider provider = new OtpProvider();
		String first = provider.computeOtp(6);
		boolean differed = false;
		for (int i = 0; i < 20 && !differed; i++) {
			String next = provider.computeOtp(6);
			assertTrue(next.matches("\\d{6}"));
			differed = !next.equals(first);
		}
		assertTrue(first.matches("\\d{6}"));
		assertTrue(differed);
	}

	@Test(expected = CryptoFailureException.class)
	public void rejectsZeroLength() {
		new OtpProvider(Mockito.mock(SecureRandom.class)).computeOtp(0);
	}

	@Test(expected = CryptoFailureException.class)
	public void rejectsLengthAboveNine() {
		new OtpProvider(Mockito.mock(SecureRandom.class)).computeOtp(10);
	}
}
