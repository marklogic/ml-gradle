/*
 * Copyright (c) 2015-2025 Progress Software Corporation and/or its subsidiaries or affiliates. All Rights Reserved.
 */
package com.marklogic.gradle.task.cluster

import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

import com.marklogic.appdeployer.command.admin.SetSslFipsEnabledCommand
import com.marklogic.gradle.task.MarkLogicTask

@DisableCachingByDefault(because = "Modifies the state of a MarkLogic server")
class DisableSslFipsTask extends MarkLogicTask {

    @TaskAction
    void disableSslFips() {
        new SetSslFipsEnabledCommand(false).execute(getCommandContext())
    }
}
