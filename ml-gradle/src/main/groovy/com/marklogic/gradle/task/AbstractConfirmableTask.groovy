/*
 * Copyright (c) 2015-2025 Progress Software Corporation and/or its subsidiaries or affiliates. All Rights Reserved.
 */
package com.marklogic.gradle.task

import org.gradle.api.GradleException
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

/**
 * Parent class for tasks that benefit from some confirmation in the way of requiring a property named "confirm" to be
 * set to "true". Tasks that can benefit from this simply need to extend this and implement the
 * "executeIfConfirmed" method.
 */
@DisableCachingByDefault(because = "Requires explicit confirmation for each operation")
abstract class AbstractConfirmableTask extends MarkLogicTask {

	@TaskAction
	void executeTask() {
		boolean executed = false
		if (project.hasProperty("confirm")) {
			if ("true".equals(project.property("confirm"))) {
				executed = true
				executeIfConfirmed()
			}
		}

		// Throwing an exception so that any tasks that are run after this task are not executed either
		if (!executed) {
			throw new GradleException("To execute this task, set the 'confirm' property to 'true'; e.g. '-Pconfirm=true'")
		}
	}

	abstract void executeIfConfirmed()
}
