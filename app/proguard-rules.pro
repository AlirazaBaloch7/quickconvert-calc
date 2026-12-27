# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.quickconvert.calc.** {
    *** Companion;
}
-keepclasseswithmembers class com.quickconvert.calc.** {
    kotlinx.serialization.KSerializer serializer(...);
}
