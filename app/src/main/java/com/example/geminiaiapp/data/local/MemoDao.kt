package com.example.geminiaiapp.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface MemoDao {

    @Query("SELECT * FROM voice_memos ORDER BY createdAt DESC")
    fun getAllMemos(): Flow<List<VoiceMemoEntity>>

    @Query("SELECT * FROM voice_memos WHERE id = :memoId")
    fun getMemoById(memoId: Long): Flow<VoiceMemoEntity?>

    @Query("SELECT * FROM action_items WHERE isCompleted = 0")
    fun getAllIncompleteActionItems(): Flow<List<ActionItemEntity>>

    @Query("SELECT * FROM action_items WHERE memoId = :memoId")
    fun getActionItemsForMemo(memoId: Long): Flow<List<ActionItemEntity>>

    @Query("SELECT * FROM action_items WHERE memoId = :memoId")
    suspend fun getActionItemsForMemoSync(memoId: Long): List<ActionItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemo(memo: VoiceMemoEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActionItems(items: List<ActionItemEntity>)

    @Transaction
    suspend fun insertMemoWithActionItems(memo: VoiceMemoEntity, items: List<ActionItemEntity>): Long {
        val memoId = insertMemo(memo)
        val itemsWithMemoId = items.map { it.copy(memoId = memoId) }
        insertActionItems(itemsWithMemoId)
        return memoId
    }

    @Query("UPDATE action_items SET isCompleted = :isCompleted WHERE id = :itemId")
    suspend fun updateActionItemCompletion(itemId: Long, isCompleted: Boolean)

    @Query("DELETE FROM voice_memos WHERE id = :memoId")
    suspend fun deleteMemo(memoId: Long)
}
