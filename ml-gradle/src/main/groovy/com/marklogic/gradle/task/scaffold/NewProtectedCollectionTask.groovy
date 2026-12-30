/*
 * Copyright (c) 2015-2025 Progress Software Corporation and/or its subsidiaries or affiliates. All Rights Reserved.
 */
package com.marklogic.gradle.task.scaffold

import com.marklogic.mgmt.template.security.ProtectedCollectionTemplateBuilder
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

@DisableCachingByDefault(because = "Creates editable files in the project source tree")
class NewProtectedCollectionTask extends NewResourceTask {

	@TaskAction
	void newResource() {
		createResourceFile(new ProtectedCollectionTemplateBuilder())
	}

}
