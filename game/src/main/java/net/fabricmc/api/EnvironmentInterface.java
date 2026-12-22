package net.fabricmc.api;
import java.lang.annotation.*;
@Retention(RetentionPolicy.CLASS) @Target(ElementType.TYPE)
public @interface EnvironmentInterface { EnvType value(); Class<?> itf(); }
