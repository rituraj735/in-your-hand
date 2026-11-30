package com.inyourhand

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.TextView

class TestLaunchActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(TextView(this).apply {
            text = "Sample app opened"
            textSize = 24f
            gravity = Gravity.CENTER
        })
    }
}
