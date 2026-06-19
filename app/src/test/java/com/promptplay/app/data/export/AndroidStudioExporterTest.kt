package com.promptplay.app.data.export

import android.content.Context
import android.content.res.AssetManager
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.ZipFile

class AndroidStudioExporterTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var context: Context
    private lateinit var assetManager: AssetManager
    private lateinit var exporter: AndroidStudioExporter

    @Before
    fun setup() {
        context = mockk()
        assetManager = mockk()
        every { context.assets } returns assetManager
        exporter = AndroidStudioExporter(context)
    }

    @Test
    fun `exportProject creates valid zip with template and game files`() = runTest {
        // Mock template files
        every { assetManager.list("export-template") } returns arrayOf("build.gradle.kts", "app")
        every { assetManager.list("export-template/build.gradle.kts") } returns null
        every { assetManager.open("export-template/build.gradle.kts") } returns ByteArrayInputStream("template build script".toByteArray())

        every { assetManager.list("export-template/app") } returns arrayOf("src")
        every { assetManager.list("export-template/app/src") } returns arrayOf("main")
        every { assetManager.list("export-template/app/src/main") } returns arrayOf("AndroidManifest.xml")
        every { assetManager.list("export-template/app/src/main/AndroidManifest.xml") } returns null
        every { assetManager.open("export-template/app/src/main/AndroidManifest.xml") } returns ByteArrayInputStream("template manifest".toByteArray())

        // Also mock the empty returns so the exporter treats them as files
        every { assetManager.open("export-template/app") } throws Exception()
        every { assetManager.open("export-template/app/src") } throws Exception()
        every { assetManager.open("export-template/app/src/main") } throws Exception()

        // Create mock game folder
        val gameFolder = tempFolder.newFolder("game")
        File(gameFolder, "manifest.json").writeText("{ \"name\": \"My Game\" }")
        val scriptsFolder = File(gameFolder, "scripts")
        scriptsFolder.mkdirs()
        File(scriptsFolder, "main.js").writeText("console.log('hello');")

        // Output ZIP
        val outputZip = tempFolder.newFile("output.zip")

        val result = exporter.exportProject(gameFolder, outputZip)
        assertTrue("Export should be successful", result.isSuccess)

        // Verify ZIP contents
        val zipFile = ZipFile(outputZip)
        val entries = zipFile.entries().toList().map { it.name }
        
        // Template entries
        assertTrue("Should contain build.gradle.kts", entries.contains("build.gradle.kts"))
        assertTrue("Should contain AndroidManifest.xml", entries.contains("app/src/main/AndroidManifest.xml"))
        
        // Game entries
        assertTrue("Should contain game manifest.json", entries.contains("app/src/main/assets/game/manifest.json"))
        assertTrue("Should contain game main.js", entries.contains("app/src/main/assets/game/scripts/main.js"))
    }
}
