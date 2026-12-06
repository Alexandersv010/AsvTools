package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.entity.NfcTagEntity
import kotlinx.coroutines.flow.Flow

/** Repositorio del historial de etiquetas NFC. */
interface NfcTagRepository {

    /** Etiquetas de la más reciente a la más antigua. */
    fun observeTags(): Flow<List<NfcTagEntity>>

    /** Solo la última etiqueta guardada, o null si no hay ninguna. */
    fun observeLatestTag(): Flow<NfcTagEntity?>

    /** Una etiqueta concreta, o null si no existe. */
    suspend fun getTag(tagId: Long): NfcTagEntity?

    /** Guarda una etiqueta y devuelve su id. */
    suspend fun saveTag(tag: NfcTagEntity): Long

    /** Marca una etiqueta escrita como ya no escribible (tras bloquearla). */
    suspend fun markNotWritable(tagId: Long)

    /** Borra una etiqueta concreta. */
    suspend fun deleteTag(tagId: Long)

    /** Borra todo el historial. */
    suspend fun deleteAll()
}
