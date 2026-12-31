/*
 * Copyright (c) 2015-2026 Progress Software Corporation and/or its subsidiaries or affiliates. All Rights Reserved.
 */
package com.marklogic.gradle.task.client

import com.marklogic.appdeployer.AppConfig
import com.marklogic.appdeployer.ConfigDir
import org.gradle.api.Project
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

import static org.junit.jupiter.api.Assertions.assertEquals
import static org.junit.jupiter.api.Assertions.assertTrue

class PrepareBundlesTaskTest {

	@TempDir
	Path tempDir

	private static File createZip(Path target, Map<String, String> entries) {
		try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(target))) {
			entries.each { String entryPath, String content ->
				zos.putNextEntry(new ZipEntry(entryPath))
				zos.write(content.getBytes(StandardCharsets.UTF_8))
				zos.closeEntry()
			}
		}
		return target.toFile()
	}

	private Project newProjectWithAppConfig(AppConfig appConfig) {
		Project project = ProjectBuilder.builder()
			.withProjectDir(tempDir.resolve("project").toFile())
			.build()
		project.extensions.extraProperties.set("mlAppConfig", appConfig)
		return project
	}

	private AppConfig newAppConfigWithExistingPaths() {
		AppConfig appConfig = new AppConfig()
		appConfig.setConfigDirs([new ConfigDir(tempDir.resolve("existing-config").toFile())])
		appConfig.setModulePaths([tempDir.resolve("existing-modules").toFile().absolutePath])
		appConfig.getDataConfig().setDataPaths([tempDir.resolve("existing-data").toFile().absolutePath])
		appConfig.getPluginConfig().setPluginPaths([tempDir.resolve("existing-plugins").toFile().absolutePath])
		appConfig.setSchemaPaths([tempDir.resolve("existing-schemas").toFile().absolutePath])
		return appConfig
	}

	@Test
	void extractsSingleBundleAndPrependsAppConfigPaths() {
		AppConfig appConfig = newAppConfigWithExistingPaths()
		Project project = newProjectWithAppConfig(appConfig)
		project.configurations.create("mlBundle")

		File zip = createZip(tempDir.resolve("bundle-a.zip"), [
			"bundle-a/ml-config/databases/content-database.json": '{"database-name":"test"}',
			"bundle-a/ml-modules/root/mod.xqy"                  : "xquery version '1.0-ml'; 1",
			"bundle-a/ml-data/doc.json"                         : '{"hello":"world"}',
			"bundle-a/ml-plugins/plugin.xqy"                    : "xquery version '1.0-ml'; 2",
			"bundle-a/ml-schemas/schema.xsd"                    : "<xs:schema xmlns:xs='http://www.w3.org/2001/XMLSchema'/>"
		])
		project.dependencies.add("mlBundle", project.files(zip))

		PrepareBundlesTask task = project.tasks.register("mlPrepareBundles", PrepareBundlesTask).get()
		task.prepareBundles()

		File extractedRoot = new File(project.projectDir, "build/mlBundle/bundle-a")
		assertTrue(new File(extractedRoot, "ml-config/databases/content-database.json").exists())
		assertTrue(new File(extractedRoot, "ml-modules/root/mod.xqy").exists())
		assertEquals("{\"hello\":\"world\"}", new File(extractedRoot, "ml-data/doc.json").getText("UTF-8"))

		assertEquals(2, appConfig.getConfigDirs().size())
		assertEquals(new File(extractedRoot, "ml-config").absolutePath, appConfig.getConfigDirs()[0].getBaseDir().absolutePath)
		assertEquals(tempDir.resolve("existing-config").toFile().absolutePath, appConfig.getConfigDirs()[1].getBaseDir().absolutePath)

		assertEquals(new File(extractedRoot, "ml-modules").absolutePath, appConfig.getModulePaths()[0])
		assertEquals(tempDir.resolve("existing-modules").toFile().absolutePath, appConfig.getModulePaths()[1])

		assertEquals(new File(extractedRoot, "ml-data").absolutePath, appConfig.getDataConfig().getDataPaths()[0])
		assertEquals(tempDir.resolve("existing-data").toFile().absolutePath, appConfig.getDataConfig().getDataPaths()[1])

		assertEquals(new File(extractedRoot, "ml-plugins").absolutePath, appConfig.getPluginConfig().getPluginPaths()[0])
		assertEquals(tempDir.resolve("existing-plugins").toFile().absolutePath, appConfig.getPluginConfig().getPluginPaths()[1])

		assertEquals(new File(extractedRoot, "ml-schemas").absolutePath, appConfig.getSchemaPaths()[0])
		assertEquals(tempDir.resolve("existing-schemas").toFile().absolutePath, appConfig.getSchemaPaths()[1])
	}

	@Test
	void overwritesDuplicateEntriesAcrossMultipleBundles() {
		AppConfig appConfig = newAppConfigWithExistingPaths()
		Project project = newProjectWithAppConfig(appConfig)
		project.configurations.create("mlBundle")

		File zip1 = createZip(tempDir.resolve("bundle-1.zip"), [
			"shared/ml-modules/common.xqy": "from-bundle-1",
			"shared/ml-modules/only-1.xqy": "only-in-1"
		])
		File zip2 = createZip(tempDir.resolve("bundle-2.zip"), [
			"shared/ml-modules/common.xqy": "from-bundle-2",
			"shared/ml-modules/only-2.xqy": "only-in-2"
		])
		project.dependencies.add("mlBundle", project.files(zip1, zip2))

		PrepareBundlesTask task = project.tasks.register("mlPrepareBundles", PrepareBundlesTask).get()
		task.prepareBundles()

		File modulesDir = new File(project.projectDir, "build/mlBundle/shared/ml-modules")
		assertEquals("from-bundle-2", new File(modulesDir, "common.xqy").getText("UTF-8"))
		assertEquals("only-in-1", new File(modulesDir, "only-1.xqy").getText("UTF-8"))
		assertEquals("only-in-2", new File(modulesDir, "only-2.xqy").getText("UTF-8"))
	}

	@Test
	void doesNothingWhenMlBundleConfigurationMissing() {
		AppConfig appConfig = newAppConfigWithExistingPaths()
		Project project = newProjectWithAppConfig(appConfig)

		PrepareBundlesTask task = project.tasks.register("mlPrepareBundles", PrepareBundlesTask).get()
		task.prepareBundles()

		assertEquals(1, appConfig.getConfigDirs().size())
		assertEquals(1, appConfig.getModulePaths().size())
	}

	@Test
	void doesNothingWhenMlBundleConfigurationEmpty() {
		AppConfig appConfig = newAppConfigWithExistingPaths()
		Project project = newProjectWithAppConfig(appConfig)
		project.configurations.create("mlBundle")

		PrepareBundlesTask task = project.tasks.register("mlPrepareBundles", PrepareBundlesTask).get()
		task.prepareBundles()

		assertEquals(1, appConfig.getConfigDirs().size())
		assertEquals(1, appConfig.getModulePaths().size())
	}
}
