# The class name is referenced from META-INF/xposed/java_init.list.
-keep class com.blankpass.lsposed.hook.BlankPassModule { *; }
-keep class com.blankpass.lsposed.identity.** { *; }
-keepattributes *Annotation*