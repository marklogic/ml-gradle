/*
 * Copyright (c) 2015-2026 Progress Software Corporation and/or its subsidiaries or affiliates. All Rights Reserved.
 */
package com.marklogic.appdeployer.command.security;

import com.marklogic.appdeployer.command.AbstractManageResourceTest;
import com.marklogic.appdeployer.command.Command;
import com.marklogic.mgmt.api.API;
import com.marklogic.mgmt.api.security.User;
import com.marklogic.mgmt.resource.ResourceManager;
import com.marklogic.mgmt.resource.security.UserManager;
import com.marklogic.rest.util.Fragment;
import nl.altindag.log.LogCaptor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.HttpClientErrorException;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class ManageUsersTest extends AbstractManageResourceTest {

	@BeforeEach
	public void setup() {
		appConfig.getCustomTokens().put("CUSTOM_TOKEN_FOR_JOHN_DESCRIPTION", "This was set via a custom token");
	}

	@Override
	protected ResourceManager newResourceManager() {
		return new UserManager(manageClient);
	}

	@Override
	protected Command newCommand() {
		return new DeployUsersCommand();
	}

	@Override
	protected String[] getResourceNames() {
		return new String[]{"sample-app-jane", "sample-app-john"};
	}

	@Override
	protected void afterResourcesCreated() {
		UserManager mgr = new UserManager(manageClient);
		Fragment f = mgr.getAsXml("sample-app-john");
		assertEquals("This was set via a custom token", f.getElementValue("/msec:user-default/msec:description"));
	}

	@Test
	void invalidRoleAndPayloadShouldNotBeLogged() {
		User user = new User(new API(manageClient), "this-will-fail");
		user.setPassword("something");
		user.setRole(Arrays.asList("not-a-valid-role"));

		verifyRequestBodyIsNotLoggedOnFailure(user.getJson());
	}

	@Test
	void userWithoutPasswordDoesHaveInvalidRequestBodyLogged() {
		User user = new User(new API(manageClient), "this-will-fail");
		user.setRole(Arrays.asList("not-a-valid-role"));

		try (LogCaptor logCaptor = LogCaptor.forName(UserManager.class.getName())) {
			try {
				new UserManager(manageClient).save(user.getJson());
				fail("The save call should have failed because the user doesn't have a password");
			} catch (HttpClientErrorException ex) {
				assertEquals(1, logCaptor.getErrorLogs().size(), "Expecting 1 message about not logging the request body");
				String message = logCaptor.getErrorLogs().get(0);
				assertTrue(message.startsWith("Error occurred while sending POST request to /manage/v2/users; logging request body to assist with debugging"),
					"The message can contain the request body since the user JSON does not have a password in it; actual message: " + message);
			}
		}
	}

	@Test
	void xmlUserWithPasswordDoesNotHaveRequestBodyLogged() {
		String payload = """
				<user-properties xmlns="http://marklogic.com/manage">
					<user-name>this-will-fail</user-name>
					<password>something</password>
					<roles>
						<role>invalid-role</role>
					</roles>
				</user-properties>
			""";

		verifyRequestBodyIsNotLoggedOnFailure(payload);
	}

	@Test
	void namespacedXmlUserWithPasswordDoesNotHaveRequestBodyLogged() {
		String payload = """
				<manage:user-properties xmlns:manage="http://marklogic.com/manage">
					<manage:user-name>this-will-fail</manage:user-name>
					<manage:password>something</manage:password>
					<manage:roles>
						<manage:role>invalid-role</manage:role>
					</manage:roles>
				</manage:user-properties>
			""";

		verifyRequestBodyIsNotLoggedOnFailure(payload);
	}
	private void verifyRequestBodyIsNotLoggedOnFailure(final String payloadWithInvalidRole) {
		try (LogCaptor logCaptor = LogCaptor.forName(UserManager.class.getName())) {
			try {
				new UserManager(manageClient).save(payloadWithInvalidRole);
				fail("The save call should have failed due to an invalid role");
			} catch (HttpClientErrorException ex) {
				assertEquals(1, logCaptor.getErrorLogs().size(), "Expecting 1 message about not logging the request body");
				String message = logCaptor.getErrorLogs().get(0);
				assertEquals("Error occurred while sending POST request to /manage/v2/users; not logging request body to avoid leaking sensitive values.", message);
			}
		}
	}
}
