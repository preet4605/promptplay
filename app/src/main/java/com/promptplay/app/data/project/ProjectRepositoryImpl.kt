package com.promptplay.app.data.project

import com.promptplay.app.domain.model.GameProject
import com.promptplay.app.domain.model.GameProjectSummary
import com.promptplay.app.domain.model.ProjectManifest
import com.promptplay.app.domain.model.ProjectSession
import com.promptplay.app.domain.repository.ProjectRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class ProjectRepositoryImpl(
    private val baseDir: File,
    private val cacheDir: File,
    private val json: Json = Json { ignoreUnknownKeys = true; isLenient = true }
) : ProjectRepository {

    private val projectsDir = File(baseDir, "projects").apply { mkdirs() }
    private val activeProjectsDir = File(cacheDir, "active_projects").apply { mkdirs() }

    override suspend fun saveProject(projectDir: File, projectId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(projectDir.exists() && projectDir.isDirectory) { "Project directory must exist" }
            
            val projectFile = File(projectsDir, "$projectId.game")
            ZipOutputStream(FileOutputStream(projectFile)).use { zos ->
                projectDir.walkTopDown().forEach { file ->
                    if (file.isFile) {
                        val entryName = file.relativeTo(projectDir).path.replace('\\', '/')
                        zos.putNextEntry(ZipEntry(entryName))
                        FileInputStream(file).use { fis ->
                            fis.copyTo(zos)
                        }
                        zos.closeEntry()
                    }
                }
            }
        }
    }

    override suspend fun loadProject(projectId: String): Result<GameProject> = withContext(Dispatchers.IO) {
        runCatching {
            val projectFile = File(projectsDir, "$projectId.game")
            require(projectFile.exists()) { "Project file not found: $projectId" }

            val targetDir = File(activeProjectsDir, projectId)
            if (targetDir.exists()) {
                targetDir.deleteRecursively()
            }
            targetDir.mkdirs()

            ZipInputStream(FileInputStream(projectFile)).use { zis ->
                var entry: ZipEntry?
                while (zis.nextEntry.also { entry = it } != null) {
                    val file = File(targetDir, entry!!.name)
                    if (!file.canonicalPath.startsWith(targetDir.canonicalPath + File.separator)) {
                        throw SecurityException("Zip entry is outside of the target dir")
                    }
                    if (entry!!.isDirectory) {
                        file.mkdirs()
                    } else {
                        file.parentFile?.mkdirs()
                        FileOutputStream(file).use { fos ->
                            zis.copyTo(fos)
                        }
                    }
                    zis.closeEntry()
                }
            }

            val manifestFile = File(targetDir, "manifest.json")
            val sessionFile = File(targetDir, "session.json")

            require(manifestFile.exists()) { "manifest.json missing in project" }
            require(sessionFile.exists()) { "session.json missing in project" }

            val manifest = json.decodeFromString<ProjectManifest>(manifestFile.readText())
            val session = json.decodeFromString<ProjectSession>(sessionFile.readText())

            GameProject(
                id = projectId,
                name = manifest.name,
                manifest = manifest,
                session = session,
                workingDirectory = targetDir
            )
        }
    }

    override suspend fun listProjects(): Result<List<GameProjectSummary>> = withContext(Dispatchers.IO) {
        runCatching {
            val gameFiles = projectsDir.listFiles { _, name -> name.endsWith(".game") } ?: emptyArray()
            
            gameFiles.mapNotNull { file ->
                val projectId = file.nameWithoutExtension
                var manifest: ProjectManifest? = null
                
                try {
                    ZipInputStream(FileInputStream(file)).use { zis ->
                        var entry: ZipEntry?
                        while (zis.nextEntry.also { entry = it } != null) {
                            if (entry!!.name == "manifest.json") {
                                val content = zis.readBytes().decodeToString()
                                manifest = json.decodeFromString<ProjectManifest>(content)
                                break // Stop reading zip after manifest is found
                            }
                            zis.closeEntry()
                        }
                    }
                } catch (e: Exception) {
                    // Ignore parsing errors for individual files to avoid breaking the whole list
                    return@mapNotNull null
                }
                
                manifest?.let {
                    GameProjectSummary(
                        id = projectId,
                        name = it.name,
                        lastModified = file.lastModified(),
                        sizeBytes = file.length(),
                        filePath = file.absolutePath,
                        isPinned = it.isPinned
                    )
                }
            }.sortedByDescending { it.lastModified }
        }
    }

    override suspend fun deleteProject(projectId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val projectFile = File(projectsDir, "$projectId.game")
            if (projectFile.exists()) {
                projectFile.delete()
            }
            
            val targetDir = File(activeProjectsDir, projectId)
            if (targetDir.exists()) {
                targetDir.deleteRecursively()
            }
        }
    }

    override suspend fun duplicateProject(projectId: String, newName: String): Result<GameProjectSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val projectFile = File(projectsDir, "$projectId.game")
            require(projectFile.exists()) { "Source project file not found: $projectId" }

            val newProjectId = UUID.randomUUID().toString()
            val tempExtractDir = File(activeProjectsDir, "temp_duplicate_$newProjectId")
            
            if (tempExtractDir.exists()) tempExtractDir.deleteRecursively()
            tempExtractDir.mkdirs()

            // Unzip to temp dir
            ZipInputStream(FileInputStream(projectFile)).use { zis ->
                var entry: ZipEntry?
                while (zis.nextEntry.also { entry = it } != null) {
                    val file = File(tempExtractDir, entry!!.name)
                    if (!file.canonicalPath.startsWith(tempExtractDir.canonicalPath + File.separator)) {
                        throw SecurityException("Zip entry is outside of the target dir")
                    }
                    if (entry!!.isDirectory) {
                        file.mkdirs()
                    } else {
                        file.parentFile?.mkdirs()
                        FileOutputStream(file).use { fos ->
                            zis.copyTo(fos)
                        }
                    }
                    zis.closeEntry()
                }
            }

            // Update manifest
            val manifestFile = File(tempExtractDir, "manifest.json")
            require(manifestFile.exists()) { "manifest.json missing in source project" }
            
            val oldManifest = json.decodeFromString<ProjectManifest>(manifestFile.readText())
            val newManifest = oldManifest.copy(id = newProjectId, name = newName)
            manifestFile.writeText(json.encodeToString(newManifest))

            // Re-zip
            val newProjectFile = File(projectsDir, "$newProjectId.game")
            ZipOutputStream(FileOutputStream(newProjectFile)).use { zos ->
                tempExtractDir.walkTopDown().forEach { file ->
                    if (file.isFile) {
                        val entryName = file.relativeTo(tempExtractDir).path.replace('\\', '/')
                        zos.putNextEntry(ZipEntry(entryName))
                        FileInputStream(file).use { fis ->
                            fis.copyTo(zos)
                        }
                        zos.closeEntry()
                    }
                }
            }

            // Clean up temp dir
            tempExtractDir.deleteRecursively()

            GameProjectSummary(
                id = newProjectId,
                name = newName,
                lastModified = newProjectFile.lastModified(),
                sizeBytes = newProjectFile.length(),
                filePath = newProjectFile.absolutePath,
                isPinned = newManifest.isPinned
            )
        }
    }

    override suspend fun togglePinProject(projectId: String, isPinned: Boolean): Result<GameProjectSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val projectFile = File(projectsDir, "$projectId.game")
            require(projectFile.exists()) { "Project file not found: $projectId" }

            val tempExtractDir = File(activeProjectsDir, "temp_pin_$projectId")
            if (tempExtractDir.exists()) tempExtractDir.deleteRecursively()
            tempExtractDir.mkdirs()

            ZipInputStream(FileInputStream(projectFile)).use { zis ->
                var entry: ZipEntry?
                while (zis.nextEntry.also { entry = it } != null) {
                    val file = File(tempExtractDir, entry!!.name)
                    if (!file.canonicalPath.startsWith(tempExtractDir.canonicalPath + File.separator)) {
                        throw SecurityException("Zip entry is outside of the target dir")
                    }
                    if (entry!!.isDirectory) {
                        file.mkdirs()
                    } else {
                        file.parentFile?.mkdirs()
                        FileOutputStream(file).use { fos ->
                            zis.copyTo(fos)
                        }
                    }
                    zis.closeEntry()
                }
            }

            val manifestFile = File(tempExtractDir, "manifest.json")
            require(manifestFile.exists()) { "manifest.json missing in project" }
            
            val oldManifest = json.decodeFromString<ProjectManifest>(manifestFile.readText())
            val newManifest = oldManifest.copy(isPinned = isPinned)
            manifestFile.writeText(json.encodeToString(newManifest))

            ZipOutputStream(FileOutputStream(projectFile)).use { zos ->
                tempExtractDir.walkTopDown().forEach { file ->
                    if (file.isFile) {
                        val entryName = file.relativeTo(tempExtractDir).path.replace('\\', '/')
                        zos.putNextEntry(ZipEntry(entryName))
                        FileInputStream(file).use { fis ->
                            fis.copyTo(zos)
                        }
                        zos.closeEntry()
                    }
                }
            }

            tempExtractDir.deleteRecursively()

            GameProjectSummary(
                id = projectId,
                name = newManifest.name,
                lastModified = projectFile.lastModified(),
                sizeBytes = projectFile.length(),
                filePath = projectFile.absolutePath,
                isPinned = newManifest.isPinned
            )
        }
    }
}
