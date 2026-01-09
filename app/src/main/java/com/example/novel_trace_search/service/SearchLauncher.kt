package com.example.novel_trace_search.service

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import dagger.hilt.android.qualifiers.ApplicationContext
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SearchLauncher @Inject constructor(
    @ApplicationContext private val context: Context
) {
    /**
     * 設計書のMVP簡略化仕様に基づき、直接ブラウザで検索を開く
     */
    fun launchSearch(query: String) {
        if (query.isBlank()) return

        val encodedQuery = URLEncoder.encode(query, "UTF-8")
        val searchUrl = "https://www.google.com/search?q=$encodedQuery"

        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(searchUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "ブラウザが見つかりませんでした", Toast.LENGTH_SHORT).show()
        }
    }
}
