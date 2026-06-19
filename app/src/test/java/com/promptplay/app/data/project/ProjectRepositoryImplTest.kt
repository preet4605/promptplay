package com.promptplay.app.data.project

import com.promptplay.app.domain.model.ProjectManifest
import com.promptplay.app.domain.model.ProjectSession
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.UUID

class ProjectRepositoryImplTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var baseDir: File
    private lateinit var cacheDir: File
    private lateinit var repository: ProjectRepositoryImpl
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Before
    fun setup() {
        baseDir = tempFolder.newFolder("base")
        cacheDir = tempFolder.newFolder("cache")
        repository = ProjectRepositoryImpl(baseDir, cacheDir, json)
    }

    @Test
    fun `save and load project`() = runTest {
        val projectId = UUID.randomUUID().toString()
        val projectDir = tempFolder.newFolder("source_project")
        
        val manifest = ProjectManifest(id = projectId, name = "Test Project")
        val session = ProjectSession(lastOpened = 12345L)
        
        File(projectDir, "manifest.json").writeText(json.encodeToString(manifest))
        File(projectDir, "session.json").writeText(json.encodeToString(session))
        
        val scriptsDir = File(projectDir, "scripts").apply { mkdir() }
        File(scriptsDir, "main.js").writeText("console.log('hello');")
        
        val saveResult = repository.saveProject(projectDir, projectId)
        assertTrue(saveResult.isSuccess)
        
        val loadResult = repository.loadProject(projectId)
        assertTrue(loadResult.isSuccess)
        
        val loadedProject = loadResult.getOrThrow()
        assertEquals("Test Project", loadedProject.name)
        assertEquals(projectId, loadedProject.id)
        assertEquals(12345L, loadedProject.session.lastOpened)
        
        val loadedScript = File(loadedProject.workingDirectory, "scripts/main.js")
        assertTrue(loadedScript.exists())
        assertEquals("console.log('hello');", loadedScript.readText())
    }

    @Test
    fun `list projects`() = runTest {
        val projectId1 = UUID.randomUUID().toString()
        val projectDir1 = tempFolder.newFolder("source_project1")
        File(projectDir1, "manifest.json").writeText(json.encodeToString(ProjectManifest(id = projectId1, name = "Project 1")))
        File(projectDir1, "session.json").writeText(json.encodeToString(ProjectSession(lastOpened = 0L)))
        repository.saveProject(projectDir1, projectId1)

        val projectId2 = UUID.randomUUID().toString()
        val projectDir2 = tempFolder.newFolder("source_project2")
        File(projectDir2, "manifest.json").writeText(json.encodeToString(ProjectManifest(id = projectId2, name = "Project 2")))
        File(projectDir2, "session.json").writeText(json.encodeToString(ProjectSession(lastOpened = 0L)))
        repository.saveProject(projectDir2, projectId2)

        val listResult = repository.listProjects()
        assertTrue(listResult.isSuccess)
        
        val projects = listResult.getOrThrow()
        assertEquals(2, projects.size)
        assertTrue(projects.any { it.name == "Project 1" })
        assertTrue(projects.any { it.name == "Project 2" })
    }

    @Test
    fun `delete project`() = runTest {
        val projectId = UUID.randomUUID().toString()
        val projectDir = tempFolder.newFolder("source_project")
        File(projectDir, "manifest.json").writeText(json.encodeToString(ProjectManifest(id = projectId, name = "To Delete")))
        File(projectDir, "session.json").writeText(json.encodeToString(ProjectSession(lastOpened = 0L)))
        
        repository.saveProject(projectDir, projectId)
        assertTrue(File(baseDir, "projects/$projectId.game").exists())
        
        repository.loadProject(projectId) // Load to create active directory
        assertTrue(File(cacheDir, "active_projects/$projectId").exists())

        val deleteResult = repository.deleteProject(projectId)
        assertTrue(deleteResult.isSuccess)
        
        assertFalse(File(baseDir, "projects/$projectId.game").exists())
        assertFalse(File(cacheDir, "active_projects/$projectId").exists())
    }

    @Test
    fun `duplicate project`() = runTest {
        val projectId = UUID.randomUUID().toString()
        val projectDir = tempFolder.newFolder("source_project")
        File(projectDir, "manifest.json").writeText(json.encodeToString(ProjectManifest(id = projectId, name = "Original")))
        File(projectDir, "session.json").writeText(json.encodeToString(ProjectSession(lastOpened = 0L)))
        
        val scriptsDir = File(projectDir, "scripts").apply { mkdir() }
        File(scriptsDir, "main.js").writeText("console.log('hello');")
        
        repository.saveProject(projectDir, projectId)
        
        val duplicateResult = repository.duplicateProject(projectId, "Duplicated Project")
        assertTrue(duplicateResult.isSuccess)
        
        val duplicateSummary = duplicateResult.getOrThrow()
        assertEquals("Duplicated Project", duplicateSummary.name)
        
        val loadResult = repository.loadProject(duplicateSummary.id)
        assertTrue(loadResult.isSuccess)
        
        val loadedDuplicate = loadResult.getOrThrow()
        assertEquals("Duplicated Project", loadedDuplicate.name)
        assertEquals(duplicateSummary.id, loadedDuplicate.id)
        
        val loadedScript = File(loadedDuplicate.workingDirectory, "scripts/main.js")
        assertTrue(loadedScript.exists())
    }
}
