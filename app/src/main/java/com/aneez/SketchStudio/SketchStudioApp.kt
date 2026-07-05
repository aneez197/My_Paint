package com.aneez.SketchStudio

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Base Application class for SketchStudio to initialize Hilt dependency injection.
 */
@HiltAndroidApp
class SketchStudioApp : Application()
