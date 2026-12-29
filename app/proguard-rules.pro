# kotlinx.serialization: mantém os serializadores gerados
-keepattributes *Annotation*, InnerClasses
-keep,includedescriptorclasses class com.fincalc.yrrc.**$$serializer { *; }
-keepclassmembers class com.fincalc.yrrc.** { *** Companion; }
-keepclasseswithmembers class com.fincalc.yrrc.** { kotlinx.serialization.KSerializer serializer(...); }
