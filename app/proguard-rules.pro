# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile
# ── Termiti ───────────────────────────────────────────────────────────────────
# Názvy výčtů se ukládají a čtou jako text (karty z JSON, uložené hry, server):
# ResourceType.valueOf("MAGIC"), RoguePhase.valueOf(...), entries.find { it.name == … }.
# R8 je nesmí přejmenovat ani odstranit.
-keep enum com.example.termiti.** { *; }

# kotlinx.serialization (@Serializable PlayerProfile, DailyQuest…): serializéry a companion.
-keepattributes *Annotation*, InnerClasses
-keepclassmembers @kotlinx.serialization.Serializable class com.example.termiti.** {
    *** Companion;
    *** INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.example.termiti.**$$serializer { *; }

# Čitelné výpisy pádů (číslo řádku), soubor přejmenovaný
-keepattributes SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile
