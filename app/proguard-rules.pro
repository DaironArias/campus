# Campus — R8 / ProGuard rules for release builds

# Preserve useful stack trace line numbers while keeping R8 optimization
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep enum names & values used by Room TypeConverters, LocalBackupManager JSON,
# and Compose rememberSaveable
-keepclassmembers enum com.example.models.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepclassmembers enum com.example.state.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep Room Database implementation and entities
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class com.example.data.** { *; }
-keep class com.example.data.UniDatabase_Impl { *; }

# Keep Android manifest components (Application, Activity, BroadcastReceivers)
-keep public class com.example.CampusApplication
-keep public class com.example.MainActivity
-keep public class com.example.notifications.ReminderAlarmReceiver
-keep public class com.example.notifications.BootRescheduleReceiver
