package com.tutoria.app.memoria

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert

@Entity(tableName = "alumno")
data class AlumnoFila(
    @PrimaryKey val id: Int = 1,
    val idioma: String,
    val nivel: String,
    val escenario: String
)

@Entity(tableName = "sesion")
data class SesionFila(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val idioma: String,
    val nivel: String,
    val escenario: String,
    val inicio: Long,
    val fin: Long? = null,
    val resumen: String? = null
)

@Entity(
    tableName = "turno",
    foreignKeys = [ForeignKey(SesionFila::class, ["id"], ["sesionId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("sesionId")]
)
data class TurnoFila(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sesionId: Long,
    val alumno: String,
    val tutor: String
)

@Entity(
    tableName = "error",
    foreignKeys = [ForeignKey(SesionFila::class, ["id"], ["sesionId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("sesionId")]
)
data class ErrorFila(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sesionId: Long,
    val original: String,
    val corregido: String,
    val explicacion: String?,
    val categoria: String
)

@Entity(tableName = "recuerdo", indices = [Index("texto", unique = true)])
data class RecuerdoFila(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val texto: String,
    val creado: Long
)

data class ConteoCategoria(val categoria: String, val total: Int)

@Dao
interface TutorDao {
    @Query("SELECT * FROM alumno WHERE id = 1")
    suspend fun alumno(): AlumnoFila?

    @Upsert
    suspend fun guardarAlumno(alumno: AlumnoFila)

    @Insert
    suspend fun crearSesion(sesion: SesionFila): Long

    @Query("UPDATE sesion SET fin = :fin, resumen = :resumen WHERE id = :id")
    suspend fun cerrarSesion(id: Long, fin: Long, resumen: String?)

    @Insert
    suspend fun guardarTurno(turno: TurnoFila)

    @Insert
    suspend fun guardarError(error: ErrorFila)

    @Query("SELECT * FROM error WHERE sesionId = :sesionId ORDER BY id")
    suspend fun erroresDe(sesionId: Long): List<ErrorFila>

    @Query(
        "SELECT e.categoria AS categoria, COUNT(*) AS total FROM error e " +
            "JOIN sesion s ON s.id = e.sesionId WHERE s.idioma = :idioma " +
            "GROUP BY e.categoria ORDER BY total DESC LIMIT 3"
    )
    suspend fun erroresFrecuentes(idioma: String): List<ConteoCategoria>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun guardarRecuerdos(recuerdos: List<RecuerdoFila>)

    @Query("SELECT texto FROM recuerdo ORDER BY id DESC LIMIT :limite")
    suspend fun recuerdos(limite: Int): List<String>

    @Query("DELETE FROM recuerdo WHERE id NOT IN (SELECT id FROM recuerdo ORDER BY id DESC LIMIT :limite)")
    suspend fun podarRecuerdos(limite: Int)

    @Query("DELETE FROM recuerdo")
    suspend fun borrarRecuerdos()
}

@Database(
    entities = [AlumnoFila::class, SesionFila::class, TurnoFila::class, ErrorFila::class, RecuerdoFila::class],
    version = 1,
    exportSchema = false
)
abstract class BaseDatos : RoomDatabase() {
    abstract fun dao(): TutorDao

    companion object {
        fun crear(context: Context): BaseDatos =
            Room.databaseBuilder(context, BaseDatos::class.java, "tutoria.db").build()
    }
}
