/*
 * Copyright (c) 2018-2026 MOSIP.
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package io.mosip.kernel.otpmanager.util;

import java.security.SecureRandom;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

import io.mosip.kernel.otpmanager.constant.OtpErrorConstants;
import io.mosip.kernel.otpmanager.exception.CryptoFailureException;

/**
 * Draws an OTP from {@link SecureRandom} using the configured length bounds and character set.
 *
 * <p>The value does not depend on the caller key or the clock. The key is
 * used only later, when the service stores HMAC-SHA512(key:otp).
 *
 * @author Ritesh Sinha
 * @since 1.0.0
 */
@RefreshScope
@Component
public class OtpProvider {

	/** Shortest OTP. Property {@code mosip.kernel.otp.min-length}. */
	@Value("${mosip.kernel.otp.min-length:1}")
	private int minOtpLength = 1;

	/** Longest OTP. Property {@code mosip.kernel.otp.max-length}. */
	@Value("${mosip.kernel.otp.max-length:9}")
	private int maxOtpLength = 9;

	/**
	 * Characters the generator may emit, in draw order. Each position is chosen
	 * independently. Property {@code mosip.kernel.otp.charset}. Do not repeat a
	 * character; a repeat makes that character more likely.
	 */
	@Value("${mosip.kernel.otp.charset:0123456789}")
	private String charset = "0123456789";

	/**
	 * One {@link SecureRandom} per calling thread. A shared instance locks on
	 * every draw; pooled request threads keep their own and reuse it.
	 */
	private final ThreadLocal<SecureRandom> randoms;

	/**
	 * Each worker thread receives its own {@link SecureRandom} on first use.
	 * Spring calls this constructor.
	 */
	@Autowired
	public OtpProvider() {
		this.randoms = ThreadLocal.withInitial(SecureRandom::new);
	}

	/**
	 * @param random source of OTP digits; tests pass a stand-in shared by every thread
	 */
	public OtpProvider(SecureRandom random) {
		this.randoms = ThreadLocal.withInitial(() -> random);
	}

	/**
	 * Returns an OTP of {@code otpLength} characters, each drawn from {@link #charset}.
	 *
	 * @param otpLength number of characters, within {@code min-length} and {@code max-length}
	 * @return the OTP
	 * @throws CryptoFailureException when the length or character set is not usable
	 */
	public String computeOtp(int otpLength) {
		if (charset == null || charset.isEmpty() || otpLength < minOtpLength || otpLength > maxOtpLength) {
			throw new CryptoFailureException(OtpErrorConstants.OTP_GEN_CRYPTO_FAILURE.getErrorCode(),
					OtpErrorConstants.OTP_GEN_CRYPTO_FAILURE.getErrorMessage(),
					new IllegalArgumentException("otpLength must be between " + minOtpLength + " and " + maxOtpLength));
		}
		SecureRandom random = randoms.get();
		int alphabet = charset.length();
		char[] otp = new char[otpLength];
		for (int i = 0; i < otpLength; i++) {
			otp[i] = charset.charAt(random.nextInt(alphabet));
		}
		return new String(otp);
	}
}
