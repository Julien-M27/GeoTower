package fr.geotower.data.db

import android.database.sqlite.SQLiteDatabase
import java.util.Locale

internal enum class SQLiteAffinity {
    INTEGER,
    TEXT,
    BLOB,
    REAL,
    NUMERIC
}

internal data class TableColumn(
    val name: String,
    val type: String,
    val notNull: Boolean,
    val primaryKeyPosition: Int
)

internal fun runIntegrityCheck(db: SQLiteDatabase): Boolean {
    val cursor = db.rawQuery("PRAGMA integrity_check", null)
    return cursor.use {
        it.moveToFirst() && it.getString(0).equals("ok", ignoreCase = true)
    }
}

internal fun tableExists(db: SQLiteDatabase, tableName: String): Boolean {
    val cursor = db.rawQuery(
        "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ? LIMIT 1",
        arrayOf(tableName)
    )
    return cursor.use { it.moveToFirst() }
}

internal fun readTableInfo(db: SQLiteDatabase, tableName: String): Map<String, TableColumn> {
    val cursor = db.rawQuery("PRAGMA table_info(${quoteIdentifier(tableName)})", null)
    return cursor.use {
        val nameIndex = it.getColumnIndexOrThrow("name")
        val typeIndex = it.getColumnIndexOrThrow("type")
        val notNullIndex = it.getColumnIndexOrThrow("notnull")
        val primaryKeyIndex = it.getColumnIndexOrThrow("pk")
        buildMap {
            while (it.moveToNext()) {
                val column = TableColumn(
                    name = it.getString(nameIndex),
                    type = it.getString(typeIndex).orEmpty(),
                    notNull = it.getInt(notNullIndex) != 0,
                    primaryKeyPosition = it.getInt(primaryKeyIndex)
                )
                put(column.name, column)
            }
        }
    }
}

internal fun tableRowCount(db: SQLiteDatabase, tableName: String): Long {
    val cursor = db.rawQuery("SELECT COUNT(*) FROM ${quoteIdentifier(tableName)}", null)
    return cursor.use {
        if (it.moveToFirst()) it.getLong(0) else 0L
    }
}

internal fun sqliteAffinity(rawType: String): SQLiteAffinity {
    val type = rawType.uppercase(Locale.US)
    return when {
        type.contains("INT") -> SQLiteAffinity.INTEGER
        type.contains("CHAR") || type.contains("CLOB") || type.contains("TEXT") -> SQLiteAffinity.TEXT
        type.contains("BLOB") || type.isBlank() -> SQLiteAffinity.BLOB
        type.contains("REAL") || type.contains("FLOA") || type.contains("DOUB") -> SQLiteAffinity.REAL
        else -> SQLiteAffinity.NUMERIC
    }
}

internal fun quoteIdentifier(identifier: String): String {
    return "\"" + identifier.replace("\"", "\"\"") + "\""
}
