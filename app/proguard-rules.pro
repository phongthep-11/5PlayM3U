# Keep Android Auto Car App Library & Media3 Audio Service classes
-keep class androidx.car.app.** { *; }
-keep class com.j5play.m3u.car.** { *; }
-keep class com.j5play.m3u.media.** { *; }

# Keep WebView @JavascriptInterface callbacks (ready for R8 minification)
-keepattributes JavascriptInterface
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Keep Media3 dynamically-loaded stream factories (HLS / DASH / RTSP)
-keep class androidx.media3.exoplayer.hls.** { *; }
-keep class androidx.media3.exoplayer.dash.** { *; }
-keep class androidx.media3.exoplayer.rtsp.** { *; }
