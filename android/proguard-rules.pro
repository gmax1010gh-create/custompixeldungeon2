# ============================================================================
# SHATTERED PIXEL DUNGEON - PROGUARD CONFIGURATION
# Comprehensive security-focused obfuscation rules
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
# SECTION 2: SECURITY MANAGER PROTECTION (MAXIMUM OBFUSCATION)
# ============================================================================

# --- AppIntegrityManager: Heavy Obfuscation ---
# Obfuscate all class members and flatten hierarchy
-keepclassmembers,allowobfuscation class com.shatteredpixel.shatteredpixeldungeon.mods.AppIntegrityManager {
    private <fields>;
    private <methods>;
}
# Keep only public entry points, obfuscate everything else
-keep,allowobfuscation class com.shatteredpixel.shatteredpixeldungeon.mods.AppIntegrityManager {
    public static *** getInstance();
    public boolean isIntegrityValid();
}

# --- LicenseManager: Heavy Obfuscation ---
-keepclassmembers,allowobfuscation class com.shatteredpixel.shatteredpixeldungeon.mods.LicenseManager {
    private <fields>;
    private <methods>;
}
-keep,allowobfuscation class com.shatteredpixel.shatteredpixeldungeon.mods.LicenseManager {
    public static *** getInstance();
    public boolean isLicenseValid();
    public void checkLicense(...);
}

# --- PurchaseManager: Heavy Obfuscation ---
-keepclassmembers,allowobfuscation class com.shatteredpixel.shatteredpixeldungeon.mods.PurchaseManager {
    private <fields>;
    private <methods>;
}
-keep,allowobfuscation class com.shatteredpixel.shatteredpixeldungeon.mods.PurchaseManager {
    public static *** getInstance();
    public boolean isPurchased(...);
    public void queryPurchases(...);
}

# Flatten package hierarchy for security classes
-flattenpackagehierarchy 'com.shatteredpixel.shatteredpixeldungeon.mods'

# ============================================================================
# SECTION 3: FIREBASE INTEGRATION PROTECTION
# ============================================================================

# --- FirebaseModManager: Obfuscate internals, keep public API ---
-keepclassmembers,allowobfuscation class com.shatteredpixel.shatteredpixeldungeon.mods.FirebaseModManager {
    private <fields>;
    private <methods>;
    !public <methods>;
}
# Keep only necessary public methods
-keep class com.shatteredpixel.shatteredpixeldungeon.mods.FirebaseModManager {
    public static *** getInstance();
    public void initialize(...);
    public void downloadMod(...);
    public void uploadMod(...);
    public void refreshModList(...);
}

# Protect Firebase callback interfaces
-keepclassmembers,allowobfuscation interface com.shatteredpixel.shatteredpixeldungeon.mods.*Callback {
    <methods>;
}
-keepclassmembers,allowobfuscation interface com.shatteredpixel.shatteredpixeldungeon.mods.*Listener {
    <methods>;
}

# Obfuscate authentication-related fields (keep class members private)
-keepclassmembers,allowobfuscation class com.shatteredpixel.shatteredpixeldungeon.mods.** {
    private <fields>;
}

# ============================================================================
# SECTION 4: DEBUG LOG REMOVAL (SECURITY HARDENING)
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

# Remove logging from security classes specifically
-assumenosideeffects class com.shatteredpixel.shatteredpixeldungeon.mods.AppIntegrityManager {
    private void log*(...);
    private void debug*(...);
}
-assumenosideeffects class com.shatteredpixel.shatteredpixeldungeon.mods.LicenseManager {
    private void log*(...);
    private void debug*(...);
}
-assumenosideeffects class com.shatteredpixel.shatteredpixeldungeon.mods.PurchaseManager {
    private void log*(...);
    private void debug*(...);
}

# ============================================================================
# SECTION 5: ANTI-TAMPERING PROTECTION
# ============================================================================

# Obfuscate integrity check methods
-keepclassmembers,allowobfuscation class com.shatteredpixel.shatteredpixeldungeon.mods.** {
    *** verify*(...);
    *** check*(...);
    *** validate*(...);
    *** isValid*(...);
    *** isTampered*(...);
    *** getSignature*(...);
    *** computeHash*(...);
    *** calculateChecksum*(...);
}

# Protect signature verification code - keep all fields for obfuscation
-keepclassmembers,allowobfuscation class com.shatteredpixel.shatteredpixeldungeon.mods.** {
    <fields>;
}

# Obfuscate all internal class names in mods package
-keeppackagenames !com.shatteredpixel.shatteredpixeldungeon.mods.**

# Encrypt string constants in security classes (via R8 string optimization)
-optimizations code/simplification/string

# ============================================================================
# SECTION 6: GENERAL SECURITY HARDENING
# ============================================================================

# Obfuscate all internal classes by default
-keepattributes Exceptions,InnerClasses
-renamesourcefileattribute SourceFile

# Remove unused code aggressively
-dontnote **
-dontwarn sun.misc.Unsafe

# Obfuscate enum members
-keepclassmembers,allowobfuscation enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# ============================================================================
# SECTION 7: REQUIRED KEEP RULES - FIREBASE SDK
# ============================================================================

# Firebase Firestore
-keep class com.google.firebase.firestore.** { *; }
-keepclassmembers class com.google.firebase.firestore.** { *; }
-dontwarn com.google.firebase.firestore.**

# Firebase Storage
-keep class com.google.firebase.storage.** { *; }
-keepclassmembers class com.google.firebase.storage.** { *; }

# Firebase Auth
-keep class com.google.firebase.auth.** { *; }
-keepclassmembers class com.google.firebase.auth.** { *; }

# Firebase Analytics
-keep class com.google.firebase.analytics.** { *; }
-dontwarn com.google.firebase.analytics.**

# Firebase Core/Common
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**

# Google Play Services (required by Firebase)
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.android.gms.**

# ============================================================================
# SECTION 8: REQUIRED KEEP RULES - GOOGLE PLAY BILLING
# ============================================================================

# Google Play Billing Library
-keep class com.android.vending.billing.** { *; }
-keep class com.android.billingclient.** { *; }
-keepclassmembers class com.android.billingclient.** { *; }

# AIDL interfaces
-keep public interface com.android.vending.licensing.ILicensingService
-keep class com.google.android.vending.licensing.** { *; }

# ============================================================================
# SECTION 9: REQUIRED KEEP RULES - LIBGDX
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
# SECTION 10: REQUIRED KEEP RULES - SERIALIZATION (BUNDLABLE)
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
# SECTION 11: REQUIRED KEEP RULES - LUAJ SCRIPTING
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
# SECTION 12: GAME CLASS NAME RETENTION (FOR STACK TRACES & TRANSLATION)
# ============================================================================

# Retain class names for the bundling and translation systems
# Note: Using -keepnames allows obfuscation of method bodies while keeping names
-keepnames class com.shatteredpixel.shatteredpixeldungeon.** { *; }
-keepnames class com.watabou.** { *; }

# Retain source file and line numbers for meaningful stack traces
# The mapping file can be found in core/build/outputs/mapping after release build
-keepattributes SourceFile,LineNumberTable

# ============================================================================
# SECTION 13: ANDROID FRAMEWORK REQUIREMENTS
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
# SECTION 14: ANNOTATION PRESERVATION
# ============================================================================

# Keep annotations for libraries that use them
-keepattributes *Annotation*
-keepattributes Signature
-keepattributes EnclosingMethod

# ============================================================================
# SECTION 15: WARNINGS SUPPRESSION
# ============================================================================

# Suppress warnings for known missing classes
-dontwarn javax.annotation.**
-dontwarn javax.inject.**
-dontwarn sun.misc.Unsafe
-dontwarn org.conscrypt.**
-dontwarn okio.**
-dontwarn retrofit2.**
-dontwarn com.squareup.**

# SQLite JDBC - not used on Android (uses Android SQLite instead)
-dontwarn java.sql.**
-dontwarn javax.sql.**
-dontwarn org.sqlite.**

# SLF4J logging - not available on Android
-dontwarn org.slf4j.**

# ============================================================================
# END OF PROGUARD CONFIGURATION
# ============================================================================
