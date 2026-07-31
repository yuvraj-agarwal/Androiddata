# Keep the AccessibilityService entry point referenced from the manifest/XML.
-keep class com.maxtouch.logger.service.TouchLoggerAccessibilityService { *; }

# Keep model classes used for structured logging output.
-keep class com.maxtouch.logger.capture.** { *; }
