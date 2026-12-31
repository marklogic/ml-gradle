/*
 * Copyright (c) 2015-2025 Progress Software Corporation and/or its subsidiaries or affiliates. All Rights Reserved.
 */
package com.marklogic.gradle.task.databases

import com.marklogic.gradle.task.AbstractConfirmableTask
import com.marklogic.mgmt.resource.databases.DatabaseManager
import org.gradle.api.GradleException
import org.gradle.work.DisableCachingByDefault

@DisableCachingByDefault(because = "Modifies the state of a MarkLogic server")
class DeleteDatabaseTask extends AbstractConfirmableTask {

	@Override
	void executeIfConfirmed() {
		if (project.hasProperty("database")) {
			String db = project.property("database")
			DatabaseManager mgr = new DatabaseManager(getManageClient())
			mgr.setForestDelete(DatabaseManager.DELETE_FOREST_DATA)
			println "Deleting primary and replica forests for database: " + db
			mgr.deleteForestsAndReplicas(db)
			println "Deleting database: " + db
			mgr.deleteByName(db)
			println "Finished deleting database: " + db
		} else {
			throw new GradleException("The property 'database' must be specified")
		}
	}
}
