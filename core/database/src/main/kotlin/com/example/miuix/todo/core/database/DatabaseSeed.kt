package com.example.miuix.todo.core.database

import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.miuix.todo.core.model.INBOX_LIST_ID

internal fun SupportSQLiteDatabase.seedDefaults() {
    execSQL(
        "INSERT INTO task_lists (id, name, color) VALUES (?, ?, ?), (?, ?, ?)",
        arrayOf<Any>(INBOX_LIST_ID, "收集箱", 0xFF3482FFL, "personal", "个人", 0xFF36D167L),
    )
    execSQL(
        "INSERT INTO tags (id, name) VALUES (?, ?), (?, ?)",
        arrayOf("work", "工作", "personal", "个人"),
    )
}
