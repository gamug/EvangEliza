package io.github.gamug.evangeliza.data.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

/** Test helper: the schema that Room exported for [version], as JSON. */
fun exportedSchema(version: Int): JSONObject {
    val path = "schemas/io.github.gamug.evangeliza.data.db.EvangelizaDatabase/$version.json"
    return JSONObject(File(path).readText()).getJSONObject("database")
}

/** Test helper: builds a real database of an old [version] from its exported schema. */
fun createExportedDatabase(context: Context, version: Int, insert: (SQLiteDatabase) -> Unit) {
    val file = context.getDatabasePath("evangeliza.db")
    file.parentFile?.mkdirs()
    val schema = exportedSchema(version)
    SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
        schema.getJSONArray("entities").objects().forEach { entity ->
            val table = entity.getString("tableName")
            val statements = listOf(entity) + entity.optJSONArray("indices")?.objects().orEmpty()
            statements.forEach {
                db.execSQL(it.getString("createSql").replace("\${TABLE_NAME}", table))
            }
        }
        val setup = schema.getJSONArray("setupQueries")
        for (index in 0 until setup.length()) {
            db.execSQL(setup.getString(index))
        }
        insert(db)
        db.version = version
    }
}

fun JSONArray.objects(): List<JSONObject> = (0 until length()).map(::getJSONObject)
