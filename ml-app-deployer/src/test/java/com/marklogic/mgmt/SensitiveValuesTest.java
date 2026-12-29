/*
 * Copyright (c) 2015-2026 Progress Software Corporation and/or its subsidiaries or affiliates. All Rights Reserved.
 */
package com.marklogic.mgmt;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SensitiveValuesTest {

	@Test
	void test() {
		// The message identifies at least one place where the field can occur.
		isSensitive("password", "password occurs in user payloads");
		isSensitive("pkey", "pkey occurs in host certificates");
		isSensitive("PRIVATE KEY", "PRIVATE KEY occurs in host certificates");
		isSensitive("secret-key", "secret-key occurs in credentials payloads");
		isSensitive("storage-key", "secret-key occurs in credentials payloads");
		isSensitive("\\u0070est",
			"A user could choose to use a Unicode escape sequence to try to bypass the check for 'p' in 'pkey', so anything containing a Unicode symbol should not be logged.");

		isNotSensitive("secret");
	}

	private void isSensitive(String fieldName, String message) {
		String payload = "{\"%s\":\"value\"}".formatted(fieldName);
		assertTrue(AbstractManager.payloadContainsSensitiveValues(payload), message + "; payload: " + payload);
	}

	private void isNotSensitive(String fieldName) {
		String payload = "{\"%s\":\"value\"}".formatted(fieldName);
		assertFalse(AbstractManager.payloadContainsSensitiveValues(payload), "Field name should not be considered sensitive: " + fieldName + "; payload: " + payload);
	}
}
