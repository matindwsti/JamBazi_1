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

# =====================================================================
# JamBazi (جمع‌بازی) — Release R8 / ProGuard Rules (Phase 36B verified)
# =====================================================================

# Room entities, DAOs, and databases (keep schemas & reflective builders intact)
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class androidx.room.** { *; }
-keep class com.example.data.local.database.JamBaziDatabase { *; }
-keep class com.example.data.local.raft.RoomRaftStorage { *; }
-keep class com.example.data.local.** { *; }

# Google Tink 1.16.0 cryptography primitives (AEAD, Ed25519, X25519, HPKE, AndroidKeystoreKmsClient)
# and shaded Protobuf runtime message classes
-keep class com.google.crypto.tink.** { *; }
-keep class com.google.crypto.tink.shaded.protobuf.** { *; }
-keepclassmembers class * extends com.google.crypto.tink.shaded.protobuf.GeneratedMessageLite {
    <fields>;
}

# Kotlin Coroutines & MainDispatcher / ExceptionHandler service-loader wiring
-keepnames class kotlinx.coroutines.android.AndroidExceptionPreHandler
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# AndroidX DataStore Preferences & Protobuf-lite runtime fields
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}
-keep class androidx.datastore.preferences.** { *; }

# Public enum & wire-code models relying on values() / valueOf() (including RaftLogEntryType.valueOf)
-keepclassmembers enum com.example.core.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    <fields>;
}
-keepclassmembers enum com.example.domain.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    <fields>;
}
-keepclassmembers enum com.example.governance.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    <fields>;
}
-keepclassmembers enum com.example.raft.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    <fields>;
}
-keepclassmembers enum com.example.security.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    <fields>;
}
-keepclassmembers enum com.example.transport.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    <fields>;
}
-keepclassmembers enum com.example.session.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    <fields>;
}
-keepclassmembers enum com.example.game.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    <fields>;
}

# Preserve exact enum constant names for RaftLogEntryType (decoded via valueOf in RaftRpcBinaryCodec)
-keepclassmembers enum com.example.raft.model.RaftLogEntryType {
    <fields>;
}

# =====================================================================
# Phase 43–46 Hardening: SherYadetNare (#15), TajerShahr (#16) & JBRL Online Relay
# =====================================================================
-keepclassmembers enum com.example.game.sheryadetnare.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    <fields>;
}
-keepclassmembers enum com.example.game.tajershahr.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    <fields>;
}
-keepclassmembers enum com.example.transport.relay.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    <fields>;
}
-keep interface com.example.transport.relay.RelayPacket
-keep class * implements com.example.transport.relay.RelayPacket { *; }
-keep enum com.example.transport.TransportKind { *; }
-keep interface com.example.transport.PeerEndpointAddress
-keep class * implements com.example.transport.PeerEndpointAddress { *; }

