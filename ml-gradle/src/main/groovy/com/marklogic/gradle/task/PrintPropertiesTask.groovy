/*
 * Copyright (c) 2015-2025 Progress Software Corporation and/or its subsidiaries or affiliates. All Rights Reserved.
 */
package com.marklogic.gradle.task

import com.marklogic.appdeployer.DefaultAppConfigFactory
import com.marklogic.mgmt.DefaultManageConfigFactory
import com.marklogic.mgmt.admin.DefaultAdminConfigFactory
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

@DisableCachingByDefault(because = "Prints information to the console without producing files")
class PrintPropertiesTask extends MarkLogicTask {

	@TaskAction
	void printProperties() {
		DefaultManageConfigFactory manageConfigFactory = getProject().property("mlManageConfigFactory")
		println "\nManage server connection properties"
		for (String name : new TreeSet<>(manageConfigFactory.getPropertyConsumerMap().keySet())) {
			println " - " + name
		}

		DefaultAdminConfigFactory adminConfigFactory = getProject().property("mlAdminConfigFactory")
		println "\nAdmin server connection properties"
		for (String name : new TreeSet<>(adminConfigFactory.getPropertyConsumerMap().keySet())) {
			println " - " + name
		}

		DefaultAppConfigFactory appConfigFactory = getProject().property("mlAppConfigFactory")
		println "\nApplication properties"
		for (String name : new TreeSet<>(appConfigFactory.getPropertyConsumerMap().keySet())) {
			println " - " + name
		}

		println "\nThe Manage server connection properties, Admin server connection properties, and " +
			"application properties are listed above, with each set in alphabetical order. \nFor a list of " +
			"all properties with documentation, see https://github.com/marklogic/ml-gradle/wiki/Property-reference ."
	}
}
