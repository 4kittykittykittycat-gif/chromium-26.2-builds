package net.minecraft.util.monomorphizer;

import com.google.common.reflect.TypeToken;
import java.lang.invoke.MethodHandles.Lookup;
import java.lang.reflect.AccessFlag;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import net.minecraft.SharedConstants;

public abstract class MonomorphizableDelegate<Interface, Target extends Interface> {
   // Eagler 26.4: the browser cannot generate classes at runtime (java.lang.classfile), so the
   // delegate is always used as-is (what DEBUG_DISABLE_RUNTIME_MONOMORPHIZATION does on desktop).
   protected final Target target;

   protected MonomorphizableDelegate(final Target target) {
      this.target = target;
   }

   public Interface asInterface() {
      return (Interface)this;
   }

   public Interface makeMonomorphic(final Lookup lookup) {
      return this.asInterface();
   }

   @Override
   public final boolean equals(final Object obj) {
      return super.equals(obj);
   }

   @Override
   public final int hashCode() {
      return super.hashCode();
   }

   @Override
   public final String toString() {
      return "MonomorphizableDelegate[" + this.target + "]";
   }
}
