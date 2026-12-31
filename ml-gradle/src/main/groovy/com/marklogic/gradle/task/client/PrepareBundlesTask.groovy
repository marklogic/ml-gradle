/*
 * Copyright (c) 2015-2026 Progress Software Corporation and/or its subsidiaries or affiliates. All Rights Reserved.
 */
package com.marklogic.gradle.task.client

import com.marklogic.appdeployer.ConfigDir
import com.marklogic.gradle.task.MarkLogicTask
import javax.inject.Inject
import org.apache.commons.io.FileUtils
import org.gradle.api.artifacts.Configuration
import org.gradle.api.file.ArchiveOperations
import org.gradle.api.file.DuplicatesStrategy
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

/**
 * Purpose of this task is to unzip each restApi dependency to the build directory and then register the path of each
 * unzipped directory in AppConfig.modulePaths.
 */
@DisableCachingByDefault(because = "Registers extracted bundle paths in the current build's AppConfig")
abstract class PrepareBundlesTask extends MarkLogicTask {

	@Inject
	protected abstract ArchiveOperations getArchiveOperations()

	@Inject
	protected abstract FileSystemOperations getFileSystemOperations()

	@TaskAction
	void prepareBundles() {
		prepareBundlesForConfiguration("mlBundle")
	}

	void prepareBundlesForConfiguration(configurationName) {
		if (getProject().configurations.find { it.name == configurationName }) {
			Configuration config = getProject().getConfigurations().getAt(configurationName)
			if (config.files) {

				getLogger().info("Found " + configurationName + " configuration, will extract all of its dependencies to build/" + configurationName)

				def buildDir = new File(getProject().getProjectDir(), "build")
				buildDir.mkdirs()
				def bundleDir = new File(buildDir, configurationName)
				try {
					FileUtils.cleanDirectory(bundleDir)
				} catch (Exception e) {
					println "Unable to delete directory: " + bundleDir
				}
				bundleDir.mkdirs()

				for (f in config.files) {
					getFileSystemOperations().copy {
						from(getArchiveOperations().zipTree(f))
						into(bundleDir)
						duplicatesStrategy = DuplicatesStrategy.INCLUDE
					}
				}

				List<ConfigDir> configDirs = getAppConfig().getConfigDirs()
				List<ConfigDir> newConfigDirs = new ArrayList<>()

				List<String> modulePaths = getAppConfig().getModulePaths()
				List<String> newModulePaths = new ArrayList<>()

				List<String> dataPaths = getAppConfig().getDataConfig().getDataPaths()
				List<String> newDataPaths = new ArrayList<>()

				List<String> pluginPaths = getAppConfig().getPluginConfig().getPluginPaths()
				List<String> newPluginPaths = new ArrayList<>()

				List<String> schemaPaths = getAppConfig().getSchemaPaths()
				List<String> newSchemaPaths = new ArrayList<>()

				for (dir in bundleDir.listFiles()) {
					if (dir.isDirectory()) {
						File configDir = new File(dir, "ml-config")
						if (configDir != null && configDir.exists()) {
							newConfigDirs.add(new ConfigDir(configDir))
						}

						File modulesDir = new File(dir, "ml-modules")
						if (modulesDir != null && modulesDir.exists()) {
							newModulePaths.add(modulesDir.getAbsolutePath())
						}

						File dataDir = new File(dir, "ml-data")
						if (dataDir != null && dataDir.exists()) {
							newDataPaths.add(dataDir.getAbsolutePath())
						}

						File pluginsDir = new File(dir, "ml-plugins")
						if (pluginsDir != null && pluginsDir.exists()) {
							newPluginPaths.add(pluginsDir.getAbsolutePath())
						}

						File schemasDir = new File(dir, "ml-schemas")
						if (schemasDir != null && schemasDir.exists()) {
							newSchemaPaths.add(schemasDir.getAbsolutePath())
						}
					}
				}

				// The config paths of the dependencies should be before the original config paths
				getLogger().info("Finished extracting " + configurationName + " dependencies")

				if (!newConfigDirs.isEmpty()) {
					newConfigDirs.addAll(configDirs)
					getAppConfig().setConfigDirs(newConfigDirs)
					getLogger().info("Config paths including mlBundle paths:")
					for (ConfigDir configDir : getAppConfig().getConfigDirs()) {
						getLogger().info(configDir.getBaseDir().getAbsolutePath())
					}
				}

				if (!newModulePaths.isEmpty()) {
					newModulePaths.addAll(modulePaths)
					getAppConfig().setModulePaths(newModulePaths)
					getLogger().info("Module paths including mlBundle paths: " + getAppConfig().getModulePaths())
				}

				if (!newDataPaths.isEmpty()) {
					newDataPaths.addAll(dataPaths)
					getAppConfig().getDataConfig().setDataPaths(newDataPaths)
					getLogger().info("Data paths including mlBundle paths: " + getAppConfig().getDataConfig().getDataPaths())
				}

				if (!newPluginPaths.isEmpty()) {
					newPluginPaths.addAll(pluginPaths)
					getAppConfig().getPluginConfig().setPluginPaths(newPluginPaths)
					getLogger().info("Plugin paths including mlBundle paths: " + getAppConfig().getPluginConfig().getPluginPaths())
				}

				if (!newSchemaPaths.isEmpty()) {
					newSchemaPaths.addAll(schemaPaths)
					getAppConfig().setSchemaPaths(newSchemaPaths)
					getLogger().info("Schema paths including mlBundle paths: " + getAppConfig().getSchemaPaths())
				}
			}
		}
	}

}
