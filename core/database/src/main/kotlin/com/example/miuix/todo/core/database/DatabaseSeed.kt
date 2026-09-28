package com.example.miuix.todo.core.database

suspend fun TaskDao.seedDefaults() {
    if (listCount() == 0) {
        upsertLists(
            listOf(
                TaskListEntity(id = "inbox", name = "收件箱", color = 0xFF3482FF),
                TaskListEntity(id = "personal", name = "个人", color = 0xFF36D167),
            )
        )
    }
    if (tagCount() == 0) {
        upsertTag(TagEntity(id = "work", name = "工作"))
        upsertTag(TagEntity(id = "personal", name = "个人"))
    }
}
