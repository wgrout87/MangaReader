package com.wgrou.mangareader.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class Series(

    val version: Int,
    val id: Long? = null,
    val slug: JsonElement? = null,
    val title: String,
    val type: String? = null,
    val chapters: List<Float>,
    val folderName: String = ""

)