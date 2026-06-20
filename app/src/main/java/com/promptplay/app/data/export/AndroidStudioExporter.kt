package com.promptplay.app.data.export

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AndroidStudioExporter(private val context: Context) {
    /**
     * Exports a game as an Android Studio project ZIP.
     * 
     * @param gameFolder The local directory containing the generated game's files (manifest, scripts, assets).
     * @param outputZipFile The destination ZIP file to write.
     * @return Result indicating success or failure.
     */
    suspend fun exportProject(
        gameFolder: File, 
        outputZipFile: File,
        onProgress: suspend (Float) -> Unit = {}
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val tempFile = File(outputZipFile.parentFile, "${outputZipFile.name}.tmp")
        try {
            onProgress(0.1f)
            outputZipFile.parentFile?.mkdirs()
            ZipOutputStream(FileOutputStream(tempFile)).use { zos ->
                // Phase 1: Copy export-template/ from assets
                val assetManager = context.assets
                val templateRoot = "export-template"
                
                fun copyAssetFolder(path: String) {
                    val assets = assetManager.list(path) ?: emptyArray()
                    if (assets.isEmpty()) {
                        // It's a file (assetManager.list returns empty for files)
                        val relativePath = path.substringAfter("$templateRoot/")
                        if (relativePath.isNotEmpty() && path != templateRoot) {
                            try {
                                assetManager.open(path).use { inputStream ->
                                    zos.putNextEntry(ZipEntry(relativePath))
                                    inputStream.copyTo(zos)
                                    zos.closeEntry()
                                }
                            } catch (e: Exception) {
                                // Path is a directory (or empty directory), do not open as file
                            }
                        }
                    } else {
                        // It's a directory
                        for (asset in assets) {
                            val newPath = if (path.isEmpty()) asset else "$path/$asset"
                            // Handle cases where a file might have been mistakenly listed as directory
                            // but actually we know Android's AssetManager is weird.
                            // To be safe, try to see if it's a file by opening it
                            var isFile = false
                            try {
                                assetManager.open(newPath).close()
                                isFile = true
                            } catch (e: Exception) {
                                // It's a directory
                            }
                            
                            if (isFile) {
                                val relativePath = newPath.substringAfter("$templateRoot/")
                                if (relativePath.isNotEmpty() && newPath != templateRoot) {
                                    zos.putNextEntry(ZipEntry(relativePath))
                                    assetManager.open(newPath).use { inputStream ->
                                        inputStream.copyTo(zos)
                                    }
                                    zos.closeEntry()
                                }
                            } else {
                                copyAssetFolder(newPath)
                            }
                        }
                    }
                }
                
                copyAssetFolder(templateRoot)
                onProgress(0.5f)
                
                // Inject GitHub Actions workflow
                val workflowYaml = GitHubActionsExporter.generateWorkflowYaml()
                val workflowEntry = ZipEntry(".github/workflows/build-game.yml")
                zos.putNextEntry(workflowEntry)
                zos.write(workflowYaml.toByteArray())
                zos.closeEntry()
                
                // Phase 2: Inject Game Content
                if (gameFolder.exists() && gameFolder.isDirectory) {
                    gameFolder.walkTopDown().forEach { file ->
                        if (file.isFile) {
                            val relativePath = file.relativeTo(gameFolder).path
                            // Mapped to app/src/main/assets/game/<relative_game_path>
                            val entryPath = "app/src/main/assets/game/$relativePath"
                            zos.putNextEntry(ZipEntry(entryPath))
                            file.inputStream().use { inputStream ->
                                inputStream.copyTo(zos)
                            }
                            zos.closeEntry()
                        }
                    }
                }
            }
            if (outputZipFile.exists()) {
                outputZipFile.delete()
            }
            if (!tempFile.renameTo(outputZipFile)) {
                throw java.io.IOException("Failed to rename temporary export file to target")
            }
            onProgress(1.0f)
            Result.success(Unit)
        } catch (e: Exception) {
            if (tempFile.exists()) {
                tempFile.delete()
            }
            Result.failure(e)
        }
    }
}
