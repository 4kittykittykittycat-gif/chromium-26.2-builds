package com.google.common.reflect;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

/**
 * Eagler web shadow of Guava's TypeCapture.
 *
 * <p>TeaVM keeps no generic signatures, so the super-type-token idiom
 * ({@code new TypeToken<Foo>() {}}) cannot read its type argument back.
 * DataFixerUpper's optics declare a fixed set of such tokens (the profunctor
 * family proofs); without them TypedOptic gets null proof bounds and any data
 * upgrade (old debug profile, old world, hotbar) crashes. Those tokens are
 * resolved here by class name to their raw types, which is all DFU's
 * isSupertypeOf proof checks need.</p>
 */
abstract class TypeCapture<T> {

	TypeCapture() {
	}

	final Type capture() {
		Type known = known(getClass().getName());
		if (known != null) {
			return known;
		}
		Type superclass = getClass().getGenericSuperclass();
		if (superclass instanceof ParameterizedType) {
			return ((ParameterizedType) superclass).getActualTypeArguments()[0];
		}
		throw new IllegalArgumentException(getClass().getName() + ": generic type argument unavailable on the web runtime");
	}

	private static Type known(String name) {
		switch (name) {
		case "com.mojang.datafixers.optics.profunctors.Cocartesian$Mu$1":
			return com.mojang.datafixers.optics.profunctors.Cocartesian.Mu.class;
		case "com.mojang.datafixers.optics.profunctors.Cartesian$Mu$1":
			return com.mojang.datafixers.optics.profunctors.Cartesian.Mu.class;
		case "com.mojang.datafixers.optics.profunctors.Closed$Mu$1":
			return com.mojang.datafixers.optics.profunctors.Closed.Mu.class;
		case "com.mojang.datafixers.optics.profunctors.Profunctor$Mu$1":
			return com.mojang.datafixers.optics.profunctors.Profunctor.Mu.class;
		case "com.mojang.datafixers.optics.profunctors.TraversalP$Mu$1":
			return com.mojang.datafixers.optics.profunctors.TraversalP.Mu.class;
		case "com.mojang.datafixers.optics.profunctors.AffineP$Mu$1":
			return com.mojang.datafixers.optics.profunctors.AffineP.Mu.class;
		case "com.mojang.datafixers.FunctionType$Instance$Mu$1":
			return com.mojang.datafixers.FunctionType.Instance.Mu.class;
		case "com.mojang.datafixers.Typed$1":
		case "com.mojang.datafixers.Typed$2":
			return com.mojang.datafixers.optics.Forget.Instance.Mu.class;
		case "com.mojang.datafixers.Typed$3":
		case "com.mojang.datafixers.Typed$4":
		case "com.mojang.datafixers.Typed$5":
			return com.mojang.datafixers.optics.ForgetOpt.Instance.Mu.class;
		case "com.mojang.datafixers.Typed$6":
			return com.mojang.datafixers.optics.ReForgetC.Instance.Mu.class;
		default:
			return null;
		}
	}
}
