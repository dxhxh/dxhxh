package com.example.guandanassistant.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * 游戏记录 DAO - 支持完整的牌谱记录和复盘功能
 */
@Dao
interface GameRecordDao {
    
    // ==================== Game 相关操作 ====================
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGame(game: GameEntity): Long
    
    @Update
    suspend fun updateGame(game: GameEntity)
    
    @Delete
    suspend fun deleteGame(game: GameEntity)
    
    @Query("SELECT * FROM games ORDER BY startTime DESC")
    fun getAllGames(): Flow<List<GameEntity>>
    
    @Query("SELECT * FROM games WHERE id = :gameId")
    suspend fun getGameById(gameId: Long): GameEntity?
    
    @Query("SELECT * FROM games WHERE startTime >= :timestamp ORDER BY startTime DESC")
    fun getGamesAfter(timestamp: Long): Flow<List<GameEntity>>
    
    @Query("DELETE FROM games")
    suspend fun deleteAllGames()
    
    // ==================== PlayRecord 相关操作 ====================
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlayRecord(record: PlayRecordEntity): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlayRecords(records: List<PlayRecordEntity>): List<Long>
    
    @Query("SELECT * FROM play_records WHERE gameId = :gameId ORDER BY playOrder ASC")
    fun getPlayRecordsByGame(gameId: Long): Flow<List<PlayRecordEntity>>
    
    @Query("SELECT * FROM play_records WHERE gameId = :gameId ORDER BY playOrder ASC")
    suspend fun getPlayRecordsByGameSync(gameId: Long): List<PlayRecordEntity>
    
    @Query("SELECT * FROM play_records WHERE playerId = :playerId ORDER BY timestamp DESC")
    fun getPlaysByPlayer(playerId: Int): Flow<List<PlayRecordEntity>>
    
    @Query("DELETE FROM play_records WHERE gameId = :gameId")
    suspend fun deletePlaysByGame(gameId: Long)
    
    @Query("DELETE FROM play_records")
    suspend fun deleteAllPlayRecords()
    
    // ==================== 统计查询 ====================
    
    @Query("SELECT COUNT(*) FROM games")
    suspend fun getTotalGameCount(): Int
    
    @Query("SELECT COUNT(*) FROM play_records WHERE gameId = :gameId")
    suspend fun getPlayCountByGame(gameId: Long): Int
    
    @Query("SELECT * FROM play_records WHERE cardType = :cardType ORDER BY timestamp DESC LIMIT 50")
    fun getPlaysByCardType(cardType: Int): Flow<List<PlayRecordEntity>>
    
    @Query("""
        SELECT playerId, COUNT(*) as winCount 
        FROM games 
        WHERE winnerId = playerId 
        GROUP BY playerId
    """)
    suspend fun getWinStats(): Map<Int, Int>
    
    // ==================== 导出功能 ====================
    
    @Query("""
        SELECT g.*, 
               (SELECT COUNT(*) FROM play_records WHERE gameId = g.id) as totalPlays
        FROM games g 
        ORDER BY g.startTime DESC
    """)
    suspend fun getGamesWithPlayCount(): List<GameWithPlayCount>
}

/**
 * 游戏实体 - 记录一局完整的游戏
 */
@Entity(tableName = "games")
data class GameEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    
    // 游戏开始时间
    val startTime: Long = System.currentTimeMillis(),
    
    // 游戏结束时间
    val endTime: Long? = null,
    
    // 获胜者 ID (0=自己，1=对家，2=上家，3=下家)
    val winnerId: Int = -1,
    
    // 级牌（逢人配）
    val levelCard: Int = 2,
    
    // 是否为主牌方
    val isTrumpSide: Boolean = false,
    
    // 备注
    val note: String = ""
)

/**
 * 出牌记录实体 - 记录每一次出牌
 */
@Entity(
    tableName = "play_records",
    indices = [
        Index(value = ["gameId"]),
        Index(value = ["playerId"]),
        Index(value = ["timestamp"])
    ]
)
data class PlayRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    
    // 所属游戏 ID
    val gameId: Long,
    
    // 出牌顺序
    val playOrder: Int,
    
    // 出牌玩家 ID (0=自己，1=对家，2=上家，3=下家)
    val playerId: Int,
    
    // 出的牌（JSON 格式存储，如 "[{\"rank\":14,\"suit\":2}]"）
    val cardsJson: String,
    
    // 牌型（参考 CardType 枚举值）
    val cardType: Int,
    
    // 主点数
    val mainRank: Int,
    
    // 出牌时间戳
    val timestamp: Long = System.currentTimeMillis(),
    
    // 是否为建议出牌
    val isSuggested: Boolean = false,
    
    // 是否实际打出
    val isActualPlay: Boolean = true
)

/**
 * 游戏与出牌数统计
 */
data class GameWithPlayCount(
    val id: Long,
    val startTime: Long,
    val endTime: Long?,
    val winnerId: Int,
    val levelCard: Int,
    val isTrumpSide: Boolean,
    val note: String,
    val totalPlays: Int
)