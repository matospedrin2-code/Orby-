package com.example.modules

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File

data class DocumentoEncontrado(
    val nome: String,
    val caminho: String,
    val tamanhoFormatado: String,
    val uri: Uri? = null
)

/**
 * Acesso real e busca de arquivos e documentos no armazenamento do celular.
 */
class DeviceStorageManager(private val context: Context) {

    /**
     * Verifica se o aplicativo possui as permissões necessárias para ler o armazenamento local.
     */
    fun temPermissaoArmazenamento(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun buscarDocumento(nomeBusca: String): List<DocumentoEncontrado> {
        val termo = nomeBusca.trim().lowercase()
        if (termo.isBlank()) return emptyList()

        val resultados = mutableListOf<DocumentoEncontrado>()

        // 1. Busca via MediaStore (arquivos e documentos indexados pelo sistema Android)
        try {
            val projection = arrayOf(
                MediaStore.Files.FileColumns.DISPLAY_NAME,
                MediaStore.Files.FileColumns.DATA,
                MediaStore.Files.FileColumns.SIZE
            )
            val selection = "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ?"
            val selectionArgs = arrayOf("%$termo%")

            context.contentResolver.query(
                MediaStore.Files.getContentUri("external"),
                projection,
                selection,
                selectionArgs,
                null
            )?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME)
                val dataIndex = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATA)
                val sizeIndex = cursor.getColumnIndex(MediaStore.Files.FileColumns.SIZE)

                while (cursor.moveToNext() && resultados.size < 20) {
                    val nome = if (nameIndex >= 0) cursor.getString(nameIndex) ?: "" else ""
                    val data = if (dataIndex >= 0) cursor.getString(dataIndex) ?: "" else ""
                    val size = if (sizeIndex >= 0) cursor.getLong(sizeIndex) else 0L

                    if (nome.isNotBlank()) {
                        resultados.add(
                            DocumentoEncontrado(
                                nome = nome,
                                caminho = data,
                                tamanhoFormatado = formatarTamanho(size)
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {}

        // 2. Busca direta em diretórios comuns de armazenamento do celular (conforme módulo Python Orby)
        val diretorios = listOfNotNull(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM),
            Environment.getExternalStorageDirectory(),
            File("/sdcard/Download"),
            File("/sdcard/Documents"),
            File("/sdcard/Storage"),
            File("/sdcard"),
            File("/storage/emulated/0/Download"),
            File("/storage/emulated/0/Documents"),
            context.getExternalFilesDir(null),
            context.filesDir
        ).filter { it.exists() && it.isDirectory }

        for (dir in diretorios) {
            varrerDiretorio(dir, termo, resultados, maxProfundidade = 3)
            if (resultados.size >= 25) break
        }

        return resultados.distinctBy { it.caminho }
    }

    private fun varrerDiretorio(
        pasta: File,
        termo: String,
        resultados: MutableList<DocumentoEncontrado>,
        maxProfundidade: Int
    ) {
        if (maxProfundidade <= 0 || resultados.size >= 25) return
        try {
            val arquivos = pasta.listFiles() ?: return
            for (arq in arquivos) {
                if (arq.isDirectory && !arq.isHidden) {
                    varrerDiretorio(arq, termo, resultados, maxProfundidade - 1)
                } else if (arq.isFile && arq.name.lowercase().contains(termo)) {
                    resultados.add(
                        DocumentoEncontrado(
                            nome = arq.name,
                            caminho = arq.absolutePath,
                            tamanhoFormatado = formatarTamanho(arq.length())
                        )
                    )
                }
            }
        } catch (_: Exception) {}
    }

    private fun formatarTamanho(bytes: Long): String {
        return when {
            bytes >= 1024 * 1024 -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
            bytes >= 1024 -> String.format("%.1f KB", bytes / 1024.0)
            else -> "$bytes B"
        }
    }

    fun abrirDocumento(caminho: String): Boolean {
        return try {
            val arquivo = File(caminho)
            if (!arquivo.exists()) return false

            val uri = try {
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    arquivo
                )
            } catch (_: Exception) {
                Uri.fromFile(arquivo)
            }

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "*/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
