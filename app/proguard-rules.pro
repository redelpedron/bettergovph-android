# kotlinx.serialization ships its own R8 rules in the library; keep only
# what reflection-free serialization still needs for our @Serializable models.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
