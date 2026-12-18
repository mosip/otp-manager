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
 * <p>Each character is chosen independently with {@link SecureRandom#nextInt(int)}.
 * The value does not depend on the caller key or the clock. The key is used only
 * later, when the service stores HMAC-SHA512(key:otp). For the default 6 digits
 * from {@code 0123456789} that is {@code log2(1_000_000)} ≈ 19.93 bits before
 * filtering. Rejecting simple shapes leaves 985,040 codes, about 19.91 bits.
 * The filter does not add entropy.
 *
 * <p>A sample of length 4 or more is drawn again, up to {@link #MAX_DRAWS} times,
 * when {@link #weakStructure(char[])} matches. The shapes are: every character
 * equal ({@code 000000}), a palindrome ({@code 144441}), paired characters
 * ({@code 112233}), a block that repeats ({@code 121212}), a straight run along
 * {@link #charset} ({@code 012345}), or one character in more than half the
 * positions. The last sample is returned even if it is still a simple shape, so
 * a one-character alphabet cannot loop.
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
	 * Most samples taken for one OTP, including the first. While a sample of
	 * length 4 or more is a {@link #weakStructure(char[]) simple shape}, another
	 * sample replaces it. The draw at this count is returned as-is.
	 */
	private static final int MAX_DRAWS = 8;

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
	 * <p>The first sample is always taken. When {@code otpLength} is at least 4
	 * and the sample is a simple shape, further samples replace it until the
	 * shape is not simple or {@link #MAX_DRAWS} samples have been taken. Lengths
	 * below 4 are returned on the first sample, because a short code is a
	 * palindrome or a repeated character too often to filter. {@link SecureRandom#nextInt(int)}
	 * rejects biased remainders, so a charset whose length is not a power of two
	 * stays uniform.
	 *
	 * @param otpLength number of characters, within {@code min-length} and {@code max-length}
	 * @return the OTP; the caller stores only HMAC-SHA512(key:otp)
	 * @throws CryptoFailureException when {@code charset} is missing or empty, or
	 *                                {@code otpLength} is outside {@code min-length}
	 *                                and {@code max-length}
	 */
	public String computeOtp(int otpLength) {
		if (charset == null || charset.isEmpty() || otpLength < minOtpLength || otpLength > maxOtpLength) {
			throw new CryptoFailureException(OtpErrorConstants.OTP_GEN_CRYPTO_FAILURE.getErrorCode(),
					OtpErrorConstants.OTP_GEN_CRYPTO_FAILURE.getErrorMessage(),
					new IllegalArgumentException("otpLength must be between " + minOtpLength + " and " + maxOtpLength));
		}
		SecureRandom random = randoms.get();
		char[] otp = new char[otpLength];
		fill(random, otp);
		for (int draw = 1; draw < MAX_DRAWS && otpLength >= 4 && weakStructure(otp); draw++) {
			fill(random, otp);
		}
		return new String(otp);
	}

	/**
	 * Overwrites every position of {@code otp} with an independent draw from {@link #charset}.
	 *
	 * <p>Position {@code i} is {@code charset.charAt(random.nextInt(charset.length()))}.
	 * Earlier positions do not affect later ones. The buffer is reused across redraws
	 * so a rejected sample is not retained except as overwritten characters.
	 *
	 * @param random the calling thread's {@link SecureRandom}
	 * @param otp buffer whose length is the requested OTP length; contents are replaced
	 */
	private void fill(SecureRandom random, char[] otp) {
		int alphabet = charset.length();
		for (int i = 0; i < otp.length; i++) {
			otp[i] = charset.charAt(random.nextInt(alphabet));
		}
	}

	/**
	 * Reports whether {@code otp} is a simple shape that should be drawn again.
	 *
	 * <p>Checked in order, and the first match wins:
	 * <ol>
	 * <li>{@link #allEqual(char[])} — {@code 000000}</li>
	 * <li>{@link #palindrome(char[])} — {@code 144441}</li>
	 * <li>{@link #repeatedPairs(char[])} — {@code 112233}</li>
	 * <li>{@link #repeatingBlock(char[])} — {@code 121212}</li>
	 * <li>{@link #arithmeticRun(char[])} — {@code 012345}</li>
	 * <li>{@link #dominated(char[])} — one character in more than half the positions</li>
	 * </ol>
	 * Callers apply this only when the length is at least 4.
	 *
	 * @param otp a buffer just filled by {@link #fill(SecureRandom, char[])}
	 * @return {@code true} when another draw should replace this sample
	 */
	private boolean weakStructure(char[] otp) {
		return allEqual(otp) || palindrome(otp) || repeatedPairs(otp) || repeatingBlock(otp)
				|| arithmeticRun(otp) || dominated(otp);
	}

	/**
	 * Every position holds the same character, for example {@code 000000} or {@code 111111}.
	 *
	 * @param otp filled sample of length at least 1
	 * @return {@code true} when {@code otp[i] == otp[0]} for every {@code i}
	 */
	private static boolean allEqual(char[] otp) {
		for (int i = 1; i < otp.length; i++) {
			if (otp[i] != otp[0]) {
				return false;
			}
		}
		return true;
	}

	/**
	 * The sample reads the same forwards and backwards, for example {@code 144441}.
	 * A code of one repeated character is also a palindrome; {@link #allEqual(char[])}
	 * is tested first.
	 *
	 * @param otp filled sample
	 * @return {@code true} when {@code otp[i] == otp[length - 1 - i]} for every {@code i}
	 *         in the first half
	 */
	private static boolean palindrome(char[] otp) {
		for (int i = 0; i < otp.length / 2; i++) {
			if (otp[i] != otp[otp.length - 1 - i]) {
				return false;
			}
		}
		return true;
	}

	/**
	 * Adjacent positions come in equal pairs, for example {@code 112233}.
	 * An odd length cannot pair evenly and returns {@code false}.
	 *
	 * @param otp filled sample
	 * @return {@code true} when the length is even and {@code otp[2k] == otp[2k + 1]}
	 *         for every pair
	 */
	private static boolean repeatedPairs(char[] otp) {
		if ((otp.length & 1) == 1) {
			return false;
		}
		for (int i = 0; i < otp.length; i += 2) {
			if (otp[i] != otp[i + 1]) {
				return false;
			}
		}
		return true;
	}

	/**
	 * A shorter block tiles the whole sample, for example {@code 121212} (block
	 * {@code 12}) or {@code 123123} (block {@code 123}). Block length 1 is the
	 * all-equal case. Only block lengths that divide the OTP length are tried.
	 *
	 * @param otp filled sample
	 * @return {@code true} when some block length {@code d} from 1 through
	 *         {@code length / 2} satisfies {@code otp[i] == otp[i - d]} for every
	 *         {@code i >= d}
	 */
	private static boolean repeatingBlock(char[] otp) {
		int length = otp.length;
		for (int block = 1; block <= length / 2; block++) {
			if (length % block != 0) {
				continue;
			}
			boolean repeats = true;
			for (int i = block; i < length; i++) {
				if (otp[i] != otp[i - block]) {
					repeats = false;
					break;
				}
			}
			if (repeats) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Indexes in {@link #charset} form a straight run with a non-zero step, for
	 * example {@code 012345} or {@code 987654} when the charset is {@code 0123456789}.
	 * A zero step is every character equal and is left to {@link #allEqual(char[])}.
	 * The step is {@code index(otp[1]) - index(otp[0])}; every later gap must match it.
	 *
	 * @param otp filled sample whose characters are in {@link #charset}
	 * @return {@code true} when the charset indexes differ by one constant non-zero step
	 */
	private boolean arithmeticRun(char[] otp) {
		int step = charset.indexOf(otp[1]) - charset.indexOf(otp[0]);
		if (step == 0) {
			return false;
		}
		for (int i = 2; i < otp.length; i++) {
			if (charset.indexOf(otp[i]) - charset.indexOf(otp[i - 1]) != step) {
				return false;
			}
		}
		return true;
	}

	/**
	 * One character fills more than half the positions, for example four {@code 4}s
	 * in {@code 144440}. The threshold is {@code length / 2}, so a 6-character code
	 * is dominated at 4 or more copies. Ties at exactly half are kept.
	 *
	 * @param otp filled sample
	 * @return {@code true} when some character occurs more than {@code length / 2} times
	 */
	private boolean dominated(char[] otp) {
		int threshold = otp.length / 2;
		for (int i = 0; i < otp.length; i++) {
			int count = 0;
			for (int j = 0; j < otp.length; j++) {
				if (otp[j] == otp[i]) {
					count++;
				}
			}
			if (count > threshold) {
				return true;
			}
		}
		return false;
	}
}
