package com.example.lupa.ui.reader

import android.webkit.JavascriptInterface

class LupaJsBridge(
    private val onWordTapped: (word: String, sentence: String) -> Unit
) {
    @JavascriptInterface
    fun onWordSelected(word: String, sentence: String) {
        onWordTapped(word, sentence)
    }
}
