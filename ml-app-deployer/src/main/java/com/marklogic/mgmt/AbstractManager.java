/*
 * Copyright (c) 2015-2026 Progress Software Corporation and/or its subsidiaries or affiliates. All Rights Reserved.
 */
package com.marklogic.mgmt;

import com.marklogic.client.ext.helper.LoggingObject;
import org.springframework.http.ResponseEntity;
import org.springframework.util.ClassUtils;

public class AbstractManager extends LoggingObject {

	protected PayloadParser payloadParser = new PayloadParser();

	/**
	 * Manager classes that need to connect to ML as a user with the manage-admin and security roles (e.g. all the
	 * classes for Security resources) should override this to return true.
	 * <p>
	 * The main use case for this is while an application may define a user with the manage-admin role that can be used
	 * for deploying most resources, that user must first be created. And thus, some user with at least the manage-admin
	 * and security roles must already exist and must be used to create that user.
	 *
	 * @return
	 */
	protected boolean useSecurityUser() {
		return false;
	}

	/**
	 * Some payloads - such as a server payload that uses external security - require a condition to determine if the
	 * security user should be used or not.
	 *
	 * @param payload
	 * @return
	 */
	protected boolean useSecurityUser(String payload) {
		return useSecurityUser();
	}

	/**
	 * Assumes the resource name is based on the class name - e.g. RoleManager would have a resource name of "role".
	 *
	 * @return
	 */
	protected String getResourceName() {
		String name = ClassUtils.getShortName(getClass());
		name = name.replace("Manager", "");
		return name.toLowerCase();
	}

	/**
	 * Assumes the field name of the resource ID - which is used to determine existence - is the resource name plus
	 * "-name". So RoleManager would have an ID field name of "role-name".
	 *
	 * @return
	 */
	protected String getIdFieldName() {
		return getResourceName() + "-name";
	}

	protected String getResourceId(String payload) {
		return payloadParser.getPayloadFieldValue(payload, getIdFieldName());
	}

	protected ResponseEntity<String> putPayload(ManageClient client, String path, String payload) {
		boolean requiresSecurityUser = useSecurityUser(payload);
		try {
			if (payloadParser.isJsonPayload(payload)) {
				return requiresSecurityUser ? client.putJsonAsSecurityUser(path, payload) : client.putJson(path, payload);
			}
			return requiresSecurityUser ? client.putXmlAsSecurityUser(path, payload) : client.putXml(path, payload);
		} catch (RuntimeException ex) {
			logRequestBodyToAssistWithDebugging("PUT", path, payload);
			throw ex;
		}
	}

	protected ResponseEntity<String> postPayload(ManageClient client, String path, String payload) {
		boolean requiresSecurityUser = useSecurityUser(payload);
		try {
			if (payloadParser.isJsonPayload(payload)) {
				return requiresSecurityUser ? client.postJsonAsSecurityUser(path, payload) : client.postJson(path, payload);
			}
			return requiresSecurityUser ? client.postXmlAsSecurityUser(path, payload) : client.postXml(path, payload);
		} catch (RuntimeException ex) {
			logRequestBodyToAssistWithDebugging("POST", path, payload);
			throw ex;
		}
	}

	protected void logRequestBodyToAssistWithDebugging(String httpMethod, String path, String payload) {
		if (payloadContainsSensitiveValues(payload)) {
			logger.error(format("Error occurred while sending %s request to %s; not logging request body to avoid leaking sensitive values.",
				httpMethod, path));
		} else {
			logger.error(format("Error occurred while sending %s request to %s; logging request body to assist with debugging: %s",
				httpMethod, path, payload));
		}
	}

	protected static boolean payloadContainsSensitiveValues(String payload) {
		// Errs on the side of assuming a sensitive value is present based on specific strings. Does not attempt to
		// parse the payload to determine if a sensitive field is actually present by accounting for the format, which
		// would necessarily need to account for XML namespace prefixes.
		return payload != null && (payload.contains("pkey") ||
			payload.contains("PRIVATE KEY") ||
			payload.contains("password") ||
			payload.contains("passphrase") ||
			payload.contains("secret-key") ||
			payload.contains("storage-key") ||
			payload.contains("\\u")
		);
	}
}
