package com.alexandersv010.asvtools.feature.utilities.duplicates

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * Lee carpetas elegidas con el selector del sistema (SAF) y borra archivos
 * con permiso del árbol concedido por el usuario.
 *
 * No hace falta ningún permiso de almacenamiento: todo va por el
 * `ContentResolver` con las URI que devuelve el selector. La búsqueda se puede
 * cancelar en cualquier momento; como solo lee, cancelar no deja nada a medias.
 */
@Singleton
class DuplicateScanner @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    suspend fun scan(
        treeUris: List<Uri>,
        onProgress: (DuplicateScanProgress) -> Unit,
    ): DuplicateScanOutcome = withContext(Dispatchers.IO) {
        val files = mutableListOf<ScannedFile>()
        var truncated = false

        onProgress(DuplicateScanProgress(DuplicateScanPhase.ENUMERATING, 0, 0))
        for (treeUri in treeUris) {
            if (files.size >= MAX_FILES) {
                truncated = true
                break
            }
            val rootId = DocumentsContract.getTreeDocumentId(treeUri)
            val rootName = rootName(treeUri)
            val folderTruncated = collectFolder(
                treeUri = treeUri,
                parentDocumentId = rootId,
                pathPrefix = rootName,
                out = files,
                onCount = { count ->
                    onProgress(DuplicateScanProgress(DuplicateScanPhase.ENUMERATING, count, 0))
                },
            )
            if (folderTruncated) {
                truncated = true
                break
            }
        }

        // Solo se leen los archivos que comparten tamaño con otro.
        val candidates = DuplicateMath.sizeCandidates(files).flatMap { bucket -> bucket.files }
        val hashes = HashMap<String, String>()
        var done = 0
        onProgress(DuplicateScanProgress(DuplicateScanPhase.HASHING, 0, candidates.size))
        for (file in candidates) {
            currentCoroutineContext().ensureActive()
            val hash = sha256(file.uri)
            if (hash != null) hashes[file.uri] = hash
            done += 1
            if (done % PROGRESS_EVERY == 0 || done == candidates.size) {
                onProgress(DuplicateScanProgress(DuplicateScanPhase.HASHING, done, candidates.size))
            }
        }

        DuplicateScanOutcome(
            filesScanned = files.size,
            hashedCandidates = candidates.size,
            groups = DuplicateMath.groups(files, hashes),
            truncated = truncated,
        )
    }

    /** Borra uno a uno; si uno falla, lo guarda y sigue con el siguiente. */
    suspend fun delete(files: List<ScannedFile>): DeleteOutcome = withContext(Dispatchers.IO) {
        val deleted = mutableListOf<ScannedFile>()
        val failed = mutableListOf<DeleteFailure>()
        val resolver = context.contentResolver
        for (file in files) {
            val ok = try {
                DocumentsContract.deleteDocument(resolver, Uri.parse(file.uri))
            } catch (_: SecurityException) {
                false
            } catch (_: Exception) {
                false
            }
            if (ok) {
                deleted += file
            } else {
                failed += DeleteFailure(file)
            }
        }
        DeleteOutcome(deleted = deleted, failed = failed)
    }

    /** Recorre una carpeta en profundidad y devuelve true si se topó el tope. */
    private suspend fun collectFolder(
        treeUri: Uri,
        parentDocumentId: String,
        pathPrefix: String,
        out: MutableList<ScannedFile>,
        onCount: (Int) -> Unit,
    ): Boolean {
        val resolver = context.contentResolver
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
            treeUri,
            parentDocumentId,
        )
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
        )
        val cursor = try {
            resolver.query(childrenUri, projection, null, null, null)
        } catch (_: Exception) {
            null
        } ?: return false

        cursor.use { query ->
            val idIndex = query.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIndex = query.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeIndex = query.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            val sizeIndex = query.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
            val modifiedIndex = query.getColumnIndex(
                DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            )
            if (idIndex < 0) return false

            while (query.moveToNext()) {
                currentCoroutineContext().ensureActive()
                val documentId = query.getString(idIndex) ?: continue
                val name = if (nameIndex >= 0 && !query.isNull(nameIndex)) {
                    query.getString(nameIndex)
                } else {
                    "Archivo"
                }
                val mime = if (mimeIndex >= 0 && !query.isNull(mimeIndex)) {
                    query.getString(mimeIndex)
                } else {
                    ""
                }
                val path = if (pathPrefix.isEmpty()) name else "$pathPrefix/$name"
                if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                    val nestedTruncated = collectFolder(
                        treeUri = treeUri,
                        parentDocumentId = documentId,
                        pathPrefix = path,
                        out = out,
                        onCount = onCount,
                    )
                    if (nestedTruncated) return true
                } else {
                    if (out.size >= MAX_FILES) return true
                    val size = if (sizeIndex >= 0 && !query.isNull(sizeIndex)) {
                        query.getLong(sizeIndex)
                    } else {
                        0L
                    }
                    val modified = if (modifiedIndex >= 0 && !query.isNull(modifiedIndex)) {
                        query.getLong(modifiedIndex)
                    } else {
                        0L
                    }
                    val documentUri = DocumentsContract.buildDocumentUriUsingTree(
                        treeUri,
                        documentId,
                    )
                    out += ScannedFile(
                        uri = documentUri.toString(),
                        name = name,
                        sizeBytes = size,
                        lastModifiedMillis = modified,
                        path = path,
                    )
                    onCount(out.size)
                }
            }
        }
        return false
    }

    private fun rootName(treeUri: Uri): String {
        val name = try {
            val rootUri = DocumentsContract.buildDocumentUriUsingTree(
                treeUri,
                DocumentsContract.getTreeDocumentId(treeUri),
            )
            context.contentResolver.query(
                rootUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        } catch (_: Exception) {
            null
        }
        return name?.takeIf { text -> text.isNotBlank() } ?: "Carpeta"
    }

    /** SHA-256 en streaming, bloque a bloque; null si el archivo no se puede leer. */
    private suspend fun sha256(uriString: String): String? {
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            val stream = context.contentResolver.openInputStream(Uri.parse(uriString))
                ?: return null
            stream.use { input ->
                val buffer = ByteArray(HASH_BUFFER)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val read = input.read(buffer)
                    if (read < 0) break
                    if (read > 0) digest.update(buffer, 0, read)
                }
            }
            digest.digest().joinToString("") { byte -> "%02x".format(byte) }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        } catch (_: OutOfMemoryError) {
            null
        }
    }

    companion object {
        /** Tope de seguridad para no recorrer una carpeta interminable. */
        const val MAX_FILES = 5_000

        private const val HASH_BUFFER = 64 * 1024
        private const val PROGRESS_EVERY = 8
    }
}
