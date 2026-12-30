/*
 * Copyright (c) 2015-2025 Progress Software Corporation and/or its subsidiaries or affiliates. All Rights Reserved.
 */
package com.marklogic.gradle.task.databases

import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

import com.marklogic.gradle.task.MarkLogicTask
import com.marklogic.mgmt.resource.databases.DatabaseManager

@DisableCachingByDefault(because = "Modifies the state of a MarkLogic server")
class SetContentUpdatesAllowedTask extends MarkLogicTask {

    @TaskAction
    void clearModules() {
        if (project.hasProperty("mode")) {
            def mode = project.property("mode")
            println "Setting updates-allowed on each content forest to " + mode
            DatabaseManager mgr = new DatabaseManager(getManageClient())
            mgr.setUpdatesAllowedOnPrimaryForests(getAppConfig().getContentDatabaseName(), mode)
        } else {
            println "To set updates-allowed on each forest in the content database, include the mode parameter e.g. -Pmode=flash-backup"
            return
        }
    }
}
