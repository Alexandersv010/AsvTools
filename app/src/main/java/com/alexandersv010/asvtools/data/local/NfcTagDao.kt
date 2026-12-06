package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.alexandersv010.asvtools.data.local.entity.NfcTagEntity
import kotlinx.coroutines.flow.Flow

/** Acceso al historial de etiquetas NFC. */
@Dao
interface NfcTagDao {

    @Insert
    suspend fun insert(tag: NfcTagEntity): Long

    /** Etiquetas de la más reciente a la más antigua. */
    @Query("SELECT * FROM nfc_tags ORDER BY timestamp DESC")
    fun observeTags(): Flow<List<NfcTagEntity>>

    /** Solo la última etiqueta guardada (estado del hub), o null si no hay ninguna. */
    @Query("SELECT * FROM nfc_tags ORDER BY timestamp DESC LIMIT 1")
    fun observeLatestTag(): Flow<NfcTagEntity?>

    /** Una etiqueta concreta, o null si ya no existe. */
    @Query("SELECT * FROM nfc_tags WHERE id = :tagId")
    suspend fun getTag(tagId: Long): NfcTagEntity?

    /** Borra una etiqueta concreta. */
    @Query("DELETE FROM nfc_tags WHERE id = :tagId")
    suspend fun deleteTag(tagId: Long)

    /** Marca una etiqueta escrita como ya no escribible (tras bloquearla). */
    @Query("UPDATE nfc_tags SET isWritable = 0 WHERE id = :tagId")
    suspend fun markNotWritable(tagId: Long)

    /** Borra todo el historial. */
    @Query("DELETE FROM nfc_tags")
    suspend fun deleteAll()
}
