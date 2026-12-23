# ============================================================================
# SHATTERED PIXEL DUNGEON - PROGUARD CONFIGURATION
# Release optimization and reflection keep rules
# ============================================================================

# ============================================================================
# SECTION 1: OPTIMIZATION SETTINGS
# ============================================================================

# Enable aggressive optimization passes
-optimizationpasses 5
-allowaccessmodification
-dontpreverify
-repackageclasses ''
-mergeinterfacesaggressively

# Optimization algorithms
-optimizations !code/simplification/arithmetic,!code/simplification/cast,!field/*,!class/merging/*,!code/allocation/variable

# ============================================================================
# SECTION 2: FREE MOD SYSTEM & COMMUNITY REGISTRY (LUAJ + GSON)
# ============================================================================

# Keep mod API classes exposed to LuaJ CoerceJavaToLua reflection
-keep class com.shatteredpixel.shatteredpixeldungeon.mods.LuaGameAPI { public *; }
-keep class com.shatteredpixel.shatteredpixeldungeon.mods.HookManager$HookContext { public *; }
-keep class com.shatteredpixel.shatteredpixeldungeon.mods.ModMetadata { *; }
-keep class com.shatteredpixel.shatteredpixeldungeon.mods.Mod$** { *; }
-keep class com.shatteredpixel.shatteredpixeldungeon.mods.MarketplaceClient$** { *; }
-keepclassmembers class com.shatteredpixel.shatteredpixeldungeon.windows.WndCustomizationBase {
    private com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock modifiedBadge;
    private com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton btnExit;
}

# Keep Gson reflection metadata & fields
-keep class com.google.gson.** { *; }
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# Keep mod callback interfaces
-keepclassmembers,allowobfuscation interface com.shatteredpixel.shatteredpixeldungeon.mods.*Callback {
    <methods>;
}
-keepclassmembers,allowobfuscation interface com.shatteredpixel.shatteredpixeldungeon.mods.*Listener {
    <methods>;
}

# ============================================================================
# SECTION 3: DEBUG LOG REMOVAL
# ============================================================================

# Remove all debug and verbose logging in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
    public static int wtf(...);
}

# Remove System.out/err prints
-assumenosideeffects class java.io.PrintStream {
    public void println(...);
    public void print(...);
}

# ============================================================================
# SECTION 4: GENERAL RELEASE HARDENING
# ============================================================================

-keepattributes Exceptions,InnerClasses
-renamesourcefileattribute SourceFile

-dontnote **
-dontwarn sun.misc.Unsafe

# Obfuscate enum members
-keepclassmembers,allowobfuscation enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# ============================================================================
# SECTION 5: REQUIRED KEEP RULES - LIBGDX
# ============================================================================

# LibGDX core classes
-dontwarn android.support.**
-dontwarn com.badlogic.gdx.backends.android.AndroidFragmentApplication
-dontwarn com.badlogic.gdx.utils.GdxBuild
-dontwarn com.badlogic.gdx.physics.box2d.utils.Box2DBuild
-dontwarn com.badlogic.gdx.jnigen.BuildTarget*

# LibGDX skin reflection (used in text fields)
-keep class com.badlogic.gdx.graphics.Color { *; }
-keep class com.badlogic.gdx.scenes.scene2d.ui.TextField$TextFieldStyle { *; }
-keepnames class com.badlogic.gdx.scenes.scene2d.ui.TextField { *; }

# LibGDX controllers
-keep class com.badlogic.gdx.controllers.android.AndroidControllers { *; }

# LibGDX AndroidInput reflection
-keepclassmembers class com.badlogic.gdx.backends.android.AndroidInput* {
    <init>(com.badlogic.gdx.Application, android.content.Context, java.lang.Object, com.badlogic.gdx.backends.android.AndroidApplicationConfiguration);
}

# Box2D native methods
-keepclassmembers class com.badlogic.gdx.physics.box2d.World {
    boolean contactFilter(long, long);
    void    beginContact(long);
    void    endContact(long);
    void    preSolve(long, long);
    void    postSolve(long, long);
    boolean reportFixture(long);
    float   reportRayFixture(long, float, float, float, float, float);
}

# LibGDX reflection utilities
-keepclassmembers class com.badlogic.gdx.utils.reflect.** { *; }
-keep class com.badlogic.gdx.utils.reflect.** { *; }

# ============================================================================
# SECTION 6: REQUIRED KEEP RULES - SERIALIZATION (BUNDLABLE)
# ============================================================================

# Keep classes that implement Bundlable for save/load serialization
-keep class * implements com.watabou.utils.Bundlable { *; }
-keepclassmembers class * implements com.watabou.utils.Bundlable {
    public <init>();
    public void restoreFromBundle(com.watabou.utils.Bundle);
    public void storeInBundle(com.watabou.utils.Bundle);
}

# Keep Gizmo and Script subclasses for reflection (SPD v4.0.4)
-keep class * extends com.watabou.noosa.Gizmo { *; }
-keep class * extends com.watabou.glscripts.Script { *; }

# ============================================================================
# SECTION 7: REQUIRED KEEP RULES - LUAJ SCRIPTING
# ============================================================================

# LuaJ scripting support - keep service classes for ScriptEngineFactory
-keep interface javax.script.** { *; }
-keep class javax.script.** { *; }
-keep class org.luaj.** { *; }
-keepclassmembers class org.luaj.** { *; }
-dontwarn org.luaj.**

# LuaJ service definitions (critical for R8 compatibility)
-keep class org.luaj.vm2.script.LuaScriptEngineFactory { *; }
-keep class org.luaj.vm2.script.LuaScriptEngine { *; }
-keepnames class org.luaj.vm2.** { *; }

# Keep META-INF services
-keep class META-INF.services.** { *; }
-keepclassmembers class META-INF.services.** { *; }

# ============================================================================
# SECTION 8: GAME CLASS NAME RETENTION (FOR STACK TRACES & TRANSLATION)
# ============================================================================

# Retain class names for the bundling and translation systems
# Note: Using -keepnames allows obfuscation of method bodies while keeping names
-keepnames class com.shatteredpixel.shatteredpixeldungeon.** { *; }
-keepnames class com.watabou.** { *; }

# Retain source file and line numbers for meaningful stack traces
-keepattributes SourceFile,LineNumberTable

# ============================================================================
# SECTION 9: ANDROID FRAMEWORK REQUIREMENTS
# ============================================================================

# Keep native methods
-keepclasseswithmembernames class * {
    native <methods>;
}

# Keep Parcelable implementations
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}

# Keep Serializable classes
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}

# Keep View constructors for XML inflation
-keepclasseswithmembers class * {
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}

# Keep onClick handlers
-keepclassmembers class * extends android.app.Activity {
    public void *(android.view.View);
}

# ============================================================================
# SECTION 10: ANNOTATION PRESERVATION
# ============================================================================

-keepattributes *Annotation*
-keepattributes Signature
-keepattributes EnclosingMethod

# ============================================================================
# SECTION 11: WARNINGS SUPPRESSION
# ============================================================================

-dontwarn javax.annotation.**
-dontwarn javax.inject.**
-dontwarn sun.misc.Unsafe
-dontwarn org.slf4j.**
-dontwarn com.google.errorprone.annotations.**
