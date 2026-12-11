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
		when(random.nextInt(10)).thenReturn(8, 3, 9, 2, 7, 1);
		OtpProvider provider = new OtpProvider(random);

		assertEquals("839271", provider.computeOtp(6));
		verify(random, Mockito.times(6)).nextInt(10);
	}

	@Test
	public void computeOtpRedrawsSimpleShapes() {
		SecureRandom random = Mockito.mock(SecureRandom.class);
		when(random.nextInt(10)).thenReturn(
				0, 0, 0, 0, 0, 0,
				1, 4, 4, 4, 4, 1,
				1, 1, 2, 2, 3, 3,
				0, 1, 2, 3, 4, 5,
				1, 2, 1, 2, 1, 2,
				1, 4, 4, 4, 4, 0,
				8, 3, 9, 2, 7, 1);
		OtpProvider provider = new OtpProvider(random);

		assertEquals("839271", provider.computeOtp(6));
		verify(random, Mockito.times(42)).nextInt(10);
	}

	@Test
	public void computeOtpRedrawsAnAscendingRunOfOddLength() {
		SecureRandom random = Mockito.mock(SecureRandom.class);
		when(random.nextInt(10)).thenReturn(1, 3, 5, 7, 9, 8, 3, 9, 2, 7);
		OtpProvider provider = new OtpProvider(random);

		assertEquals("83927", provider.computeOtp(5));
	}

	@Test
	public void computeOtpAllowsALeadingPairThatDoesNotContinue() {
		SecureRandom random = Mockito.mock(SecureRandom.class);
		when(random.nextInt(10)).thenReturn(1, 1, 2, 3, 4, 5);
		OtpProvider provider = new OtpProvider(random);

		assertEquals("112345", provider.computeOtp(6));
	}

	@Test
	public void computeOtpKeepsTheLastDrawWhenEverySampleIsOneCharacter() {
		SecureRandom random = Mockito.mock(SecureRandom.class);
		when(random.nextInt(1)).thenReturn(0);
		OtpProvider provider = new OtpProvider(random);
		ReflectionTestUtils.setField(provider, "charset", "0");

		assertEquals("000000", provider.computeOtp(6));
		verify(random, Mockito.times(48)).nextInt(1);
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
