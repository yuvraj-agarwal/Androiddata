# Keep Room entities and Gson models used for local export.
-keep class com.androiddata.collector.data.entity.** { *; }
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
